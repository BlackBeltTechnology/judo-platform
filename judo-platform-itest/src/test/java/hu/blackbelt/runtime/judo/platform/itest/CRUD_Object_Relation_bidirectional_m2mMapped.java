package hu.blackbelt.runtime.judo.platform.itest;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@Slf4j
public class CRUD_Object_Relation_bidirectional_m2mMapped implements ITest {

    @Test
    @DisplayName("Test CRUD_Object_Relation_bidirectional_m2mMapped")
    public void testCRUDObjectRelationBidirectionalm2mMapped() {
        // TODO implement
        // [0..1] <----> [0..1]
        // [0..*] <----> [0..1]
        // [0..*] <----> [0..*]
    }

}
