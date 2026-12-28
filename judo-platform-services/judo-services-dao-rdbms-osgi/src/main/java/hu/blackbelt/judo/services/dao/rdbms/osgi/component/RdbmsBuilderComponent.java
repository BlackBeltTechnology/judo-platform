package hu.blackbelt.judo.services.dao.rdbms.osgi.component;

/*-
 * #%L
 * JUDO Services RDBMS Data Access Objects (for OSGi runtime)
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

import hu.blackbelt.judo.runtime.core.PlatformTimeZone;
import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.dispatcher.api.VariableResolver;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.dao.rdbms.Dialect;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsParameterMapper;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsResolver;
import hu.blackbelt.judo.runtime.core.dao.rdbms.query.AncestorNameFactory;
import hu.blackbelt.judo.runtime.core.dao.rdbms.query.DescendantNameFactory;
import hu.blackbelt.judo.runtime.core.dao.rdbms.query.RdbmsBuilder;
import hu.blackbelt.judo.runtime.core.dao.rdbms.query.mappers.MapperFactory;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.ecore.EClass;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import java.util.Hashtable;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE,
        immediate = true)
@Designate(ocd = RdbmsBuilderComponent.Config.class)
@NoArgsConstructor
@Slf4j
public class RdbmsBuilderComponent {

    @ObjectClassDefinition()
    public @interface Config {

        @AttributeDefinition(name = "Zone ID", description = "Time zone of expressions, default time zone of the JVM is used if it is empty")
        String zoneId() default "";
    }

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    RdbmsModel rdbmsModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    RdbmsResolver rdbmsResolver;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataTypeManager dataTypeManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    MapperFactory mapperFactory;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    RdbmsParameterMapper rdbmsParameterMapper;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierProvider identifierProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    VariableResolver variableResolver;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    Dialect dialect;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        PlatformTimeZone.logResolved(config.zoneId());
        AsmUtils asmUtils = new AsmUtils(asmModel.getResourceSet());
        RdbmsBuilder rdbmsBuilder = RdbmsBuilder.builder()
                .rdbmsModel(rdbmsModel)
                .rdbmsResolver(rdbmsResolver)
                .coercer(dataTypeManager.getCoercer())
                .ancestorNameFactory(new AncestorNameFactory(asmUtils.all(EClass.class)))
                .descendantNameFactory(new DescendantNameFactory(asmUtils.all(EClass.class)))
                .asmModel(asmModel)
                .dialect(dialect)
                .mapperFactory(mapperFactory)
                .parameterMapper(rdbmsParameterMapper)
                .identifierProvider(identifierProvider)
                .variableResolver(variableResolver)
                .zoneId(PlatformTimeZone.resolve(config.zoneId()))
                .build();

        serviceRegistration = componentContext.getBundleContext().registerService(
                RdbmsBuilder.class,
                rdbmsBuilder,
                componentContext.getProperties());
    }

    @Deactivate
    public void deactivate() {
        if (serviceRegistration != null) {
            try {
                serviceRegistration.unregister();
            } catch (Exception e) {
            }
        }
    }

}
