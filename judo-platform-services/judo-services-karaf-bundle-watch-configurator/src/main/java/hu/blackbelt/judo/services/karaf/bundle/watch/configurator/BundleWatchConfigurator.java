package hu.blackbelt.judo.services.karaf.bundle.watch.configurator;

/*-
 * #%L
 * JUDO Services Karaf Bundle Watch Configurator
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

import lombok.extern.slf4j.Slf4j;
import org.apache.karaf.bundle.core.BundleWatcher;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, configurationPid = "bundlewatcher")
@Designate(ocd = BundleWatchConfigurator.BundleWatcherConfig.class)
@Slf4j
public class BundleWatchConfigurator {

    @ObjectClassDefinition()
    @interface BundleWatcherConfig {
        String url();
    }

    @Reference
    BundleWatcher watcherService;


    @Activate
    public void activate(BundleWatcherConfig config) throws Exception {
        watcherService.add(config.url());
    }

    @Deactivate
    public void deactivate(BundleWatcherConfig config) throws Exception {
        watcherService.remove(config.url());
    }

}
