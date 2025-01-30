package hu.blackbelt.judo.services.persistence;

/*-
 * #%L
 * JUDO Services Persistence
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

import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.services.core.osgi.TrackerBasedComponentActivator;
import hu.blackbelt.judo.tatami.core.AbstractModelTracker;
import lombok.extern.slf4j.Slf4j;
import org.ops4j.pax.jdbc.hook.PreHook;
import org.osgi.framework.Bundle;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

import java.io.IOException;
import java.util.Dictionary;
import java.util.Hashtable;

@Slf4j
public abstract class LiquibaseModelTrackerWithPrehook extends AbstractModelTracker<LiquibaseModel> {
    public static final String CREATED_BY = "pax.__createdBy";
    public static final String IGNORE_VERSION_CHECK = "pax.ignoreVersionCheck";

    public void createPrehookConfiguration(Bundle bundle, ConfigurationAdmin configAdmin, LiquibaseModel liquibaseModel, String dialect, boolean ignoreVersionCheck, int schemaRetryMaxAttempts, boolean schemaRetryExponentialBackoff, long schemaRetryWaitDuration) {
        final Dictionary<String, Object> prehookConfigurationProps = new Hashtable<>();
        prehookConfigurationProps.put(PreHook.KEY_NAME, dialect + "-" + liquibaseModel.getName());
        prehookConfigurationProps.put("dialect", dialect);
        prehookConfigurationProps.put("ignoreVersionCheck", ignoreVersionCheck);
        prehookConfigurationProps.put("schemaRetryMaxAttempts", schemaRetryMaxAttempts);
        prehookConfigurationProps.put("schemaRetryExponentialBackoff", schemaRetryExponentialBackoff);
        prehookConfigurationProps.put("schemaRetryWaitDuration", schemaRetryWaitDuration);
        prehookConfigurationProps.put("modelStoreInitScriptBundleSymbolicName", bundle.getSymbolicName());
        prehookConfigurationProps.put("rdbmsModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + liquibaseModel.getName() + ")");
        prehookConfigurationProps.put("liquibaseModel.target", "(" + TrackerBasedComponentActivator.DEFAULT_SOURCE_NAME_PROPERTY_KEY + "=" + liquibaseModel.getName() + ")");
        prehookConfigurationProps.put("liquibaseDatabaseSupplier.target", "(" + TrackerBasedComponentActivator.DEFAULT_TARGET_NAME_PROPERTY_KEY + "=" + liquibaseModel.getName() + ")");

        prehookConfigurationProps.put(CREATED_BY, this.getClass().getName());

        final Configuration prehookConfiguration;
        try {
            prehookConfiguration = configAdmin.createFactoryConfiguration(
                LiquibaseModelDataSourcePrehook.class.getName(), "?");
            prehookConfiguration.update(prehookConfigurationProps);
        } catch (IOException e) {
            log.error("Invalid name: " + liquibaseModel.getName(), e);
        }
    }

    public void removePrehookConfiguration(Bundle bundle, ConfigurationAdmin configAdmin, LiquibaseModel liquibaseModel, String dialect) {
        try {
            final Configuration[] cfgsToDelete = configAdmin.listConfigurations(
                    "(&(service.factoryPid=" + LiquibaseModelDataSourcePrehook.class.getName()
                            + ")("
                            + PreHook.KEY_NAME + "=" + dialect + "-" + liquibaseModel.getName() + ")("
                            + CREATED_BY + "=" + this.getClass().getName() + "))");

            if (cfgsToDelete != null) {
                for (final Configuration c : cfgsToDelete) {
                    c.delete();

                    log.debug("PreHook '{}' removed.", liquibaseModel.getName());
                }
            } else {
                log.warn("No configuration found for datasource: " + liquibaseModel.getName());
            }
        } catch (InvalidSyntaxException | IOException ex) {
            log.error("Invalid syntax: " + liquibaseModel.getName(), ex);
        }
    }
}
