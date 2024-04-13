package hu.blackbelt.judo.services.transaction.api;

/*-
 * #%L
 * JUDO Services Transaction API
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
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import javax.sql.DataSource;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE, property = "provider=loopback")
@Slf4j
public class LoopbackDatasourceFactory implements ManagedDatasourceFactory {
    public DataSource create(DataSource dataSource, String name) {
        return dataSource;
    }
}
