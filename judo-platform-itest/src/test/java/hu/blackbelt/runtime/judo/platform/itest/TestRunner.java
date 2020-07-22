package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;
import hu.blackbelt.runtime.judo.platform.itest.testobject.impl.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

public class TestRunner {

    private static Stream<TestObject> testObjectParameter() {
        return Stream.of(
                new CRUD_Object(),
                new CRUD_Object_Attribute(),
                new CRUD_Object_Relation_e2eComposition(),
                new CRUD_Object_Relation_e2eDerived(),
                new CRUD_Object_Relation_e2eStored(),
                new CRUD_Object_Relation_m2mDerived(),
                new CRUD_Object_Relation_m2mDerivedAggregation(),
                new CRUD_Object_Relation_m2mMapped(),
                new CRUD_Object_Relation_m2mMappedAggregation()
        );
    }

    @ParameterizedTest
    @MethodSource("testObjectParameter")
    public void testObject(TestObject testObject) {
        testObject.buildEsmModel();
    }
}
