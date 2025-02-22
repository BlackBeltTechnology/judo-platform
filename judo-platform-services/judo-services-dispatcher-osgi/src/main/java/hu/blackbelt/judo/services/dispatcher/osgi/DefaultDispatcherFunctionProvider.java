package hu.blackbelt.judo.services.dispatcher.osgi;

/*-
 * #%L
 * JUDO Services Dispatcher (for OSGi runtime)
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

import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.runtime.core.dispatcher.DispatcherFunctionProvider;
import hu.blackbelt.judo.runtime.core.dispatcher.ScriptsReady;
import hu.blackbelt.judo.runtime.core.dispatcher.SdkOperationsReady;
import lombok.Getter;
import lombok.NonNull;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.checkerframework.checker.units.qual.A;
import org.eclipse.emf.common.util.ECollections;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EOperation;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.google.common.base.Preconditions.checkArgument;
import static hu.blackbelt.judo.meta.asm.runtime.AsmUtils.getExtensionAnnotationValue;

@Component(immediate = true, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class DefaultDispatcherFunctionProvider implements DispatcherFunctionProvider {

    @Reference(policyOption = ReferencePolicyOption.GREEDY)
    @NonNull
    AsmModel asmModel;

    private List<EOperation> sdkOperations = Collections.emptyList(); // TODO - set list of operations implemented by SDK

    @Getter
    private final Map<EOperation, Function<Payload, Payload>> sdkFunctions = new ConcurrentHashMap<>();

    @Getter
    private final Map<EOperation, Function<Payload, Payload>> scriptFunctions = new ConcurrentHashMap<>();

    private AsmUtils asmUtils;
    public FunctionTracker functionTracker;

    private final EMap<EOperation, Boolean> scriptOperations = ECollections.asEMap(new ConcurrentHashMap<>());
    private final EMap<EOperation, Boolean> sdkImplementations = ECollections.asEMap(new ConcurrentHashMap<>());

    public static final String JUDO_MODEL_NAME = "judo.model.name";

    private BundleContext context;
    private ServiceRegistration<ScriptsReady> scriptsReady;
    private ServiceRegistration<SdkOperationsReady> sdkOperationsReady;
    private boolean skipMissingSdkOperationsCheck;

    @Activate
    @SneakyThrows
    protected void activate(ComponentContext componentContext) {
        this.context = componentContext.getBundleContext();
        this.skipMissingSdkOperationsCheck =
                componentContext.getProperties().get("skipMissingSdkOperationsCheck") == null
                        ? false : Boolean.parseBoolean(componentContext.getProperties().get("skipMissingSdkOperationsCheck").toString());
        asmUtils = new AsmUtils(asmModel.getResourceSet());

        // Model declared operations
        List<EOperation> operations = asmUtils.all(EOperation.class).filter(op -> AsmUtils.getBehaviour(op).isEmpty()).toList();

        scriptOperations.clear();
        scriptOperations.addAll(ECollections.asEMap(operations.stream()
                .filter(op -> AsmUtils.isEntityType(op.getEContainingClass()) || !AsmUtils.isBound(op))
                .filter(op -> !AsmUtils.annotatedAsTrue(op, "customImplementation"))
                .filter(op -> !AsmUtils.annotatedAsTrue(op, "abstract"))
                .collect(Collectors.toMap(Function.identity(), e -> false))));
        if (scriptOperations.isEmpty()) {
            final Dictionary<String, Object> props = new Hashtable<>();
            props.put(JUDO_MODEL_NAME, asmModel.getName());
            scriptsReady = this.context.registerService(ScriptsReady.class, new ScriptsReady() {
            }, props);
        }

        sdkImplementations.clear();
        // default transfer operations and unbound operations
        sdkImplementations.addAll(ECollections.asEMap(
                operations.stream()
                        .filter(op -> !AsmUtils.isEntityType(op.getEContainingClass()) && AsmUtils.isBound(op))
                        .filter(op -> AsmUtils.annotatedAsTrue(op, "customImplementation") || sdkOperations.contains(op))
                        .filter(op -> (getInstanceRepresentation(op).isPresent() && isDefaultTransferObject(getInstanceRepresentation(op).get())))
                        .filter(op -> !AsmUtils.annotatedAsTrue(op, "abstract"))
                        .collect(Collectors.toMap(Function.identity(), e -> false))
                )
        );
        // instance operations
        sdkImplementations.addAll(ECollections.asEMap(
                        operations.stream()
                                .filter(op -> !AsmUtils.isEntityType(op.getEContainingClass()))
                                .filter(op -> AsmUtils.annotatedAsTrue(op, "customImplementation") || sdkOperations.contains(op))
                                .filter(op -> !AsmUtils.annotatedAsTrue(op, "abstract"))
                                .filter(this::isInstanceOperation)
                                .collect(Collectors.toMap(Function.identity(), e -> false))
                )
        );

        if (sdkImplementations.isEmpty() || this.skipMissingSdkOperationsCheck) {
            log.warn("!!!! All SDK implementations activation checking is DISABLED. It is designed for test purposes !!!!");
            final Dictionary<String, Object> props = new Hashtable<>();
            props.put(JUDO_MODEL_NAME, asmModel.getName());
            sdkOperationsReady = this.context.registerService(SdkOperationsReady.class, new SdkOperationsReady() {
            }, props);
        }

        functionTracker = new FunctionTracker(
                bindParameters -> bindFunction(bindParameters.operationName, bindParameters.instance, bindParameters.script),
                bindParameters -> unbindFunction(bindParameters.operationName, bindParameters.instance, bindParameters.script),
                context,
                asmUtils.getModel().map(m -> m.getName()).orElse(null));
        functionTracker.open(true);
    }



    boolean isDefaultTransferObject(final EClass eClass) {
        Optional<EClass> mappedEntityType = asmUtils.getMappedEntityType(eClass);

        if (mappedEntityType.isEmpty()) {
            return false;
        }

        Optional<EClass> defaultRepresentation = getDefaultRepresentation(mappedEntityType.get());

        return defaultRepresentation.filter(eClass::equals).isPresent();
    }

    Optional<EClass> getDefaultRepresentation(EClass eClass) {
        // cache
//        if (cache.getDefaultRepresentation().containsKey(eClass)) {
//            return cache.getDefaultRepresentation().get(eClass);
//        }
        final Optional<String> defaultTransferObjectFQName = getExtensionAnnotationValue(eClass, "defaultRepresentation", false);
        if (defaultTransferObjectFQName.isPresent()) {
            return asmUtils.getClassByFQName(defaultTransferObjectFQName.get());
        }
        return Optional.empty();
    }

    Optional<EClass> getInstanceRepresentation(EOperation operation) {
        // cache
//        if (cache.getDefaultRepresentation().containsKey(eClass)) {
//            return cache.getDefaultRepresentation().get(eClass);
//        }
        final Optional<String> instanceTransferObjectFQName = getExtensionAnnotationValue(operation, "instanceRepresentation", false);
        if (instanceTransferObjectFQName.isPresent()) {
            return asmUtils.getClassByFQName(instanceTransferObjectFQName.get());
        }
        return Optional.empty();
    }

    boolean isInstanceOperation(EOperation operation) {
        //if the operation is not bound and the econtainer is an entity then it is not a instance operation
        if (!AsmUtils.isBound(operation) || AsmUtils.isEntityType(operation.getEContainingClass()) || AsmUtils.getBehaviour(operation).isPresent()) {
            return false;
        }

        Optional<EClass> mappedEntityType = asmUtils.getMappedEntityType(operation.getEContainingClass());

        if (mappedEntityType.isEmpty()) {
            //or error
            return false;
        }
        if (isDefaultTransferObject(operation.getEContainingClass())) {
            return false;
        }

        Set<EOperation> bindDefaultOperations = asmUtils.all(EOperation.class)
                .filter(op -> AsmUtils.getBehaviour(op).isEmpty())
                .filter(AsmUtils::isBound)
                .filter(op -> !AsmUtils.isEntityType(op.getEContainingClass()))
                .filter(op -> isDefaultTransferObject(op.getEContainingClass()))
                .map(this::getBindOperation)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toSet());

        return getBindOperation(operation).filter(eOperation -> !bindDefaultOperations.contains(eOperation)).isPresent();

    }

    Optional<EOperation> getBindOperation(EOperation operation) {
        if (!AsmUtils.isBound(operation)) {
            return Optional.empty();
        }
        //get binding
        Optional<String> bindOperationName = getExtensionAnnotationValue(operation, "binding", false);
        Optional<EClass> entityType = asmUtils.getMappedEntityType(operation.getEContainingClass());
        if (bindOperationName.isPresent() && entityType.isPresent()) {
            return AsmUtils.getOperationImplementationByName(entityType.get(), bindOperationName.get());
        }
        return Optional.empty();
    }

    @Deactivate
    protected void deactivate() {
        if (scriptsReady != null) {
            try {
                scriptsReady.unregister();
            } catch (IllegalStateException e) {
                if (!e.getMessage().startsWith("Service already unregistered")) {
                    throw e;
                }
            }
            scriptsReady = null;
        }
        if (sdkOperationsReady != null) {
            try {
                sdkOperationsReady.unregister();
            } catch (IllegalStateException e) {
                if (!e.getMessage().startsWith("Service already unregistered")) {
                    throw e;
                }
            }
            sdkOperationsReady = null;
        }
        if (functionTracker != null) {
            functionTracker.close();
            functionTracker = null;
        }
        asmUtils = null;
    }

    public void bindFunction(String operationName, Function<Payload, Payload> instance, boolean script) {
        EOperation operation = asmUtils.resolveOperation(operationName).orElseThrow(() -> new IllegalStateException("Operation not found: " + operationName));

        final Map<EOperation, Function<Payload, Payload>> functions = script ? scriptFunctions : sdkFunctions;

        checkArgument(!functions.containsKey(operation), "Operation already registered");
        functions.put(operation, instance);

        final Dictionary<String, Object> props = new Hashtable<>();
        props.put(JUDO_MODEL_NAME, asmModel.getName());
        if (script && scriptOperations.containsKey(operation)) {
            scriptOperations.put(operation, true);
            log.debug("SCRIPT activated: {}", operationName);
            if (scriptOperations.entrySet().stream().allMatch(e -> e.getValue())) {
                log.info("All scripts are activated");
                scriptsReady = context.registerService(ScriptsReady.class, new ScriptsReady() {
                }, props);
            }
        } else if (!script && sdkImplementations.containsKey(operation)) {
            sdkImplementations.put(operation, true);
            log.debug("SDK implementation activated: {}", operationName);
            if (sdkOperationsReady == null && sdkImplementations.entrySet().stream().allMatch(e -> e.getValue())) {
                log.info("All SDK implementations are activated");
                sdkOperationsReady = context.registerService(SdkOperationsReady.class, new SdkOperationsReady() {
                }, props);
            }
        }
    }

    public void unbindFunction(String operationName, Function<Payload, Payload> instance, boolean script) {
        EOperation operation = asmUtils.resolveOperation(operationName).orElseThrow(() -> new IllegalStateException("Operation not found: " + operationName));

        if (script && scriptOperations.containsKey(operation)) {
            if (scriptsReady != null) {
                try {
                    scriptsReady.unregister();
                } catch (IllegalStateException e) {
                    if (!e.getMessage().startsWith("Service already unregistered")) {
                        throw e;
                    }
                }
                scriptsReady = null;
                log.info("NOT all scripts are active");
            }
            scriptOperations.put(operation, false);
        } else if (!skipMissingSdkOperationsCheck && !script && sdkImplementations.containsKey(operation)) {
            if (sdkOperationsReady != null) {
                try {
                    sdkOperationsReady.unregister();
                } catch (IllegalStateException e) {
                    if (!e.getMessage().startsWith("Service already unregistered")) {
                        throw e;
                    }
                }
                sdkOperationsReady = null;
                log.info("NOT all SDK implementations are active");
            }
            sdkImplementations.put(operation, false);
        }

        if (script) {
            scriptFunctions.remove(operation);
            log.debug("SCRIPT deactivated: {}", operationName);
        } else {
            sdkFunctions.remove(operation);
            log.debug("SDK implementation deactivated: {}", operationName);
        }
    }

    @Override
    public EList<EOperation> getMissingScripts() {
        return ECollections.asEList(scriptOperations.stream()
                .filter(e -> !e.getValue())
                .map(e -> e.getKey())
                .collect(Collectors.toList()));
    }

    @Override
    public EList<EOperation> getMissingSdkOperations() {
        return ECollections.asEList(sdkImplementations.stream()
                .filter(e -> !e.getValue())
                .map(e -> e.getKey())
                .collect(Collectors.toList()));
    }
}
