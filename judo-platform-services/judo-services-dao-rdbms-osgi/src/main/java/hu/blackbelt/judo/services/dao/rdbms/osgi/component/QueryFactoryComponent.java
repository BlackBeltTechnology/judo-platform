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

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.measure.support.MeasureModelResourceSupport;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.query.QueryFactory;
import hu.blackbelt.judo.runtime.core.query.QueryModelLoadOrBuild;
import hu.blackbelt.judo.tatami.asm2query.PersistedQueryModel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import java.util.Collections;
import java.util.Dictionary;
import java.util.Map;

/**
 * Registers the {@link QueryFactory} of one model.
 *
 * <p>The factory is obtained through {@link QueryModelLoadOrBuild}, the one decision every runtime (Guice, Spring, OSGi)
 * takes: the persisted query model of the model bundle ({@code model/<name>-query.model}) is restored when it is usable,
 * otherwise the query model is built from the expression model of the bundle, as before. The {@code queryModelMode}
 * property ({@code auto} by default, {@code load}, {@code build}) is propagated per model by the DAO activators.</p>
 *
 * <p>The {@link PersistedQueryModel} is an optional static reference: the model bundle deployer registers it before the
 * model services of the bundle and unregisters it after them, so it is bound before this component activates and it
 * never re-activates it. See change: persisted-query-model.</p>
 */
@Component(configurationPolicy = ConfigurationPolicy.REQUIRE,
        immediate = true)
@NoArgsConstructor
@Slf4j
public class QueryFactoryComponent {

    /** Component property: {@code auto} (default), {@code load} or {@code build}. */
    public static final String QUERY_MODEL_MODE = "queryModelMode";

    /** Properties of the {@link PersistedQueryModel} service, set by {@code BundleModelRegistrations} (same keys). */
    static final String ASM_DIGEST = "asmDigest";
    static final String MEASURE_DIGEST = "measureDigest";
    static final String EXPRESSION_DIGEST = "expressionDigest";

    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    ExpressionModel expressionModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY, cardinality = ReferenceCardinality.OPTIONAL)
    MeasureModel measureModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataTypeManager dataTypeManager;

    PersistedQueryModel persistedQueryModel;
    Map<String, Object> persistedQueryModelProperties = Collections.emptyMap();

    @Reference(name = "persistedQueryModel", service = PersistedQueryModel.class,
            cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.STATIC,
            unbind = "unsetPersistedQueryModel")
    void setPersistedQueryModel(final PersistedQueryModel persistedQueryModel, final Map<String, Object> properties) {
        this.persistedQueryModel = persistedQueryModel;
        this.persistedQueryModelProperties = properties != null ? properties : Collections.emptyMap();
    }

    void unsetPersistedQueryModel(final PersistedQueryModel persistedQueryModel) {
        if (this.persistedQueryModel == persistedQueryModel) {
            this.persistedQueryModel = null;
            this.persistedQueryModelProperties = Collections.emptyMap();
        }
    }

    @Activate
    public void activate(ComponentContext componentContext) {
        final Dictionary<String, Object> properties = componentContext.getProperties();
        final Object configuredMode = properties != null ? properties.get(QUERY_MODEL_MODE) : null;
        final String mode = configuredMode != null ? configuredMode.toString() : null;

        QueryFactory queryFactory = QueryModelLoadOrBuild.queryModelLoadOrBuild()
                .asmModel(asmModel)
                .asmDigest(digest(ASM_DIGEST))
                .measureModel(measureModel)
                .measureDigest(digest(MEASURE_DIGEST))
                .expressionModel(expressionModel)
                .expressionDigest(digest(EXPRESSION_DIGEST))
                .persistedQueryModel(persistedQueryModel)
                // The OSGi runtime has no custom joins: nothing prevents a restore.
                .customJoinDefinitions(Collections.emptyMap())
                .mode(mode)
                // The build is the existing one, from the (lambda-false) expression model the bundle holder loaded and extracted.
                .buildQueryFactory(this::buildQueryFactory)
                .get();

        serviceRegistration = componentContext.getBundleContext().registerService(
                QueryFactory.class,
                queryFactory,
                componentContext.getProperties());
    }

    private QueryFactory buildQueryFactory() {
        return QueryFactory.builder()
                .asmResourceSet(asmModel.getResourceSet())
                .coercer(dataTypeManager.getCoercer())
                .expressionResourceSet(expressionModel.getResourceSet())
                .measureResourceSet(measureModel != null ? measureModel.getResourceSet() : MeasureModelResourceSupport.createMeasureResourceSet())
                .build();
    }

    private String digest(final String key) {
        final Object value = persistedQueryModelProperties.get(key);
        return value != null ? value.toString() : null;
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
