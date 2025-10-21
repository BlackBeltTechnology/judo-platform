package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import hu.blackbelt.judo.platform.northwind.esm.report.utils.ReportUtil;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;

import java.io.*;
import java.util.HashMap;
import java.util.Map;


public class InternationalOrderInfoJasperReport {

    public static void generateInternationalOrderInfo(ReportUtil.OutpuType outpuType, InternationalOrderInfo order, File file) {
        try (OutputStream stream = new FileOutputStream(file)) {
            generateInternationalOrderInfo(outpuType, order, stream);
        } catch (IOException e) {
            throw new RuntimeException(e);
        };
    }

    public static void generateInternationalOrderInfo(ReportUtil.OutpuType outpuType, InternationalOrderInfo order, OutputStream output) {
        Map<String, Object> parameters = new HashMap();
        parameters.put("subReportPath", ReportUtil.getPrefixedPath(InternationalOrderInfoJasperReport.class));
        ReportUtil.getReport(InternationalOrderInfoJasperReport.class,
                "/report/InternationalOrderInfo",
                "OrderItem");
        ReportUtil.generateReport(outpuType, new InternationalOrderInfoDataSource(order),
                InternationalOrderInfoJasperReport.class,
                "/report/InternationalOrderInfo",
                "InternationalOrderInfo",
                parameters,
                output);
    }
}