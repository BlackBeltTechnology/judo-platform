package hu.blackbelt.judo.services.cxf.osgi;

/*-
 * #%L
 * JUDO Services CXF (for OSGi runtime)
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

import hu.blackbelt.jaxrs.CxfContext;
import hu.blackbelt.jaxrs.interceptors.ExchangeIdDecorator;
import hu.blackbelt.jaxrs.interceptors.ExchangeIdResponseWriter;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.services.cxf.osgi.component.*;
import hu.blackbelt.judo.services.cxf.osgi.component.FaultInterceptorComponent;
import lombok.extern.slf4j.Slf4j;
import org.apache.cxf.interceptor.Interceptor;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.framework.ServiceReference;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.osgi.util.tracker.ServiceTracker;

import java.io.IOException;
import java.util.*;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = CxfActivator.Config.class)
@Slf4j
public class CxfActivator {

    public static final String LOG_EXCEPTION = "logException";

    @ObjectClassDefinition
    public @interface Config {
        @AttributeDefinition(name = "Target model dataSource name", type = AttributeType.STRING)
        String targetDatasourceModelName() default "";

        @AttributeDefinition()
        boolean skipDefaultJsonProviderRegistration() default true;

        @AttributeDefinition()
        boolean wadlServiceDescriptionAvailable() default true;

        @AttributeDefinition()
        boolean metricsEnabled() default false;

        @AttributeDefinition()
        boolean loggingEnabled() default false;

        @AttributeDefinition()
        boolean returnRuntimeExceptions() default false;

        @AttributeDefinition
        boolean includeBusinessCause() default false;

        @AttributeDefinition()
        String defaultRequestContentType() default "application/json";

        @AttributeDefinition
        boolean logException() default false;

    }

    public static final String CREATED_BY = ".__createdBy";
    public static final String NAME = "name";
    public static final String JUDO_MODEL_NAME = "judo.model.name";
    public static final String BUS_ID_KEY = "busId";
    public static final String INTERCEPTOR_DIRECTION = "interceptor.direction";
    public static final String INTERCEPTOR_DIRECTION_IN = "in";
    public static final String INTERCEPTOR_DIRECTION_OUT = "out";
    public static final String INTERCEPTOR_DIRECTION_FAULT = "fault";
    public static final String CXF_CONTEXT_PID = CxfContext.class.getName();
    public static final String EXCHANGE_ID_DECORATOR_PID = ExchangeIdDecorator.class.getName();
    public static final String PAYLOAD_MESSAGE_BODY_WRITER_PID = PayloadMessageBodyWriterComponent.class.getName();
    public static final String EXCHANGE_ID_RESPONSE_WRITER_PID = ExchangeIdResponseWriter.class.getName();
    public static final String FAULT_INTERCEPTOR_PID = FaultInterceptorComponent.class.getName();
    public static final String ACCEPT_LANGUAGE_CAPTURE_INTERCEPTOR_PID = AcceptLanguageCaptureInterceptorComponent.class.getName();
    public static final String CLIENT_EXCEPTION_MAPPER_PID = ClientExceptionMapperComponent.class.getName();
    public static final String RUNTIME_EXCEPTION_MAPPER_PID = RuntimeExceptionMapperComponent.class.getName();
    public static final String SET_DEFAULT_REQUEST_CONTENT_TYPE_PID = SetDefaultContentTypePreMatchContainerRequestFilterComponent.class.getName();

    public static final String SKIP_DEFAULT_JSON_PROVIDER_REGISTRATION_KEY = "skipDefaultJsonProviderRegistration";
    public static final String WADL_SERVICE_DESCRIPTION_AVAILABLE = "wadlServiceDescriptionAvailable";
    public static final String LOGGING_ENABLED = "logging.enabled";
    public static final String METRICS_ENABLED = "metrics.enabled";
    public static final String RETURN_RUNTIME_EXCEPTIONS = "returnRuntimeExceptions";
    public static final String INCLUDE_BUSINESS_CAUSE = "includeBusinessCause";
    public static final String DEFAULT_REQUEST_CONTENT_TYPE = "defaultRequestContentType";

    public static final String INTERCEPTORS_IN_FILTER_KEY = "interceptors.in.components";
    public static final String INTERCEPTORS_OUT_FILTER_KEY = "interceptors.out.components";
    public static final String INTERCEPTORS_FAULT_FILTER_KEY = "interceptors.fault.components";

    @Reference
    ConfigurationAdmin configAdmin;

    private ServiceTracker<AsmModel, AsmModel> asmModelTracker;

    private boolean skipDefaultJsonProviderRegistration;
    private boolean wadlServiceDescriptionAvailable;
    private boolean loggingEnabled;
    private boolean metricsEnabled;
    private boolean returnRuntimeExceptions;
    private boolean includeBusinessCause;
    private String defaultRequestContentType;
    private String targetDatasourceModelName;

    private boolean logException;

    @Activate
    void start(final ComponentContext componentContext, Config config) {
        skipDefaultJsonProviderRegistration = config.skipDefaultJsonProviderRegistration();
        wadlServiceDescriptionAvailable = config.wadlServiceDescriptionAvailable();
        returnRuntimeExceptions = config.returnRuntimeExceptions();
        includeBusinessCause = config.includeBusinessCause();
        loggingEnabled = config.loggingEnabled();
        metricsEnabled = config.metricsEnabled();
        defaultRequestContentType = config.defaultRequestContentType();
        targetDatasourceModelName = config.targetDatasourceModelName();
        logException = config.logException();

        this.asmModelTracker = new AsmModelTracker(componentContext.getBundleContext());
        asmModelTracker.open(true);

    }

    @Deactivate
    void stop() {
        asmModelTracker.close();
        asmModelTracker = null;
    }

    public void install(final String modelName) {
        if (!modelName.equals(targetDatasourceModelName)) {
            addExchangeIdDecorator(modelName);
            addExchangeIdResponseWriter(modelName);
            addPayloadMessageBodyWriter(modelName);
            addFaultInterceptor(modelName);
            addAcceptLanguageCaptureInterceptor(modelName);
            addDefaultRequestContentTypeSetter(modelName);
            addCxfContext(modelName);
        }
    }

    public void uninstall(final String modelName) {
        removeCxfContext(modelName);
        removeInterceptors(modelName);
    }

    private void addExchangeIdDecorator(final String modelName) {
        final Dictionary<String, Object> exchangeIdDecoratorProps = new Hashtable<>();

        exchangeIdDecoratorProps.put(CREATED_BY, this.getClass().getName());
        exchangeIdDecoratorProps.put(JUDO_MODEL_NAME, modelName);
        exchangeIdDecoratorProps.put(INTERCEPTOR_DIRECTION, "in");

        final Configuration exchangeIdDecoratorConfiguration;
        try {
            exchangeIdDecoratorConfiguration = configAdmin.createFactoryConfiguration(EXCHANGE_ID_DECORATOR_PID, "?");
            exchangeIdDecoratorConfiguration.update(exchangeIdDecoratorProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }
    }

    private void addPayloadMessageBodyWriter(final String modelName) {
        final Dictionary<String, Object> messageBodyWriterProps = new Hashtable<>();

        messageBodyWriterProps.put(CREATED_BY, this.getClass().getName());
        messageBodyWriterProps.put(JUDO_MODEL_NAME, modelName);
        messageBodyWriterProps.put("objectMapper.target", "(&(source=judo-services-jackson-objectmapper)(type=extended))");

        final Configuration messageBodyWriterConfiguration;
        try {
            messageBodyWriterConfiguration = configAdmin.createFactoryConfiguration(PAYLOAD_MESSAGE_BODY_WRITER_PID, "?");
            messageBodyWriterConfiguration.update(messageBodyWriterProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }
    }

    private void addExchangeIdResponseWriter(final String modelName) {
        final Dictionary<String, Object> exchangeIdResponseWriterProps = new Hashtable<>();

        exchangeIdResponseWriterProps.put(CREATED_BY, this.getClass().getName());
        exchangeIdResponseWriterProps.put(JUDO_MODEL_NAME, modelName);
        exchangeIdResponseWriterProps.put(INTERCEPTOR_DIRECTION, "out");

        final Configuration exchangeIdResponseWriterConfiguration;
        try {
            exchangeIdResponseWriterConfiguration = configAdmin.createFactoryConfiguration(EXCHANGE_ID_RESPONSE_WRITER_PID, "?");
            exchangeIdResponseWriterConfiguration.update(exchangeIdResponseWriterProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }

        final Dictionary<String, Object> exchangeIdFaultWriterProps = new Hashtable<>();

        exchangeIdFaultWriterProps.put(CREATED_BY, this.getClass().getName());
        exchangeIdFaultWriterProps.put(JUDO_MODEL_NAME, modelName);
        exchangeIdFaultWriterProps.put(INTERCEPTOR_DIRECTION, "fault");

        final Configuration exchangeIdFaultWriterConfiguration;
        try {
            exchangeIdFaultWriterConfiguration = configAdmin.createFactoryConfiguration(EXCHANGE_ID_RESPONSE_WRITER_PID, "?");
            exchangeIdFaultWriterConfiguration.update(exchangeIdFaultWriterProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }
    }

    private void addFaultInterceptor(final String modelName) {
        final Dictionary<String, Object> faultInterceptorProps = new Hashtable<>();

        faultInterceptorProps.put(CREATED_BY, this.getClass().getName());
        faultInterceptorProps.put(JUDO_MODEL_NAME, modelName);
        faultInterceptorProps.put(INTERCEPTOR_DIRECTION, "fault");
        faultInterceptorProps.put(LOG_EXCEPTION, logException);

        final Configuration faultInterceptorConfiguration;
        try {
            faultInterceptorConfiguration = configAdmin.createFactoryConfiguration(FAULT_INTERCEPTOR_PID, "?");
            faultInterceptorConfiguration.update(faultInterceptorProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }

        final Dictionary<String, Object> clientExceptionMapperProps = new Hashtable<>();

        clientExceptionMapperProps.put(CREATED_BY, this.getClass().getName());
        clientExceptionMapperProps.put(JUDO_MODEL_NAME, modelName);
        clientExceptionMapperProps.put("application.filter", "(judo.model.name=" + modelName + ")");
        clientExceptionMapperProps.put(LOG_EXCEPTION, logException);

        final Configuration clientExceptionMapperConfiguration;
        try {
            clientExceptionMapperConfiguration = configAdmin.createFactoryConfiguration(CLIENT_EXCEPTION_MAPPER_PID, "?");
            clientExceptionMapperConfiguration.update(clientExceptionMapperProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }

        final Dictionary<String, Object> runtimeExceptionMapperProps = new Hashtable<>();

        runtimeExceptionMapperProps.put(CREATED_BY, this.getClass().getName());
        runtimeExceptionMapperProps.put(JUDO_MODEL_NAME, modelName);
        runtimeExceptionMapperProps.put("application.filter", "(judo.model.name=" + modelName + ")");
        runtimeExceptionMapperProps.put(RETURN_RUNTIME_EXCEPTIONS, returnRuntimeExceptions);
        runtimeExceptionMapperProps.put(INCLUDE_BUSINESS_CAUSE, includeBusinessCause);

        final Configuration runtimeExceptionMapperConfiguration;
        try {
            runtimeExceptionMapperConfiguration = configAdmin.createFactoryConfiguration(RUNTIME_EXCEPTION_MAPPER_PID, "?");
            runtimeExceptionMapperConfiguration.update(runtimeExceptionMapperProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }
    }
    private void addAcceptLanguageCaptureInterceptor(final String modelName) {
        final Dictionary<String, Object> acceptLanguageCaptureProps = new Hashtable<>();

        acceptLanguageCaptureProps.put(CREATED_BY, this.getClass().getName());
        acceptLanguageCaptureProps.put(JUDO_MODEL_NAME, modelName);
        acceptLanguageCaptureProps.put(INTERCEPTOR_DIRECTION, INTERCEPTOR_DIRECTION_IN);

        final Configuration acceptLanguageCaptureConfiguration;
        try {
            acceptLanguageCaptureConfiguration = configAdmin.createFactoryConfiguration(ACCEPT_LANGUAGE_CAPTURE_INTERCEPTOR_PID, "?");
            acceptLanguageCaptureConfiguration.update(acceptLanguageCaptureProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }
    }

    private void addDefaultRequestContentTypeSetter(final String modelName) {
        final Dictionary<String, Object> defaultContentTypeProps = new Hashtable<>();

        defaultContentTypeProps.put(CREATED_BY, this.getClass().getName());
        defaultContentTypeProps.put(JUDO_MODEL_NAME, modelName);
        defaultContentTypeProps.put("application.filter", "(judo.model.name=" + modelName + ")");
        defaultContentTypeProps.put(DEFAULT_REQUEST_CONTENT_TYPE, defaultRequestContentType);

        final Configuration defaultContentTypeConfiguration;
        try {
            defaultContentTypeConfiguration = configAdmin.createFactoryConfiguration(SET_DEFAULT_REQUEST_CONTENT_TYPE_PID, "?");
            defaultContentTypeConfiguration.update(defaultContentTypeProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }
    }

    private void addCxfContext(final String modelName) {
        final Dictionary<String, Object> cxfContextConfigurationProps = new Hashtable<>();

        cxfContextConfigurationProps.put(CREATED_BY, this.getClass().getName());
        cxfContextConfigurationProps.put(JUDO_MODEL_NAME, modelName);
        cxfContextConfigurationProps.put(INTERCEPTORS_IN_FILTER_KEY, "(&(" + Constants.OBJECTCLASS + "=" + Interceptor.class.getName() +
                ")(&(" + INTERCEPTOR_DIRECTION + "=" + INTERCEPTOR_DIRECTION_IN +
                ")(" + JUDO_MODEL_NAME + "=" + modelName +
                ")))");
        cxfContextConfigurationProps.put(INTERCEPTORS_OUT_FILTER_KEY, "(&(" + Constants.OBJECTCLASS + "=" + Interceptor.class.getName() +
                ")(&(" + INTERCEPTOR_DIRECTION + "=" + INTERCEPTOR_DIRECTION_OUT +
                ")(" + JUDO_MODEL_NAME + "=" + modelName +
                ")))");
        cxfContextConfigurationProps.put(INTERCEPTORS_FAULT_FILTER_KEY, "(&(" + Constants.OBJECTCLASS + "=" + Interceptor.class.getName() +
                ")(&(" + INTERCEPTOR_DIRECTION + "=" + INTERCEPTOR_DIRECTION_FAULT +
                ")(" + JUDO_MODEL_NAME + "=" + modelName +
                ")))");
        cxfContextConfigurationProps.put(SKIP_DEFAULT_JSON_PROVIDER_REGISTRATION_KEY, skipDefaultJsonProviderRegistration);
        cxfContextConfigurationProps.put(WADL_SERVICE_DESCRIPTION_AVAILABLE, wadlServiceDescriptionAvailable);
        cxfContextConfigurationProps.put(LOGGING_ENABLED, loggingEnabled);
        cxfContextConfigurationProps.put(METRICS_ENABLED, metricsEnabled);

        cxfContextConfigurationProps.put(BUS_ID_KEY, modelName);

        final Configuration cxfContextConfiguration;
        try {
            cxfContextConfiguration = configAdmin.createFactoryConfiguration(CXF_CONTEXT_PID, "?");
            cxfContextConfiguration.update(cxfContextConfigurationProps);
        } catch (IOException e) {
            log.error("Invalid ASM model - Name: " + modelName, e);
        }
    }

    private void removeInterceptors(final String modelName) {
        try {
            final List<Configuration> cfgsToDelete = new ArrayList<>();
            cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + EXCHANGE_ID_DECORATOR_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
            cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + EXCHANGE_ID_RESPONSE_WRITER_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
            cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + PAYLOAD_MESSAGE_BODY_WRITER_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
            cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + FAULT_INTERCEPTOR_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
            cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + ACCEPT_LANGUAGE_CAPTURE_INTERCEPTOR_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
            cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + CLIENT_EXCEPTION_MAPPER_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
            cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + RUNTIME_EXCEPTION_MAPPER_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
            cfgsToDelete.addAll(Arrays.asList(configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + SET_DEFAULT_REQUEST_CONTENT_TYPE_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))")));
            if (cfgsToDelete != null) {
                for (final Configuration c : cfgsToDelete) {
                    c.delete();

                    log.debug("CXF interceptor '{}' removed.", modelName);
                }
            } else {
                log.warn("No configuration found for CXF interceptor: " + modelName);
            }
        } catch (InvalidSyntaxException | IOException ex) {
            log.error("Invalid ASM model name: " + modelName, ex);
        }
    }

    private void removeCxfContext(final String modelName) {
        try {
            final Configuration[] cfgsToDelete = configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + CXF_CONTEXT_PID
                            + ")(" + JUDO_MODEL_NAME + "="
                            + modelName + ")(" + CREATED_BY + "=" + this.getClass().getName() + "))");

            if (cfgsToDelete != null) {
                for (final Configuration c : cfgsToDelete) {
                    c.delete();

                    log.debug("CXF context '{}' removed.", modelName);
                }
            } else {
                log.warn("No configuration found for CXF context: " + modelName);
            }
        } catch (InvalidSyntaxException | IOException ex) {
            log.error("Invalid ASM model name: " + modelName, ex);
        }
    }

    public class AsmModelTracker extends ServiceTracker<AsmModel, AsmModel> {
        public AsmModelTracker(final BundleContext context) {
            super(context, AsmModel.class, null);
        }

        @Override
        public AsmModel addingService(final ServiceReference<AsmModel> serviceReference) {
            AsmModel instance = super.addingService(serviceReference);
            if (serviceReference.getProperty(NAME) != null) {
                String modelName = serviceReference.getProperty(NAME).toString();
                install(modelName);
            }
            return instance;
        }

        @Override
        public void removedService(final ServiceReference<AsmModel> serviceReference, final AsmModel service) {
            if (serviceReference.getProperty(NAME) != null) {
                String modelName = serviceReference.getProperty(NAME).toString();
                uninstall(modelName);
            }
            super.removedService(serviceReference, service);
        }

        @Override
        public void modifiedService(final ServiceReference<AsmModel> serviceReference, final AsmModel service) {
            super.modifiedService(serviceReference, service);
        }
    }
}
