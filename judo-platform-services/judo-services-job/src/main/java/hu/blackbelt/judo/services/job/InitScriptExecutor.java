package hu.blackbelt.judo.services.job;

/*-
 * #%L
 * JUDO Services Job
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

import hu.blackbelt.judo.dispatcher.api.Dispatcher;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.dispatcher.ScriptsReady;
import hu.blackbelt.judo.runtime.core.dispatcher.SdkOperationsReady;
import hu.blackbelt.judo.services.persistence.PersistenceReady;
import hu.blackbelt.judo.services.security.osgi.IdentityManagerReady;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EOperation;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.*;

import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class InitScriptExecutor {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    PersistenceReady persistenceReady;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    ScriptsReady scriptsReady;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    SdkOperationsReady sdkOperationsReady;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    IdentityManagerReady identityManagerReady;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    AsmModel asmModel;

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    Dispatcher dispatcher;

    private static final String INITIALIZER_ANNOTATION_NAME = "initializer";

    private AsmUtils asmUtils;

    public static final String JUDO_MODEL_NAME = "judo.model.name";

    private ServiceRegistration<InitScriptsCompleted> initScriptsCompletedServiceRegistration;

    @Activate
    void start(final BundleContext context) {
        log.info("Running '{}' initializer scripts...", asmModel.getName());
        asmUtils = new AsmUtils(asmModel.getResourceSet());

        CompletableFuture<EList<EOperation>> process = CompletableFuture.supplyAsync(() -> {
                EList<EOperation> failed = ECollections.newBasicEList();

                asmUtils.all(EOperation.class)
                        .filter(op -> AsmUtils.isUnbound(op) && op.getEParameters().isEmpty() &&
                                AsmUtils.annotatedAsTrue(op, INITIALIZER_ANNOTATION_NAME))
                        .forEach(initializer -> {
                            final String initializerName = AsmUtils.getOperationFQName(initializer);
                            try {
                                final Map<String, Object> exchange = new TreeMap<>();
                                dispatcher.callOperation(initializerName, exchange);
                                log.info("Initializer script {} completed successfully", initializerName);
                            } catch (RuntimeException ex) {
                                failed.add(initializer);
                                log.error("Initializer script {} failed", initializerName, ex);
                            }
                        });
                return failed;
            }
        );

        process.thenAccept(f -> {
            if (f.isEmpty()) {
                final Dictionary<String, Object> props = new Hashtable<>();
                props.put(JUDO_MODEL_NAME, asmModel.getName());
                initScriptsCompletedServiceRegistration =
                        context.registerService(InitScriptsCompleted.class, new InitScriptsCompleted() {
                }, props);
                log.info("'{}' initializer scripts completed successfully", asmModel.getName());
            }
        });

        try {
            process.get();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException("Could not process initializer scripts", e);
        }
    }

    @Deactivate
    void stop() {
        if (initScriptsCompletedServiceRegistration != null) {
            try {
                initScriptsCompletedServiceRegistration.unregister();
            } catch (IllegalStateException e) {
                if (!e.getMessage().startsWith("Service already unregistered")) {
                    throw e;
                }
            }
            initScriptsCompletedServiceRegistration = null;
        }
        asmUtils = null;
    }
}
