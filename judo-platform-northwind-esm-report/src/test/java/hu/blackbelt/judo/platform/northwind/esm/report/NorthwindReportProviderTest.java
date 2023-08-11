package hu.blackbelt.judo.platform.northwind.esm.report;

import hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoReport;
import hu.blackbelt.judo.platform.northwind.esm.report.utils.ReportUtil;
import org.junit.jupiter.api.Test;

import java.io.*;


public class NorthwindReportProviderTest {

    @Test
    public void testInternationalOrderInfoPdf() throws IOException {
        try (OutputStream outputStream = new FileOutputStream("target" + File.separator + "test-classes" + File.separator + "orderInfoReport-" + Long.valueOf(System.currentTimeMillis()) + ".pdf")) {
            InternationalOrderInfoReport.generateInternationalOrderInfo(ReportUtil.OutpuType.PDF, NorthwindDataFactory.createInternationalOrderInfo(40), outputStream);
        }
    }

    @Test
    public void testInternationalOrderInfoHtml() throws IOException {
        try (OutputStream outputStream = new FileOutputStream("target" + File.separator + "test-classes" + File.separator + "orderInfoReport-" + Long.valueOf(System.currentTimeMillis()) + ".html")) {
            InternationalOrderInfoReport.generateInternationalOrderInfo(ReportUtil.OutpuType.HTML, NorthwindDataFactory.createInternationalOrderInfo(40), outputStream);
        }
    }

    @Test
    public void testInternationalOrderInfoCsv() throws IOException {
        try (OutputStream outputStream = new FileOutputStream("target" + File.separator + "test-classes" + File.separator + "orderInfoReport-" + Long.valueOf(System.currentTimeMillis()) + ".csv")) {
            InternationalOrderInfoReport.generateInternationalOrderInfo(ReportUtil.OutpuType.CSV, NorthwindDataFactory.createInternationalOrderInfo(40), outputStream);
        }
    }

    @Test
    public void testInternationalOrderInfoXlsx() throws IOException {
        try (OutputStream outputStream = new FileOutputStream("target" + File.separator + "test-classes" + File.separator + "orderInfoReport-" + Long.valueOf(System.currentTimeMillis()) + ".xlsx")) {
            InternationalOrderInfoReport.generateInternationalOrderInfo(ReportUtil.OutpuType.XLSX, NorthwindDataFactory.createInternationalOrderInfo(40), outputStream);
        }
    }

}