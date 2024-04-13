package hu.blackbelt.judo.services.karaf.proxy.configurator;

/*-
 * #%L
 * JUDO Services Karaf Proxy Configurator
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
import org.apache.karaf.http.core.ProxyService;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE, configurationPid = "proxy")
@Designate(ocd = ProxyConfigurator.ProxyConfig.class)
@Slf4j
public class ProxyConfigurator {

    @ObjectClassDefinition()
    @interface ProxyConfig {
        String url();
        String proxyTo();
        String balancingProxy();
    }

    @Reference
    ProxyService proxyService;


    @Activate
    public void activate(ProxyConfig config) throws Exception {
        proxyService.addProxy(config.url(), config.proxyTo(), config.balancingProxy());
    }

    @Deactivate
    public void deactivate(ProxyConfig config) throws Exception {
        proxyService.removeProxy(config.url());
    }

}
