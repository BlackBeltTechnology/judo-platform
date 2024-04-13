package hu.blackbelt.judo.services.security.cxf.osgi;

/*-
 * #%L
 * JUDO Services Security for CXF (for OSGi runtime)
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentConfigurator;
import hu.blackbelt.judo.services.security.cxf.osgi.component.JudoAuthorizingInterceptorComponent;
import lombok.extern.slf4j.Slf4j;
import org.apache.cxf.rs.security.cors.CrossOriginResourceSharingFilter;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import static com.google.common.base.Preconditions.checkArgument;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        TrackerBasedComponentActivator.SOURCE_TYPE_PROPERTY_KEY + "=hu.blackbelt.judo.meta.asm.runtime.AsmModel"
})
@Designate(ocd = CxfSecurityActivator.Config.class)
@Slf4j
public class CxfSecurityActivator implements TrackerBasedComponentConfigurator<AsmModel> {

    @ObjectClassDefinition
    public @interface Config {
        @AttributeDefinition(name = "Target model dataSource name", type = AttributeType.STRING)
        String targetDatasourceModelName() default "";

        @AttributeDefinition(name = "CORS allow origin", description = "Comma-separated list of Access-Control-Allow-Origin")
        String cors_allowOrigin() default "*";

        @AttributeDefinition(name = "CORS allow headers", description = "Access-Control-Allow-Credentials", type = AttributeType.BOOLEAN)
        boolean cors_allowCredentials() default true;

        @AttributeDefinition(name = "CORS allow headers", description = "Comma-separated list of Access-Control-Allow-Headers")
        String cors_allowHeaders() default "Content-Type,Origin,Accept,Authorization,X-Judo-SignedIdentifier,X-Judo-CountRecords";

        @AttributeDefinition(name = "CORS expose headers", description = "Comma-separated list of Access-Control-Expose-Headers")
        String cors_exposeHeaders() default "X-Exchange-Id,X-Fault,X-Judo-Count";

        @AttributeDefinition(name = "CORS max age", description = "Access-Control-Max-Age")
        int cors_maxAge() default -1;

        @AttributeDefinition(name = "CORS preflight error code", description = "HTTP status code returned by failed prefligth requests", type = AttributeType.INTEGER)
        int cors_prefligthErrorStatus() default 400;

        @AttributeDefinition(name = "Block CORS if unauthorized", type = AttributeType.BOOLEAN)
        boolean cors_blockIfUnauthorized() default false;

        @AttributeDefinition(name = "Default OPTIONS preflight", type = AttributeType.BOOLEAN)
        boolean cors_defaultOptionsMethodsHandlePreflight() default false;
    }

    public static final String INTERCEPTOR_DIRECTION = "interceptor.direction";
    public static final String INTERCEPTOR_DIRECTION_IN = "in";

    private static final Map<String, Collection<String>> PIDS = ImmutableMap.<String, Collection<String>>builder()
            .put(JudoAuthorizingInterceptorComponent.class.getName(), Collections.emptySet())
            .build();

    private Map<String, Object> props = new HashMap<>();

    private BundleContext context;

    public static final String CREATED_BY = ".__createdBy";
    private ServiceRegistration<CrossOriginResourceSharingFilter> crossOriginResourceSharingFilterServiceRegistration;

    private Config config;

    @Activate
    void start(final BundleContext context, final Map<String, Object> props, final Config config) {
        this.context = context;
        this.props = props;
        this.config = config;
    }

    @Deactivate
    void stop() {
        if (crossOriginResourceSharingFilterServiceRegistration != null) {
            try {
                crossOriginResourceSharingFilterServiceRegistration.unregister();
            } catch (IllegalStateException e) {
                if (!e.getMessage().startsWith("Service already unregistered")) {
                    throw e;
                }
            }
            crossOriginResourceSharingFilterServiceRegistration = null;
        }
        context = null;
    }

    @Override
    public Collection<String> getPIDs(AsmModel instance) {
        final Set<String> pids = new HashSet<>(PIDS.keySet());
        if (config.targetDatasourceModelName().equals(instance.getName())) {
            pids.removeAll(PIDS.keySet());
        }
        return pids;
    }

    @Override
    public Map<String, Object> getAdditionalProperties(final String pid, final String name, final AsmModel instance, Dictionary<String, Object> properties) {
        checkArgument(PIDS.containsKey(pid), "Unsupported PID: " + pid);
        final Map<String, Object> result = getPidProperties(props, PIDS, pid);
        if (JudoAuthorizingInterceptorComponent.class.getName().equals(pid)) {
            result.put(INTERCEPTOR_DIRECTION, INTERCEPTOR_DIRECTION_IN);
            result.put("asmModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + name + ")");
        }
        return result;
    }

    @Override
    public void registerCustomServices(final String name, final AsmModel instance) {
        log.info("Register CORS Provider");
        final Dictionary<String, Object> props = new Hashtable<>();
        props.put(TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY, name);
        props.put(CREATED_BY, getClass().getName());
        props.put("application.filter", "(judo.model.name=" + name + ")");
        final CrossOriginResourceSharingFilter filter = new CrossOriginResourceSharingFilter();
        if (config != null) {
            if (!"*".equals(config.cors_allowOrigin())) {
                filter.setAllowOrigins(Arrays.stream(config.cors_allowOrigin().split(",")).map(v -> v.trim()).collect(Collectors.toList()));
            }
            filter.setPreflightErrorStatus(config.cors_prefligthErrorStatus());
            filter.setAllowCredentials(config.cors_allowCredentials());
            filter.setAllowHeaders(Arrays.stream(config.cors_allowHeaders().split(",")).map(v -> v.trim()).collect(Collectors.toList()));
            filter.setExposeHeaders(Arrays.stream(config.cors_exposeHeaders().split(",")).map(v -> v.trim()).collect(Collectors.toList()));
            filter.setMaxAge(config.cors_maxAge());
            filter.setDefaultOptionsMethodsHandlePreflight(config.cors_defaultOptionsMethodsHandlePreflight());
            filter.setBlockCorsIfUnauthorized(config.cors_blockIfUnauthorized());
        }
        crossOriginResourceSharingFilterServiceRegistration = context.registerService(CrossOriginResourceSharingFilter.class, filter, props);
    }

    @Override
    public void unregisterCustomServices(final String name) {
        log.info("Unregister CORS Provider");
        if (crossOriginResourceSharingFilterServiceRegistration != null) {
            try {
                crossOriginResourceSharingFilterServiceRegistration.unregister();
            } catch (IllegalStateException e) {
                if (!e.getMessage().startsWith("Service already unregistered")) {
                    throw e;
                }
            }
        }
    }
}
