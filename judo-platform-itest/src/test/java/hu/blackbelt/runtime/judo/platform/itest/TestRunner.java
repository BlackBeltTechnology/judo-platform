package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;
import hu.blackbelt.runtime.judo.platform.itest.testobject.impl.CRUD_Object;
import hu.blackbelt.runtime.judo.platform.itest.testobject.impl.CRUD_Object_Attribute;
import hu.blackbelt.runtime.judo.platform.itest.testobject.impl.CRUD_Object_Relation;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

public class TestRunner {

    private static Stream<TestObject> testObjectParameter() {
        return Stream.of(
                new CRUD_Object(),
                new CRUD_Object_Attribute(),
                new CRUD_Object_Relation()
        );
    }

    @ParameterizedTest
    //@Disabled
    @MethodSource("testObjectParameter")
    public void testObject(TestObject testObject) {
        testObject.buildEsmModel();
    }

    @Test
    @Disabled
    public void testObject() {
        (new CRUD_Object_Relation()).buildEsmModel();
    }

}
