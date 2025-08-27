package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import java.io.*;
import java.util.Collection;

import fr.opensagres.xdocreport.converter.*;
import fr.opensagres.xdocreport.core.XDocReportException;
import fr.opensagres.xdocreport.core.document.DocumentKind;
import fr.opensagres.xdocreport.document.IXDocReport;
import fr.opensagres.xdocreport.document.discovery.IXDocReportFactoryDiscovery;
import fr.opensagres.xdocreport.document.registry.XDocReportRegistry;
import fr.opensagres.xdocreport.template.IContext;
import fr.opensagres.xdocreport.template.TemplateEngineKind;
import hu.blackbelt.judo.platform.test.api.northwind.services.internationalorderinfo.InternationalOrderInfo;

public class InternationalOrderInfoDocxReportWithVelocity {
    private static Options optionsDocx4j = Options.getFrom( DocumentKind.DOCX ).to( ConverterTypeTo.PDF ).via( ConverterTypeVia.DOCX4J );
    private static Options optionsXwpf = Options.getFrom( DocumentKind.DOCX ).to( ConverterTypeTo.PDF ).via( ConverterTypeVia.XWPF );

    public static IConverter getDocxToPDFConverter() {
        IConverter converter = ConverterRegistry.getRegistry().getConverter(optionsDocx4j);
        return converter;
    }

    public static void generateInternationalOrderInfoPdf(InternationalOrderInfo order, File output) throws IOException, XDocReportException {
        generateInternationalOrderInfoPdf(order, new FileOutputStream(output));
    }

    public static void generateInternationalOrderInfoPdf(InternationalOrderInfo order, OutputStream output) throws IOException, XDocReportException {
        File tmpFile = File.createTempFile("Order-" + Long.valueOf(System.currentTimeMillis()), ".docx");
        tmpFile.deleteOnExit();
        ClassLoader old = Thread.currentThread().getContextClassLoader();
        try {
            Thread.currentThread().setContextClassLoader(org.docx4j.Docx4J.class.getClassLoader());
            IConverter converter = getDocxToPDFConverter();
            generateInternationalOrderInfoDocx(order, new FileOutputStream(tmpFile));
            converter.convert(new FileInputStream(tmpFile), output, optionsDocx4j);
        } finally {
            Thread.currentThread().setContextClassLoader(old);
            tmpFile.delete();
        }

    }

    public static void generateInternationalOrderInfoDocx(InternationalOrderInfo order, File output) throws IOException, XDocReportException {
        generateInternationalOrderInfoDocx(order, new FileOutputStream(output));
    }

    public static void generateInternationalOrderInfoDocx(InternationalOrderInfo order, OutputStream output) throws IOException, XDocReportException {
            Collection<IXDocReportFactoryDiscovery> discoveries =
                    XDocReportRegistry.getRegistry().getReportFactoryDiscoveries();


            // 1) Load Docx file by filling Velocity template engine and cache
            // it to the registry
            InputStream in =
                    InternationalOrderInfoDocxReportWithVelocity.class.getClassLoader().getResourceAsStream( "report/InternationalOrderInfoDocxReportWithFreemarker.docx" );
            IXDocReport report = XDocReportRegistry.getRegistry().loadReport( in, TemplateEngineKind.Freemarker );
            // 2) Create fields metadata to manage lazy loop (#forech velocity)
            // for table row.
            // FieldsMetadata metadata = report.createFieldsMetadata();
            // metadata.addFieldAsList("developers.name");
            // metadata.addFieldAsList("developers.lastName");
            // metadata.addFieldAsList("developers.mail");

            // 3) Create context Java model
            IContext context = report.createContext();
            context.put( "order", order );
            // 4) Generate report by merging Java model with the Docx
            report.process( context, output );
    }
}
