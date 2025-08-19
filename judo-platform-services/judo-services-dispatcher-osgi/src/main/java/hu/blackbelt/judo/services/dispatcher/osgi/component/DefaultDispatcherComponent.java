package hu.blackbelt.judo.services.dispatcher.osgi.component;

/*-
 * #%L
 * JUDO Services Dispatcher (for OSGi runtime)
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

import hu.blackbelt.judo.dao.api.DAO;
import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.dao.api.PayloadValidator;
import hu.blackbelt.judo.dispatcher.api.Context;
import hu.blackbelt.judo.dispatcher.api.Dispatcher;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.MetricsCollector;
import hu.blackbelt.judo.runtime.core.accessmanager.api.AccessManager;
import hu.blackbelt.judo.runtime.core.dispatcher.*;
import hu.blackbelt.judo.runtime.core.dispatcher.security.ActorResolver;
import hu.blackbelt.judo.runtime.core.dispatcher.security.IdentifierSigner;
import hu.blackbelt.judo.runtime.core.security.OpenIdConfigurationProvider;
import hu.blackbelt.judo.runtime.core.validator.ValidatorProvider;
import hu.blackbelt.osgi.filestore.security.api.TokenIssuer;
import hu.blackbelt.osgi.filestore.security.api.TokenValidator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.math3.analysis.function.Exp;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.Serializable;
import java.util.Objects;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = DefaultDispatcherComponent.Config.class)
@Slf4j
public class DefaultDispatcherComponent {

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Enable default validation", description = "Enable default validation provided by JUDO platform", type = AttributeType.BOOLEAN)
        boolean enableDefaultValidation() default true;

        @AttributeDefinition(name = "Metrics returned", description = "Enable returning collected metrics in response", type = AttributeType.BOOLEAN)
        boolean metricsReturned() default true;

        @AttributeDefinition(name = "Trim string", description = "Trim string values", type = AttributeType.BOOLEAN)
        boolean trimString() default false;

        @AttributeDefinition(name = "Case insensitive LIKE", description = "Exposed LIKE function is case insensitive if value is true", type = AttributeType.BOOLEAN)
        boolean caseInsensitiveLike() default false;
    }

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DispatcherFunctionProvider dispatcherFunctionProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    OperationCallInterceptorProvider operationCallInterceptorProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AccessManager accessManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    ActorResolver actorResolver;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    ExpressionModel expressionModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DAO dao;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    Context context;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataTypeManager dataTypeManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    TokenIssuer tokenIssuer;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    TokenValidator tokenValidator;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierProvider identifierProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierSigner identifierSigner;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    MetricsCollector metricsCollector;

    @Reference(policyOption = ReferencePolicyOption.GREEDY, cardinality = ReferenceCardinality.OPTIONAL)
    OpenIdConfigurationProvider openIdConfigurationProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    PlatformTransactionManager transactionManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    ValidatorProvider validatorProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    PayloadValidator payloadValidator;

    private DefaultDispatcher defaultDispatcher;

    private Export export;

    Config config;
    ComponentContext componentContext;

    @Reference(policyOption = ReferencePolicyOption.GREEDY, cardinality = ReferenceCardinality.OPTIONAL)
    public void setExport(Export export) {
        this.export = export;
        if (config != null && componentContext != null) {
            deactivate();
            activate(config, componentContext);
        }
    }

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        this.config = config;
        this.componentContext = componentContext;
        defaultDispatcher = DefaultDispatcher.builder()
                .dispatcherFunctionProvider(dispatcherFunctionProvider)
                .operationCallInterceptorProvider(operationCallInterceptorProvider)
                .accessManager(accessManager)
                .actorResolver(actorResolver)
                .asmModel(asmModel)
                .dao(dao)
                .context(context)
                .dataTypeManager(dataTypeManager)
                .expressionModel(expressionModel)
                .filestoreTokenIssuer(tokenIssuer)
                .filestoreTokenValidator(tokenValidator)
                .identifierProvider(identifierProvider)
                .identifierSigner(identifierSigner)
                .metricsCollector(metricsCollector)
                .openIdConfigurationProvider(openIdConfigurationProvider)
                .transactionManager(transactionManager)
                .validatorProvider(validatorProvider)
                .payloadValidator(payloadValidator)
                .caseInsensitiveLike(config.caseInsensitiveLike())
                .enableValidation(config.enableDefaultValidation())
                .metricsReturned(config.metricsReturned())
                .trimString(config.trimString())
                .exporter(Objects.requireNonNullElseGet(export, () -> new UnsupportedExportImpl()))
                .build();

        serviceRegistration = componentContext.getBundleContext().registerService(
                Dispatcher.class,
                defaultDispatcher,
                componentContext.getProperties());
    }

    @Deactivate
    public void deactivate() {
        if (defaultDispatcher != null) {
            try {
                defaultDispatcher.unregisterDataTypes();
            } catch (Exception e) {
                log.error("Could not unregister data types", e);
            }
        }
        if (serviceRegistration != null) {
            try {
                serviceRegistration.unregister();
            } catch (Exception e) {
            }
        }
    }

}
