package hu.blackbelt.judo.platform.northwind.esm.report.internationalOrderInfo;

import hu.blackbelt.judo.dao.api.Payload;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.platform.northwind.esm.report.utils.ReportUtil;
import org.eclipse.emf.ecore.EClass;

import java.io.*;
import java.util.*;


public class InternationalOrderInfoReport {

    public static void generateExcelExport(List<Payload> list, File file, Class clazz, Map<String, Object> mask) {
        try (OutputStream template = new FileOutputStream("target/generated-sources/Template.xlsx")) {
            generateExcelExport(list, template, file, clazz, mask);
        } catch (IOException e) {
            throw new RuntimeException(e);
        };
    }

    public static void generateExcelExport(List<Payload> list, OutputStream output, File file, Class clazz, Map<String, Object> mask) throws IOException {
        if (list.size() > 0) {
            List<String> resultAttributes = new ArrayList<>();
            ReportUtil.createExcelTemplateForJXLS(output, resultAttributes, clazz, mask.keySet());
            ReportUtil.createExcelExport(output, file, list, resultAttributes, clazz);
        }
    }

    public static void generateExcelExport(List<Payload> list, File file, AsmModel asmModel, String fqName, Map<String, Object> mask) {
        try (OutputStream template = new FileOutputStream("target/generated-sources/Template.xlsx")) {
            generateExcelExport(list, template, file, asmModel, fqName, mask);
        } catch (IOException e) {
            throw new RuntimeException(e);
        };
    }

    public static void generateExcelExport(List<Payload> list, OutputStream template, File file, AsmModel asmModel, String fqName, Map<String, Object> mask) throws IOException {
        if (list.size() > 0) {
            List<String> resultAttributes = new ArrayList<>();
            AsmUtils asmUtils = new AsmUtils(asmModel.getResourceSet());
            EClass clazz = asmUtils.getClassByFQName(fqName).orElseThrow();
            ReportUtil.createExcelTemplateForJXLS(template, resultAttributes, clazz, mask.keySet());
            ReportUtil.createExcelExport(file, list, resultAttributes, clazz);
        }
    }
}