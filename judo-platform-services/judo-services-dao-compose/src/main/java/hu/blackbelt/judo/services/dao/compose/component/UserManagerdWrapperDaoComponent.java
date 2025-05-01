package hu.blackbelt.judo.services.dao.compose.component;

/*-
 * #%L
 * JUDO Services Composite Data Access Objects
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
import hu.blackbelt.judo.dispatcher.api.Context;
import hu.blackbelt.judo.runtime.core.security.UserManagedWrappedDao;
import hu.blackbelt.judo.runtime.core.security.UserManager;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

import java.io.Serializable;


@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Designate(ocd = UserManagerdWrapperDaoComponent.Config.class)
public class UserManagerdWrapperDaoComponent {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    Context context;

    @ObjectClassDefinition
    public @interface Config {

        @AttributeDefinition(name = "Enabled user manager", type = AttributeType.BOOLEAN)
        boolean userManagerEnabled() default true;
    }

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    DAO dao;

    volatile UserManager<String> userManager;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentifierProvider<Serializable> identifierProvider;

    private volatile UserManagedWrappedDao userManagerdWrapperDao;

    ServiceRegistration serviceRegistration = null;

    @Reference(
            name = "userManager",
            cardinality = ReferenceCardinality.OPTIONAL,
            policyOption = ReferencePolicyOption.GREEDY,
            bind = "bindUserManager",
            unbind = "unbindUserManager")
    void bindUserManager(UserManager userManager) {
        this.userManager = userManager;
        if (userManagerdWrapperDao != null) {
            userManagerdWrapperDao.setUserManager(this.userManager);
        }

    }

    void unbindUserManager(UserManager userManager) {
        this.userManager = null;
        if (userManagerdWrapperDao != null) {
            userManagerdWrapperDao.setUserManager(null);
        }
    }

    @Activate
    public void activate(ComponentContext componentContext, Config config) {
        UserManagedWrappedDao userManagerdWrapperDao = UserManagedWrappedDao.builder()
                .userManager(userManager)
                .delegatee(dao)
                .context(context)
                .identifierProvider(identifierProvider)
                .userManagerEnabled(config.userManagerEnabled())
                .build();
        serviceRegistration = componentContext.getBundleContext().registerService(
                DAO.class,
                userManagerdWrapperDao,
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
