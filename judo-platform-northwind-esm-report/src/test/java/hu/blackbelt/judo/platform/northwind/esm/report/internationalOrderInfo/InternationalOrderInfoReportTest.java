package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import hu.blackbelt.judo.platform.northwind.esm.report.NorthwindDataFactory;
import hu.blackbelt.judo.platform.northwind.esm.report.utils.ReportUtil;
import org.junit.jupiter.api.Test;

import java.io.*;

import static hu.blackbelt.judo.platform.northwind.esm.report.NorthwindDataFactory.createInternationalOrderInfo;
import static hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoReport.generateInternationalOrderInfo;


public class InternationalOrderInfoReportTest {

    @Test
    public void testInternationalOrderInfoPdf() {
        generateInternationalOrderInfo(ReportUtil.OutpuType.PDF,
                createInternationalOrderInfo(40),
                new File("target" + File.separator + "test-classes" + File.separator + "orderInfoReport-" + Long.valueOf(System.currentTimeMillis()) + ".pdf"));
    }

    @Test
    public void testInternationalOrderInfoHtml() {
        generateInternationalOrderInfo(ReportUtil.OutpuType.HTML,
                createInternationalOrderInfo(40),
                new File("target" + File.separator + "test-classes" + File.separator + "orderInfoReport-" + Long.valueOf(System.currentTimeMillis()) + ".html"));
    }

    @Test
    public void testInternationalOrderInfoCsv() {
        generateInternationalOrderInfo(ReportUtil.OutpuType.CSV,
                createInternationalOrderInfo(40),
                new File("target" + File.separator + "test-classes" + File.separator + "orderInfoReport-" + Long.valueOf(System.currentTimeMillis()) + ".csv"));
    }

    @Test
    public void testInternationalOrderInfoXlsx() {
        generateInternationalOrderInfo(ReportUtil.OutpuType.XLSX,
                createInternationalOrderInfo(40),
                new File("target" + File.separator + "test-classes" + File.separator + "orderInfoReport-" + Long.valueOf(System.currentTimeMillis()) + ".xlsx"));
    }

}