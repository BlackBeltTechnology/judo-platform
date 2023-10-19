package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;

import java.io.*;
import java.util.*;

import static hu.blackbelt.judo.platform.northwind.esm.report.NorthwindDataFactory.createInternationalOrderInfoCollection;
import static hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoReport.generateExport;


public class InternationalOrderInfoReportTest {

    public static final String XLS = "xls";

    private List<String> getMask() {

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("customsDescription", null);
        map.put("exciseTax", null);
        map.put("deliveryFrom", null);
        map.put("deliveryTo", null);
        map.put("orderDate", null);
        //map.put("totalPrice", null);
        map.put("shipperName", null);
        map.put("totalWeight", null);
        map.put("items", ImmutableMap.of("discount", ""));
        return new ArrayList<>(map.keySet());
    }

    @Test
    public void testForClassType(TestInfo testInfo) throws IOException {

        InternationalOrderInfoReport.generateExport(
                XLS,
                createInternationalOrderInfoCollection(20, 40)
                        .stream()
                        .map(item -> Payload.asPayload(hu.blackbelt.judo.sdk.SdkUtil.asMap(item)))
                        .toList(),
                getMask(),
                new FileOutputStream("target" + File.separator + "test-classes" + File.separator + testInfo.getTestMethod().get().getName() + ".xlsx"),
                InternationalOrderInfo.class);
    }

    @Test
    public void testForModelType(TestInfo testInfo) throws IOException, AsmModel.AsmValidationException {
        AsmModel asmModel = AsmModel.loadAsmModel(AsmModel.LoadArguments.asmLoadArgumentsBuilder()
                .file(new File("target/models/model/northwind-asm.model"))
                .build());

        String fqName = "InternationalOrderInfo";

        InternationalOrderInfoReport.generateExport(
                XLS,
                createInternationalOrderInfoCollection(20, 40).stream()
                        .map(item -> Payload.asPayload(hu.blackbelt.judo.sdk.SdkUtil.asMap(item)))
                        .toList(),
                getMask(),
                new FileOutputStream("target" + File.separator + "test-classes" + File.separator +  testInfo.getTestMethod().get().getName() + ".xlsx"),
                asmModel, fqName);

    }

}