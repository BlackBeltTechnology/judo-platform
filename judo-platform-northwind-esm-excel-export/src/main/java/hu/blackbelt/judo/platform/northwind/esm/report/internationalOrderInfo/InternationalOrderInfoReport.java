package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.platform.northwind.esm.report.utils.JxlExportUtil;

import java.io.*;
import java.util.*;


public class InternationalOrderInfoReport {

    public static void generateExport(String type, List<Payload> list, List<String> attributes, OutputStream output, Class clazz) throws IOException {
        JxlExportUtil.createExcelExport(clazz.getSimpleName(), output, list, JxlExportUtil.getAttributesFromClass(clazz), attributes);

    }

    public static void generateExport(String type, List<Payload> list, List<String> attributes, OutputStream output, AsmModel asmModel, String fqName) throws IOException {
        JxlExportUtil.createExcelExport(fqName, output, list, JxlExportUtil.getAttributesFromModel(asmModel, fqName), attributes);
    }

    public static InputStream generateExportToInputStream(String type, List<Payload> list, List<String> attributes, OutputStream output, Class clazz) throws IOException {
        return JxlExportUtil.createExcelExportToInputStream(clazz.getSimpleName(), output, list, JxlExportUtil.getAttributesFromClass(clazz), attributes);

    }

    public static InputStream generateExportToInputStream(String type, List<Payload> list, List<String> attributes, OutputStream output, AsmModel asmModel, String fqName) throws IOException {
        return JxlExportUtil.createExcelExportToInputStream(fqName, output, list, JxlExportUtil.getAttributesFromModel(asmModel, fqName), attributes);
    }
}

