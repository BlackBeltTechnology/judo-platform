package hu.blackbelt.judo.services.persistence.hsqldb.component;

/*-
 * #%L
 * JUDO Services Persistence HSQLDB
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

import hu.blackbelt.judo.dispatcher.api.Sequence;
import hu.blackbelt.judo.runtime.core.dao.rdbms.hsqldb.HsqldbRdbmsSequence;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import javax.sql.DataSource;
import java.util.Hashtable;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
        Sequence.TYPE_KEY + "=" + HsqldbSequenceComponent.TYPE
})
@Designate(ocd = HsqldbSequenceComponent.Config.class)
@NoArgsConstructor
@RequiredArgsConstructor
@AllArgsConstructor
@Slf4j
public class HsqldbSequenceComponent {
    static final String TYPE = "rdbms";

    @ObjectClassDefinition()
    public @interface Config {

        @AttributeDefinition(name = "start", description = "Start value", type = AttributeType.LONG)
        long start() default 1L;

        @AttributeDefinition(name = "increment", description = "Increment by", type = AttributeType.LONG)
        long increment() default 1L;

        @AttributeDefinition(name = "createIfNotExists", description = "Create sequence if not exists yet", type = AttributeType.BOOLEAN)
        boolean createIfNotExists() default true;
    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @NonNull
    DataSource dataSource;

    ServiceRegistration serviceRegistration;

    @Activate
    public void activate(Config config, ComponentContext componentContext) {
        HsqldbRdbmsSequence hsqldbRdbmsSequence = HsqldbRdbmsSequence.builder()
                .dataSource(dataSource)
                .createIfNotExists(config.createIfNotExists())
                .increment(config.increment())
                .start(config.start())
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                Sequence.class,
                hsqldbRdbmsSequence,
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
