package hu.blackbelt.runtime.judo.platform.itest.testobject.impl;

import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.type.NumericType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.esm.type.util.builder.NumericTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.runtime.judo.platform.itest.testobject.TestObject;

import java.util.ArrayList;

public class CRUD_Object_Relation implements TestObject {
    private static final String MODEL_NAME = "CRUD_Object_Relation";

    @Override
    public void buildEsmModel() {
        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>();

        final StringType String = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
        final NumericType Integer = NumericTypeBuilder.create().withName("Integer").withPrecision(10).withScale(0).build();
        final NumericType Double = NumericTypeBuilder.create().withName("Double").withPrecision(10).withScale(3).build();

        namespaceElements.add(String);
        namespaceElements.add(Integer);
        namespaceElements.add(Double);

        /*
        STORED - S
        MAPPED - M
        DERIVED - D
        TRANSIENT - T

        |-------------|-----------------------------------------|
        | FROM / WHAT | ASSOCIATION | AGGREGATION | COMPOSITION |
        |-------------|-----------------------------------------|
        | ENTITY      |     S, D    |   S, D, T   |      S      |
        |-------------|-----------------------------------------|
        | MAPPED TO   |     M, D    |   M, D, T   |             |
        |-------------|-----------------------------------------|
        | UNMAPPED TO |      D      |    D, T     |             |
        |-------------|-----------------------------------------|
         */

        // TODO topic: customer/order/product etc.

        final Model model = ModelBuilder.create()
                .withName(MODEL_NAME)
                .withElements(namespaceElements)
                .build();

        EsmModel esmModel = EsmModel.buildEsmModel()
                .name(MODEL_NAME)
                .build();
        esmModel.addContent(model);

        TestObject.saveEsmModel(esmModel);
    }
}
