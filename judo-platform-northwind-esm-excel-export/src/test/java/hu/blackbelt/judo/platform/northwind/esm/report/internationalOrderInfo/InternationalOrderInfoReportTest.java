package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.asm.support.AsmModelResourceSupport;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

import static hu.blackbelt.judo.platform.northwind.esm.report.NorthwindDataFactory.createInternationalOrderInfoCollection;
import static hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoReport.generateExcelExport;


public class InternationalOrderInfoReportTest {
    @Test
    public void testInternationalOrderInfoXlsx() {
        Map<String, Object> map = new HashMap<>();
        map.put("customsDescription", null);
        map.put("exciseTax", null);
        map.put("deliveryFrom", null);
        map.put("deliveryTo", null);
        map.put("orderDate", null);
        //map.put("totalPrice", null);
        map.put("shipperName", null);
        map.put("totalWeight", null);
        map.put("itmes", ImmutableMap.of("discount", ""));
        generateExcelExport(createInternationalOrderInfoCollection(20, 40).stream().map(item -> Payload.asPayload(hu.blackbelt.judo.sdk.SdkUtil.asMap(item))).toList(),
                new File("target" + File.separator + "test-classes" + File.separator + "orderInfoReport.xlsx"),
                InternationalOrderInfo.class,
                map);
    }

    @Test
    public void test() throws AsmModelResourceSupport.AsmValidationException, IOException, AsmModel.AsmValidationException {
        AsmModel asmModel = AsmModel.loadAsmModel(AsmModel.LoadArguments.asmLoadArgumentsBuilder()
                .file(new File("target/models/model/northwind-asm.model"))
                .build());

        Map<String, Object> map = new HashMap<>();
        map.put("customsDescription", null);
        map.put("exciseTax", null);
        map.put("deliveryFrom", null);
        map.put("deliveryTo", null);
        map.put("orderDate", null);
        //map.put("totalPrice", null);
        map.put("shipperName", null);
        map.put("totalWeight", null);
        map.put("itmes", ImmutableMap.of("discount", ""));
        String fqName = "InternationalOrderInfo";
        generateExcelExport(createInternationalOrderInfoCollection(20, 40).stream().map(item -> Payload.asPayload(hu.blackbelt.judo.sdk.SdkUtil.asMap(item))).toList(),
                new File("target" + File.separator + "test-classes" + File.separator + "orderInfoReport.xlsx"),
                asmModel,
                fqName,
                map);
    }

}