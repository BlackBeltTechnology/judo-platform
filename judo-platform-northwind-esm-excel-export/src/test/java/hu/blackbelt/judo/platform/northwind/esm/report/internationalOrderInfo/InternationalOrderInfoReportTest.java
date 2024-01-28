package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import com.google.common.collect.ImmutableMap;
import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.runtime.core.dispatcher.Export;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;
import hu.blackbelt.judo.runtime.core.export.JxlsExport;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.jxls.common.Context;
import org.jxls.transform.poi.SelectSheetsForStreamingPoiTransformer;
import org.jxls.util.JxlsHelper;

import java.io.*;
import java.util.*;

import static hu.blackbelt.judo.platform.northwind.esm.report.NorthwindDataFactory.createInternationalOrderInfoCollection;


public class InternationalOrderInfoReportTest {

    public static final String XLSX = "xlsx";

    Export export = new JxlsExport();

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

        export.exportToOutputStream(
                new FileOutputStream("target" + File.separator + "test-classes" + File.separator + testInfo.getTestMethod().get().getName() + ".xlsx"),
                XLSX,
                createInternationalOrderInfoCollection(20, 40)
                        .stream()
                        .map(item -> Payload.asPayload(hu.blackbelt.judo.sdk.SdkUtil.asMap(item)))
                        .toList(),
                getMask(),
                InternationalOrderInfo.class);
    }

    @Test
    public void testForModelType(TestInfo testInfo) throws IOException, AsmModel.AsmValidationException {
        AsmModel asmModel = AsmModel.loadAsmModel(AsmModel.LoadArguments.asmLoadArgumentsBuilder()
                .file(new File("target/models/model/northwind-asm.model"))
                .build());

        String fqName = "InternationalOrderInfo";

        export.exportToOutputStream(
                new FileOutputStream("target" + File.separator + "test-classes" + File.separator +  testInfo.getTestMethod().get().getName() + ".xlsx"),
                XLSX,
                createInternationalOrderInfoCollection(20, 40).stream()
                        .map(item -> Payload.asPayload(hu.blackbelt.judo.sdk.SdkUtil.asMap(item)))
                        .toList(),
                getMask(),
                asmModel, fqName);

    }

    @Test
    public void testForClassTypeReturnsInputStream(TestInfo testInfo) throws IOException {

        List<Payload> payload = createInternationalOrderInfoCollection(20, 40)
                .stream()
                .map(item -> Payload.asPayload(hu.blackbelt.judo.sdk.SdkUtil.asMap(item)))
                .toList();
        InputStream inputStream = export.exportToInputStream(
                XLSX,
                payload,
                getMask(),
                new FileOutputStream("target" + File.separator + "test-classes" + File.separator + testInfo.getTestMethod().get().getName() + ".xlsx"),
                InternationalOrderInfo.class);

        try(InputStream is = inputStream) {
            try (OutputStream os = new FileOutputStream("target/testReturnedInputStream.xlsx")) {
                Context context = new Context();
                context.putVar("payload", payload);
                JxlsHelper.getInstance().processTemplate(is, os, context);
            }
        }
    }

    @Test
    public void testForModelTypeReturnsInputStream(TestInfo testInfo) throws AsmModel.AsmValidationException {
        AsmModel asmModel = null;
        try {
            asmModel = AsmModel.loadAsmModel(AsmModel.LoadArguments.asmLoadArgumentsBuilder()
                    .file(new File("target/models/model/northwind-asm.model"))
                    .build());
        } catch (IOException e) {

        }

        String fqName = "InternationalOrderInfo";

        List<Payload> payload = createInternationalOrderInfoCollection(20, 40).stream()
                .map(item -> Payload.asPayload(hu.blackbelt.judo.sdk.SdkUtil.asMap(item)))
                .toList();
        InputStream inputStream = null;
        try {
            inputStream = export.exportToInputStream(
                    XLSX,
                    payload,
                    getMask(),
                    new FileOutputStream("target" + File.separator + "test-classes" + File.separator +  testInfo.getTestMethod().get().getName() + ".xlsx"),
                    asmModel, fqName);
        } catch (IOException e) {

        }

        int a = 5;

        try(InputStream is = inputStream) {
            try (OutputStream os = new FileOutputStream("target/testReturnedInputStreamFromModel.xlsx")) {
                Context context = new Context();
                context.putVar("payload", payload);
                JxlsHelper.getInstance().processTemplate(is, os, context);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

}