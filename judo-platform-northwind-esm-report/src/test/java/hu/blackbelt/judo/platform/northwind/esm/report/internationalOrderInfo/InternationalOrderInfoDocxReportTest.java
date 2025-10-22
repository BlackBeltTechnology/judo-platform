package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import fr.opensagres.xdocreport.core.XDocReportException;
import hu.blackbelt.judo.platform.northwind.esm.report.utils.ReportUtil;
import org.apache.xmlgraphics.io.Resource;
import org.apache.xmlgraphics.io.ResourceResolver;
import org.apache.xmlgraphics.io.TempResourceResolver;
import org.apache.xmlgraphics.io.TempResourceURIGenerator;
import org.docx4j.fonts.PhysicalFonts;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

import static hu.blackbelt.judo.platform.northwind.esm.report.NorthwindDataFactory.createInternationalOrderInfo;
import static hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoDocxReportWithVelocity.generateInternationalOrderInfoDocx;
import static hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo.InternationalOrderInfoDocxReportWithVelocity.generateInternationalOrderInfoPdf;


public class InternationalOrderInfoDocxReportTest {
    static {
        // 1) Block OS font discovery
        // Use a regex that matches nothing
        Resource trs; ResourceResolver ddd; TempResourceResolver ff; TempResourceURIGenerator ffd;
        PhysicalFonts.setRegex( "(?i)^\\s*\"?(?:Arial|Verdana|Times\\s+New\\s+Roman|Tahoma|Trebuchet\\s+MS|Georgia|Courier\\s+New|Helvetica|Calibri|Cambria|Garamond|Palatino|Bookman|Comic\\s+Sans\\s+MS)\"?\\s*$");
        //PhysicalFonts.setRegex("(?i)^(?!Cochin).*"); // never matches; no system fonts will be parsed
    }

    @Test
    public void testInternationalOrderInfoDocx() throws IOException, XDocReportException {
        generateInternationalOrderInfoDocx(
                createInternationalOrderInfo(40),
                new File("target" + File.separator + "test-classes" + File.separator + "orderInfoReportDocx-" + Long.valueOf(System.currentTimeMillis()) + ".docx"));
    }

    @Test
    public void testInternationalOrderInfoPdf() throws IOException, XDocReportException {
        generateInternationalOrderInfoPdf(
                createInternationalOrderInfo(40),
                new File("target" + File.separator + "test-classes" + File.separator + "orderInfoReportDocx-" + Long.valueOf(System.currentTimeMillis()) + ".pdf"));
    }

}