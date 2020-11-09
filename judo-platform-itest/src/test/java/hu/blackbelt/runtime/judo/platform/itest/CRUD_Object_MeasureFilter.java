package hu.blackbelt.runtime.judo.platform.itest;

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.measure.Measure;
import hu.blackbelt.judo.meta.esm.measure.MeasuredType;
import hu.blackbelt.judo.meta.esm.measure.Unit;
import hu.blackbelt.judo.meta.esm.measure.util.builder.MeasureBuilder;
import hu.blackbelt.judo.meta.esm.measure.util.builder.MeasuredTypeBuilder;
import hu.blackbelt.judo.meta.esm.measure.util.builder.UnitBuilder;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.operation.util.builder.OperationBuilder;
import hu.blackbelt.judo.meta.esm.operation.util.builder.ParameterBuilder;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.OneWayRelationMemberBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.operation.OperationType.INSTANCE;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.DERIVED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.Crud.*;
import static hu.blackbelt.runtime.judo.platform.itest.ITest.*;
import static java.lang.String.format;
import static java.util.Arrays.asList;

@Slf4j
public class CRUD_Object_MeasureFilter implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_MeasureFilter")
    public void testCRUDObjectMeasureFilter() {
        final String MODEL_NAME = "CRUD_Object_MeasureFilter";

        final ArrayList<NamespaceElement> namespaceElements = new ArrayList<>();

        final Unit cm = UnitBuilder.create().withName("centimeter").withSymbol("cm").withRateDividend(1).withRateDivisor(100).build();
        final Unit dm = UnitBuilder.create().withName("decimeter").withSymbol("dm").withRateDividend(1).withRateDivisor(10).build();
        final Unit m = UnitBuilder.create().withName("meter").withSymbol("m").withRateDividend(1).withRateDivisor(1).build();
        final Unit km = UnitBuilder.create().withName("kilometer").withSymbol("km").withRateDividend(1000).withRateDivisor(1).build();

        final Measure measure = MeasureBuilder.create()
                .withName("Length")
                .withUnits(cm, dm, m, km)
                .build();
        namespaceElements.add(measure);

        final MeasuredType centiMeter = createLength(cm);
        final MeasuredType deciMeter = createLength(dm);
        final MeasuredType meter = createLength(m);
        final MeasuredType kiloMeter = createLength(km);
        namespaceElements.addAll(asList(centiMeter, deciMeter, meter, kiloMeter));

        /* TODO test in
            - getter expression (both derived attribute and relation)
            - script
            - query filter/sort
            - mapping filter
         */

        final EntityType entityB = createEntity("Entity_B")
                .withAttributes(createMandatoryAttribute("lengthInDeciMeter", deciMeter))
                .build();
        namespaceElements.add(entityB);

        final EntityType entityA = createEntity("Entity_A")
                .withAttributes(asList(
                        createMandatoryAttribute("lengthInMeter", meter),
                        createDerivedAttribute("lengthInCentimeter", centiMeter, "self.lengthInMeter")))
                .withRelations(
                        OneWayRelationMemberBuilder.create()
                                .withName(toLowerFirst(entityB.getName()))
                                .withLower(0)
                                .withUpper(-1)
                                .withMemberType(DERIVED)
                                .withRelationKind(ASSOCIATION)
                                .withTarget(entityB)
                                .withGetterExpression(format("%s::%s!filter(e | e.lengthInDeciMeter < 10[m])",
                                                             MODEL_NAME, entityB.getName()))
                                .build())
                .withOperations(
                        OperationBuilder.create()
                                .withName("listKMEntityBs")
                                .withBinding("")
                                .withStateful(false)
                                .withCustomImplementation(false)
                                .withOperationType(INSTANCE)
                                .withBody(format("return %s::%s!filter(e | e.lengthInDeciMeter > 1[km])",
                                                 MODEL_NAME, entityB.getName()))
                                .withOutput(
                                        ParameterBuilder.create()
                                                .withName("output")
                                                .withLower(0)
                                                .withUpper(-1)
                                                .withTarget(entityB)
                                                .build())
                                .build())
                .build();
        namespaceElements.add(entityA);

        final TransferObjectType transferEntityA = TransferObjectTypeBuilder.create()
                .withName("Transfer" + entityA.getName())
                .withMapping(
                        MappingBuilder.create()
                                .withTarget(entityA)
                                .withFilter("self.lengthInCentimeter > 1[dm]")
                                .build())
                .build();
        namespaceElements.add(transferEntityA);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName(ACTOR)
                .withAccesses(createRelationDefinedAccessTo(asList(entityA, transferEntityA, entityB), CREATE, UPDATE, DELETE))
                .withKind(SYSTEM)
                .build();
        namespaceElements.add(actorType);

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName(ACCESS_POINT)
                .withActorType(actorType)
                .build();
        namespaceElements.add(accessPoint);

        build(MODEL_NAME, namespaceElements, log);

    }

    private static MeasuredType createLength(final Unit unit) {
        return MeasuredTypeBuilder.create()
                .withName("lengthIn" + toUpperFirst(unit.getName()))
                .withPrecision(10)
                .withScale(5)
                .withStoreUnit(unit)
                .build();
    }

    private static String toUpperFirst(String s) {
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

}
