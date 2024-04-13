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

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.dao.api.Payload;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.EcoreResourceFactoryImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import simple.package1.class1.Operation1;
import simple.package1.class1.Operation3;
import simple.package1.class1.OperationNotPresented;
import simple.package2.class2.Operation2;

import static org.eclipse.emf.ecore.util.builder.EcoreBuilders.*;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.initMocks;

public class NameingConventioBasedDispatcherImplTest {

    NameingConventioBasedDispatcherImpl target = new NameingConventioBasedDispatcherImpl();

    @Mock
    AsmModel mockAsmModel1;

    @Mock
    AsmModel mockAsmModel2;


    @BeforeEach()
    public void setup() {
        initMocks(this);
        when(mockAsmModel1.getResourceSet()).thenReturn(createTraceResourceSet("package1", "Class1", "operation1", "operation3"));
        when(mockAsmModel2.getResourceSet()).thenReturn(createTraceResourceSet("package2", "Class2", "operation2", "operation4"));
    }

    @Test
    public void testCalculate() {
        target.bindAsmModel(mockAsmModel1);
        target.bindAsmModel(mockAsmModel2);

        assertThat(target.getAsmModeleOperations().size(), equalTo(2));
        assertThat(target.getAsmModelUtils().size(), equalTo(2));
        assertThat(target.getEOperationByFQName().size(), equalTo(4));
        assertThat(target.getEOperationFunctionMap().size(), equalTo(0));

        Operation1 operation1 = new Operation1();
        Operation2 operation2 = new Operation2();
        Operation3 operation3 = new Operation3();

        OperationNotPresented operationNotPresented = new OperationNotPresented();

        target.bindFunction(operation1);

        assertThat(target.getEOperationFunctionMap().size(), equalTo(1));

        target.bindFunction(operationNotPresented);

        assertThat(target.getEOperationFunctionMap().size(), equalTo(1));

        target.bindFunction(operation2);

        assertThat(target.getEOperationFunctionMap().size(), equalTo(2));
        assertThat(
                target.callOperation("package1.Class1#operation1",
                        ImmutableMap.of(NameingConventioBasedDispatcherImpl.TARGET_KEY, NameingConventioBasedDispatcherImpl.SIMPLE_TARGET)).get("key"),
                equalTo(Payload.asPayload(ImmutableMap.of("key", "op1")).get("key")));

        target.bindFunction(operation3);

        assertThat(target.getEOperationFunctionMap().size(), equalTo(3));
        assertThat(
                target.callOperation("package1.Class1#operation3",
                        ImmutableMap.of(NameingConventioBasedDispatcherImpl.TARGET_KEY, NameingConventioBasedDispatcherImpl.SIMPLE_TARGET)).get("key"),
                equalTo(Payload.asPayload(ImmutableMap.of("key", "op3")).get("key")));


        target.unbindFunction(operation1);

        assertThat(target.getEOperationFunctionMap().size(), equalTo(2));

        target.unbindAsmModel(mockAsmModel2);

        assertThat(target.getEOperationFunctionMap().size(), equalTo(1));

    }


    public static ResourceSet createTraceResourceSet(String packageName, String className1, String operationName1, String operationName2) {
        final EcorePackage ecore = EcorePackage.eINSTANCE;

        final EClass testClass1 = newEClassBuilder()
                .withName(className1)
                .withEOperations(ImmutableList.of(
                        newEOperationBuilder().withName(operationName1).build(),
                        newEOperationBuilder().withName(operationName2).build()))
                .build();

        final EPackage ePackage = newEPackageBuilder()
                .withName(packageName)
                .withNsPrefix(packageName)
                .withNsURI(packageName)
                .withEClassifiers(ImmutableList.of(testClass1))
                .build();


        final ResourceSet resourceSet = new ResourceSetImpl();
        resourceSet.getResourceFactoryRegistry().getExtensionToFactoryMap().put("*", new EcoreResourceFactoryImpl());
        final Resource resource = resourceSet.createResource(URI.createURI("test:" + className1));
        resource.getContents().add(ePackage);
        return resourceSet;
    }


}
