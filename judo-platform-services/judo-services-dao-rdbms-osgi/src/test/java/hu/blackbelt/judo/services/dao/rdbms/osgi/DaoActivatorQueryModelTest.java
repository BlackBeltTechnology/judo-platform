package hu.blackbelt.judo.services.dao.rdbms.osgi;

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
import hu.blackbelt.judo.services.dao.rdbms.osgi.component.QueryFactoryComponent;
import hu.blackbelt.judo.services.dao.rdbms.osgi.component.RdbmsDaoComponent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.osgi.framework.Filter;
import org.osgi.framework.FrameworkUtil;

import javax.sql.DataSource;
import java.util.Collection;
import java.util.Dictionary;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Both DAO activators ({@link RdbmsDaoActivator} tracking the datasources, {@link SingleDatasourceRdbmsDaoActivator} tracking
 * the ASM models) select the persisted query model of the model per component and propagate {@code queryModelMode} from
 * their configuration to {@link QueryFactoryComponent}. See change: persisted-query-model (task 1.2; TP-44 unit part).
 */
class DaoActivatorQueryModelTest {

    private static final String QUERY_FACTORY_PID = QueryFactoryComponent.class.getName();

    enum Kind { RDBMS, SINGLE_DATASOURCE }

    /** An activator of either kind, configured with a mode, giving the properties of a component of a model. */
    private static final class Activator {
        final Kind kind;
        final RdbmsDaoActivator rdbms;
        final SingleDatasourceRdbmsDaoActivator single;

        Activator(final Kind kind, final String mode, final Map<String, Object> props) {
            this.kind = kind;
            if (kind == Kind.RDBMS) {
                final RdbmsDaoActivator.Config config = mock(RdbmsDaoActivator.Config.class);
                when(config.queryModelMode()).thenReturn(mode);
                when(config.optimisticLockEnabled()).thenReturn(true);
                rdbms = new RdbmsDaoActivator();
                rdbms.start(config, props);
                single = null;
            } else {
                final SingleDatasourceRdbmsDaoActivator.Config config = mock(SingleDatasourceRdbmsDaoActivator.Config.class);
                when(config.queryModelMode()).thenReturn(mode);
                when(config.targetDatasourceModelName()).thenReturn("");
                when(config.optimisticLockEnabled()).thenReturn(true);
                single = new SingleDatasourceRdbmsDaoActivator();
                single.start(config, props);
                rdbms = null;
            }
        }

        Collection<String> pids(final String model) {
            return kind == Kind.RDBMS ? rdbms.getPIDs(mock(DataSource.class)) : single.getPIDs(asm(model));
        }

        Map<String, Object> properties(final String pid, final String model) {
            return kind == Kind.RDBMS
                    ? rdbms.getAdditionalProperties(pid, model, mock(DataSource.class), new Hashtable<>())
                    : single.getAdditionalProperties(pid, model, asm(model), new Hashtable<>());
        }

        private static AsmModel asm(final String model) {
            final AsmModel asmModel = mock(AsmModel.class);
            when(asmModel.getName()).thenReturn(model);
            return asmModel;
        }
    }

    private static Dictionary<String, Object> serviceOf(final String model) {
        final Dictionary<String, Object> properties = new Hashtable<>();
        properties.put("name", model);
        return properties;
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void queryFactoryComponentTargetsThePersistedQueryModelOfItsModel(final Kind kind) throws Exception {
        final Activator activator = new Activator(kind, "auto", new HashMap<>());

        for (String model : new String[]{"A", "B"}) {
            assertTrue(activator.pids(model).contains(QUERY_FACTORY_PID));
            final Map<String, Object> properties = activator.properties(QUERY_FACTORY_PID, model);

            final Filter filter = FrameworkUtil.createFilter((String) properties.get("persistedQueryModel.target"));
            assertTrue(filter.match(serviceOf(model)), "selects the persisted query model of " + model);
            assertFalse(filter.match(serviceOf(model.equals("A") ? "B" : "A")), "and only of " + model);
            // the same selection as the model services of the component
            assertEquals(properties.get("asmModel.target"), properties.get("persistedQueryModel.target"));
            assertEquals(properties.get("asmModel.target"), properties.get("expressionModel.target"));
        }
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void modeIsPropagatedFromTheConfigurationEntry(final Kind kind) {
        final Map<String, Object> props = new HashMap<>();
        props.put("queryModelMode", "load");
        props.put("notAQueryFactoryProperty", "x");

        final Map<String, Object> result = new Activator(kind, "load", props).properties(QUERY_FACTORY_PID, "A");

        assertEquals("load", result.get(QueryFactoryComponent.QUERY_MODEL_MODE));
        assertFalse(result.containsKey("notAQueryFactoryProperty"), "only the PIDS entry's keys pass");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void modeComesFromTheConfigInterfaceWhenNotSetExplicitly(final Kind kind) {
        assertEquals("build", new Activator(kind, "build", new HashMap<>()).properties(QUERY_FACTORY_PID, "A").get("queryModelMode"));
        assertEquals("auto", new Activator(kind, "auto", new HashMap<>()).properties(QUERY_FACTORY_PID, "A").get("queryModelMode"));
    }

    @Test
    void configInterfacesDefaultTheModeToAuto() throws Exception {
        assertEquals("auto", RdbmsDaoActivator.Config.class.getMethod("queryModelMode").getDefaultValue());
        assertEquals("auto", SingleDatasourceRdbmsDaoActivator.Config.class.getMethod("queryModelMode").getDefaultValue());
        assertEquals("queryModelMode", QueryFactoryComponent.QUERY_MODEL_MODE);
    }

    /** Model A is configured with {@code load}, model B with {@code auto}: every component gets its own value. */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void modeIsPerActivatorConfigurationAndSoPerModel(final Kind kind) {
        final Activator loadActivator = new Activator(kind, "load", Map.of("queryModelMode", "load"));
        final Activator autoActivator = new Activator(kind, "auto", Map.of("queryModelMode", "auto"));

        final Map<String, Object> a = loadActivator.properties(QUERY_FACTORY_PID, "A");
        final Map<String, Object> b = autoActivator.properties(QUERY_FACTORY_PID, "B");

        assertEquals("load", a.get("queryModelMode"));
        assertEquals("auto", b.get("queryModelMode"));
        assertNotEquals(a.get("persistedQueryModel.target"), b.get("persistedQueryModel.target"));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void otherComponentsCarryNeitherTheFilterNorTheMode(final Kind kind) {
        final Activator activator = new Activator(kind, "load", Map.of("queryModelMode", "load"));

        final Map<String, Object> dao = activator.properties(RdbmsDaoComponent.class.getName(), "A");

        assertFalse(dao.containsKey("persistedQueryModel.target"));
        assertFalse(dao.containsKey("queryModelMode"), "only QueryFactoryComponent has a query model mode");
    }
}
