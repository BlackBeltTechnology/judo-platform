package hu.blackbelt.judo.services.persistence.postgresql.component;

/*-
 * #%L
 * JUDO Services Persistence Postgresql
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
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.runtime.core.DataTypeManager;
import hu.blackbelt.judo.runtime.core.dao.rdbms.RdbmsParameterMapper;
import hu.blackbelt.judo.runtime.core.dao.rdbms.postgresql.PostgresqlRdbmsParameterMapper;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import javax.sql.DataSource;
import java.util.Hashtable;

@Component(configurationPolicy = ConfigurationPolicy.REQUIRE)
@NoArgsConstructor
@RequiredArgsConstructor
@AllArgsConstructor
@Slf4j
public class PostgresqlRdbmsParameterMapperComponent<ID> {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @NonNull
    DataTypeManager dataTypeManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @NonNull
    RdbmsModel rdbmsModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @NonNull
    IdentifierProvider<ID> identifierProvider;

    ServiceRegistration serviceRegistration;

    @Activate
    public void activate(ComponentContext componentContext) {
        PostgresqlRdbmsParameterMapper<ID> postgresqlRdbmsParameterMapper = PostgresqlRdbmsParameterMapper.<ID>builder()
                .coercer(dataTypeManager.getCoercer())
                .rdbmsModel(rdbmsModel)
                .identifierProvider(identifierProvider)
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                RdbmsParameterMapper.class,
                postgresqlRdbmsParameterMapper,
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
