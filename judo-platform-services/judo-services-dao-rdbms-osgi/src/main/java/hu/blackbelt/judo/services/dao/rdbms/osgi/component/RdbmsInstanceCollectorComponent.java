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

import hu.blackbelt.judo.dao.api.IdentifierProvider;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.dao.core.collectors.InstanceCollector;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsInstanceCollector;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsParameterMapper;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsResolver;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import javax.sql.DataSource;
import java.util.Hashtable;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE,
        immediate = true)
@NoArgsConstructor
@Slf4j
public class RdbmsInstanceCollectorComponent<ID>  {
    ServiceRegistration serviceRegistration = null;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DataTypeManager dataTypeManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    RdbmsModel rdbmsModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierProvider<ID> identifierProvider;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @Setter
    @Getter
    RdbmsParameterMapper rdbmsParameterMapper;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @Setter
    @Getter
    RdbmsResolver rdbmsResolver;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @Setter
    @Getter
    DataSource dataSource;

    @Activate
    public void activate(ComponentContext componentContext) {
        RdbmsInstanceCollector rdbmsInstanceCollector = RdbmsInstanceCollector.<ID>builder()
                        .jdbcTemplate(new NamedParameterJdbcTemplate(dataSource))
                        .identifierProvider(identifierProvider)
                        .asmModel(asmModel)
                        .rdbmsModel(rdbmsModel)
                        .rdbmsResolver(rdbmsResolver)
                        .coercer(dataTypeManager.getCoercer())
                        .rdbmsParameterMapper(rdbmsParameterMapper)
                        .build();

        serviceRegistration = componentContext.getBundleContext().registerService(
                InstanceCollector.class,
                rdbmsInstanceCollector,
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
