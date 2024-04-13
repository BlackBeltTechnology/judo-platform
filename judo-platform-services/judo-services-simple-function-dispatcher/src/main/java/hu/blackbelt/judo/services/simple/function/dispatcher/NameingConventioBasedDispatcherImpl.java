package hu.blackbelt.judo.services.simple.function.dispatcher;

/*-
 * #%L
 * JUDO Services Simple Function Dispatcher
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

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import hu.blackbelt.judo.dispatcher.api.Dispatcher;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.dao.api.Payload;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.ecore.EOperation;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.osgi.framework.BundleContext;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;

import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static com.google.common.base.Preconditions.checkArgument;
import static java.util.function.Function.identity;

@Component(immediate = true, service = Dispatcher.class, configurationPolicy = ConfigurationPolicy.REQUIRE)
@Slf4j
public class NameingConventioBasedDispatcherImpl implements Dispatcher {

    static final String TARGET_KEY = "__target";
    static final String SIMPLE_TARGET = "simple";

    @Getter
    private final Set<Function<Payload, Payload>> functions = Sets.newConcurrentHashSet();

    @Getter
    private final Map<EOperation, Function<Payload, Payload>> eOperationFunctionMap = Maps.newConcurrentMap();

    @Getter
    private final Map<EOperation, String> eOperationServiceNameMap = Maps.newConcurrentMap();

    @Getter
    private final Map<String, EOperation> eOperationByFQName = Maps.newConcurrentMap();

    @Getter
    private final Map<AsmModel, AsmUtils> asmModelUtils = Maps.newConcurrentMap();

    @Getter
    private final Map<AsmModel, Set<EOperation>> asmModeleOperations = Maps.newConcurrentMap();

    @Activate
    protected void activate(ComponentContext contextPar) {
        openTrackers(contextPar.getBundleContext());
    }

    @Deactivate
    protected void deactivate() {
        closeTrackers();
    }

    public Map<String, Object> callOperation(String operationFullyQualifiedName, Map<String, Object> payload) {
        final String target = (String) payload.get(TARGET_KEY);

        checkArgument(SIMPLE_TARGET.equals(target), "Unsupported target: " + target);

        // Check all existing operations.
        checkArgument(eOperationByFQName.containsKey(operationFullyQualifiedName),
                "Unknown operation: " + operationFullyQualifiedName);
        Function<Payload, Payload> definedFunction = eOperationFunctionMap
                .get(eOperationByFQName.get(operationFullyQualifiedName));
        if (definedFunction == null) {
            throw new UnsupportedOperationException("There is no function defined for operation: " +
                    operationFullyQualifiedName +
                    "\nPlease implement a javax.util.Function interface with the name of: " +
                    eOperationServiceNameMap.get(eOperationByFQName.get(operationFullyQualifiedName)));
        }
        // TODO: First level in the in payload is the operation's parameter key/value pair.
        return definedFunction.apply(Payload.asPayload(payload));
    }

    @Override
    public <S, T> T coerce(S sourceValue, Class<T> targetClass) {
        throw new UnsupportedOperationException("Operation not supported");
    }

    @Override
    public <S, T> T coerce(S sourceValue, String targetClassName) {
        throw new UnsupportedOperationException("Operation not supported");
    }

    public void bindFunction(Function<Payload, Payload> instance) {
        functions.add(instance);
        calculateOperationMap();
    }

    public void unbindFunction(Function<Payload, Payload> instance) {
        functions.remove(instance);
        calculateOperationMap();
    }

    public void bindAsmModel(AsmModel asmModel) {
        this.asmModelUtils.put(asmModel, new AsmUtils(asmModel.getResourceSet()));

        Set<EOperation> operations = all(asmModel.getResourceSet(), EOperation.class)
//                .filter(e -> e.getEContainingClass().isInterface())
                .collect(Collectors.toSet());

        asmModeleOperations.put(asmModel, operations);
        calculateOperationMap();
    }

    public void unbindAsmModel(AsmModel asmModel) {
        asmModelUtils.remove(asmModel);
        asmModeleOperations.remove(asmModel);
        calculateOperationMap();
    }

    private static <T> Stream<T> all(final ResourceSet resourceSet, Class<T> clazz) {
        final Iterable iterable = () -> (Iterator) resourceSet.getAllContents();
        return StreamSupport.stream(iterable.spliterator(), false)
                .filter(e -> clazz.isAssignableFrom(e.getClass()));

    }

    private void calculateOperationMap() {

        Map<EOperation, String> allServiceNameByOperation =
                extractFromOperation(getServiceFunctionFullyQualifiedName(SIMPLE_TARGET));

        synchronized (eOperationServiceNameMap) {
            eOperationServiceNameMap.clear();
            eOperationServiceNameMap.putAll(allServiceNameByOperation);
        }

        Map<String, EOperation> allOperationByFqName =
                allServiceNameByOperation.entrySet()
                        .stream()
                        .collect(Collectors.toMap(Entry::getValue, Entry::getKey));

        Map<EOperation, Function<Payload, Payload>> neweOperationFunctionMap = Maps.newHashMap();
        functions.stream().forEach(instance -> {
            if (allOperationByFqName.containsKey(instance.getClass().getName())) {
                neweOperationFunctionMap.put(allOperationByFqName.get(instance.getClass().getName()), instance);
            }
        });

        synchronized (eOperationFunctionMap) {
            eOperationFunctionMap.clear();
            eOperationFunctionMap.putAll(neweOperationFunctionMap);
        }

        Map<String, EOperation> newEOperationByFQName =
                extractFromOperation(getOperationFullyQualifiedName()).entrySet()
                        .stream()
                        .collect(Collectors.toMap(Entry::getValue, Entry::getKey));

        synchronized (eOperationByFQName) {
            eOperationByFQName.clear();
            eOperationByFQName.putAll(newEOperationByFQName);
        }

    }

    private static String capitalize(String str) {
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    public <T> Map<EOperation, T> extractFromOperation(Function<Entry<EOperation, AsmModel>, T> operationExtractor) {
        Map<EOperation, AsmModel> operationAsmModelMap = asmModeleOperations.entrySet().stream()
                .flatMap(e -> e.getValue().stream())
                .collect(Collectors.toMap(identity(),
                        e -> asmModeleOperations.entrySet().stream()
                                .filter(kv -> kv.getValue().contains(e))
                                .findFirst()
                                .get()
                                .getKey()));

        return operationAsmModelMap.entrySet()
                .stream().collect(Collectors.toMap(
                        kv -> kv.getKey(), operationExtractor));
    }

    private Function<Entry<EOperation, AsmModel>, String> getServiceFunctionFullyQualifiedName(String prefix) {
        return e -> prefix + "." +
                asmModelUtils.get(e.getValue()).getPackageFQName(e.getKey().getEContainingClass().getEPackage()) + "." +
                e.getKey().getEContainingClass().getName().replaceAll("__", "_").toLowerCase() + "." + capitalize(e.getKey().getName());
    }

    private Function<Entry<EOperation, AsmModel>, String> getOperationFullyQualifiedName() {
        return e -> AsmUtils.getClassifierFQName(e.getKey().getEContainingClass()) + "#" + e.getKey().getName();
    }


    public FunctionTracker functionTracker;
    public AsmModelTracker asmModelTracker;

    public void openTrackers(BundleContext bundleContext) {
        try {
            functionTracker = new FunctionTracker(this, bundleContext);
            functionTracker.open(true);
        } catch (InvalidSyntaxException e) {
            log.error("Error on open tracker: ", e);
        }

        try {
            asmModelTracker = new AsmModelTracker(this, bundleContext);
            asmModelTracker.open(true);
        } catch (InvalidSyntaxException e) {
            log.error("Error on open tracker: ", e);
        }
    }

    public void closeTrackers() {
        functionTracker.close();
        asmModelTracker.close();
    }


}
