package hu.blackbelt.judo.platform.northwind.esm;

import com.google.common.collect.ImmutableList;
import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.platform.test.api.northwind.services.comment.Comment;
import hu.blackbelt.judo.runtime.core.dispatcher.OperationCallInterceptor;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EOperation;
import org.osgi.service.component.annotations.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component(property = {
        "judo.model.name=northwind"
})
public class InternationalOrderInfoInterceptor implements OperationCallInterceptor {
    @Override
    public String getName() {
        return "Fill transient comments of InternationalOrderInfo";
    }

    private Collection<EOperation> operationsToIntercept = null;

    @Override
    public Collection<EOperation> getOperations(AsmModel asmModel) {

        if (operationsToIntercept == null) {
            AsmUtils asmUtils = new AsmUtils(asmModel.getResourceSet());
            EClass internationalOrderInfo = asmUtils.getClassByFQName("northwind.services.InternationalOrderInfo")
                    .orElseThrow(() -> new IllegalArgumentException("International oder info does not found"));

            AsmModelResourceSupport resourceSupport = AsmModelResourceSupport.asmModelResourceSupportBuilder()
                    .resourceSet(asmModel.getResourceSet())
                    .uri(asmModel.getUri())
                    .build();


            Collection<Optional<AsmUtils.OperationBehaviour>> supportedBehaviours = ImmutableList.of(
                    Optional.of(AsmUtils.OperationBehaviour.REFRESH),
                    Optional.of(AsmUtils.OperationBehaviour.CREATE_INSTANCE),
                    Optional.of(AsmUtils.OperationBehaviour.UPDATE_INSTANCE),
                    Optional.of(AsmUtils.OperationBehaviour.LIST),
                    Optional.of(AsmUtils.OperationBehaviour.VALIDATE_CREATE),
                    Optional.of(AsmUtils.OperationBehaviour.VALIDATE_UPDATE)
            );

            operationsToIntercept = resourceSupport.getStreamOfEcoreEOperation()
                    .filter(o -> o.getEType() != null && o.getEType().equals(internationalOrderInfo))
                    .filter(o -> supportedBehaviours.contains(AsmUtils.getBehaviour(o)))
                    .collect(Collectors.toList());
        }
        return operationsToIntercept;
    }

    @Override
    public Object preCall(EOperation operation, Object parameterPayload) {
        return parameterPayload;
    }

    @Override
    public Object postCall(EOperation eOperation, Object parameter, Object returnPayload) {
        if (returnPayload == null) {
            return null;
        }
        if (returnPayload instanceof Collection<?>) {
            for (Object o : ((Collection) returnPayload)) {
                if (o instanceof Payload) {
                    addComment((Payload) o);
                }
            }
        } else if (returnPayload instanceof Payload) {
            addComment((Payload) returnPayload);
        }
        return returnPayload;
    }


    private Payload addComment(Payload payload) {
        payload.put("comments", new ArrayList<>(ImmutableList.of(
                Payload.asPayload(Comment.builder()
                        .withAuthor("General Joe")
                        .withTimestamp(LocalDateTime.now())
                        .withNote("Hey, " + payload.getAs(String.class, "customDescription"))
                        .build().adaptTo(Map.class)))
        ));
        return payload;
    }
}
