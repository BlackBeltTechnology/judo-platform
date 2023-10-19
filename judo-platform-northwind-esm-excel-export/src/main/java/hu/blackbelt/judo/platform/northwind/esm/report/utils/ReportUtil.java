package hu.blackbelt.judo.platform.northwind.esm.report.utils;

import hu.blackbelt.judo.dao.api.Payload;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.jxls.area.XlsArea;
import org.jxls.command.EachCommand;
import org.jxls.common.CellRef;
import org.jxls.common.Context;
import org.jxls.transform.Transformer;
import org.jxls.util.TransformerFactory;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

import java.io.*;
@Slf4j
public class ReportUtil {
    private static String TEMPLATE_SHEET_NAME = "Template";
    private static String RESULT_SHEET_NAME = "Result";
    private static String METHOD_PREFIX = "get";

    public static void createExcelTemplateForJXLS(OutputStream os, List<String> resultAttributes, Class clazz, Set<String> mask) throws IOException {
        Workbook workbook = new XSSFWorkbook();
        workbook.createSheet(TEMPLATE_SHEET_NAME);
        workbook.getSheet(TEMPLATE_SHEET_NAME).createRow(0);
        workbook.getSheet(TEMPLATE_SHEET_NAME).createRow(1);

        int column = 0;

        CreationHelper createHelper = workbook.getCreationHelper();
        CellStyle timeCellStyle = workbook.createCellStyle();
        timeCellStyle.setDataFormat(
                createHelper.createDataFormat().getFormat("hh:mm:ss"));
        CellStyle dateCellStyle = workbook.createCellStyle();
        dateCellStyle.setDataFormat(
                createHelper.createDataFormat().getFormat("yyyy.mm.dd."));
        CellStyle dateTimeCellStyle = workbook.createCellStyle();
        dateTimeCellStyle.setDataFormat(
                createHelper.createDataFormat().getFormat("yyyy.mm.dd. hh:mm:ss"));

        for (int i = 0; i < clazz.getDeclaredMethods().length; i++) {
            Method method = clazz.getDeclaredMethods()[i];
            String attributeName = "";
            String methodName = method.getName();

            if (methodName.startsWith(METHOD_PREFIX) && !methodName.equals(METHOD_PREFIX)) {
                char attributeNameFirstLetter = methodName.charAt(METHOD_PREFIX.length());
                if (attributeNameFirstLetter != '_') {
                    attributeName = Character.toLowerCase(attributeNameFirstLetter) + methodName.substring(METHOD_PREFIX.length() + 1);
                }
            }

            if (!attributeName.isBlank()) {
                if(mask.contains(attributeName)) {
                    workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(0).createCell(column).setCellValue(attributeName);
                    workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(1).createCell(column).setCellValue("${" + clazz.getName() + "." + attributeName + "}");
                    Class<?> returnType = method.getReturnType();

                    if (returnType.equals(Optional.class)) {
                        Type genericType = method.getGenericReturnType();
                        if (genericType instanceof ParameterizedType) {
                            Type[] actualTypeArguments = ((ParameterizedType) genericType).getActualTypeArguments();
                            if (actualTypeArguments.length > 0 && actualTypeArguments[0] instanceof Class) {
                                returnType = (Class<?>) actualTypeArguments[0];
                            }
                        }
                    }

                    if (returnType.equals(LocalDateTime.class)) {
                        workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(1).getCell(column).setCellStyle(dateTimeCellStyle);
                    } else if (returnType.equals(LocalDate.class)) {
                        workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(1).getCell(column).setCellStyle(dateCellStyle);
                    } else if (returnType.equals(LocalTime.class)) {
                        workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(1).getCell(column).setCellStyle(timeCellStyle);
                    }

                    resultAttributes.add(attributeName);
                    column++;
                    }
                }
            }

        workbook.write(os);

    }

    public static void createExcelExport(OutputStream os, File file, List<Payload> list, List<String> attributes, Class clazz) throws IOException {
        if (attributes.size() > 0) {
            try(InputStream is = new FileInputStream("target/generated-sources/Template.xlsx")) {
                try (OutputStream oss = new FileOutputStream(file)) {
                    char column = ((char) ((int) 'A' + attributes.size()));

                    list.forEach(payload -> {
                        Set<String> keySet = payload.keySet();
                        keySet.forEach(key -> {
                            Object value = payload.get(key);

                            if (value instanceof Optional<?>) {
                                payload.put(key, ((Optional<?>) value).orElseThrow());
                            }
                        });
                    });

                    Transformer transformer = TransformerFactory.createTransformer(is, oss);
                    XlsArea xlsArea = new XlsArea(TEMPLATE_SHEET_NAME + "!A1:" + column + list.size() + 1, transformer);
                    XlsArea employeeArea = new XlsArea(TEMPLATE_SHEET_NAME + "!A2:" + column + "2", transformer);
                    EachCommand employeeEachCommand = new EachCommand(clazz.getName(), "list", employeeArea);
                    xlsArea.addCommand("A2:" + column +"2", employeeEachCommand);
                    Context context = new Context();
                    context.putVar("list", list);
                    xlsArea.applyAt(new CellRef(RESULT_SHEET_NAME + "!A1"), context);
                    transformer.write();
                }
            }
        }
    }

    public static void createExcelTemplateForJXLS(OutputStream os, List<String> resultAttributes, EClass clazz, Set<String> mask) throws IOException {

        Workbook workbook = new XSSFWorkbook();
        workbook.createSheet(TEMPLATE_SHEET_NAME);
        workbook.getSheet(TEMPLATE_SHEET_NAME).createRow(0);
        workbook.getSheet(TEMPLATE_SHEET_NAME).createRow(1);

        int column = 0;

        CreationHelper createHelper = workbook.getCreationHelper();
        CellStyle timeCellStyle = workbook.createCellStyle();
        timeCellStyle.setDataFormat(
                createHelper.createDataFormat().getFormat("hh:mm:ss"));
        CellStyle dateCellStyle = workbook.createCellStyle();
        dateCellStyle.setDataFormat(
                createHelper.createDataFormat().getFormat("yyyy.mm.dd."));
        CellStyle dateTimeCellStyle = workbook.createCellStyle();
        dateTimeCellStyle.setDataFormat(
                createHelper.createDataFormat().getFormat("yyyy.mm.dd. hh:mm:ss"));

        EList<EAttribute> attributes = clazz.getEAllAttributes();
        for (int i = 0; i < attributes.size(); i++) {
            EAttribute attribute = attributes.get(i);
            String attributeName = attribute.getName();

            if (!attributeName.isBlank() && attributeName.charAt(0) != '_' && mask.contains(attributeName)) {
                workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(0).createCell(column).setCellValue(attributeName);
                workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(1).createCell(column).setCellValue("${" + clazz.getName() + "." + attributeName + "}");
                Class attributeType = attribute.getEType().getInstanceClass();

                if (attributeType.equals(LocalDateTime.class)) {
                    workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(1).getCell(column).setCellStyle(dateTimeCellStyle);
                } else if (attributeType.equals(LocalDate.class)) {
                    workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(1).getCell(column).setCellStyle(dateCellStyle);
                } else if (attributeType.equals(LocalTime.class)) {
                    workbook.getSheet(TEMPLATE_SHEET_NAME).getRow(1).getCell(column).setCellStyle(timeCellStyle);
                }
                resultAttributes.add(attributeName);
                column++;
            }
        }

        workbook.write(os);

    }

    public static void createExcelExport(File file, List<Payload> list, List<String> attributes, EClass clazz) throws IOException {
        if (attributes.size() > 0) {
            try(InputStream is = new FileInputStream("target/generated-sources/Template.xlsx")) {
                try (OutputStream os = new FileOutputStream(file)) {
                    char column = ((char) ((int) 'A' + attributes.size()));

                    list.forEach(payload -> {
                        Set<String> keySet = payload.keySet();
                        keySet.forEach(key -> {
                            Object value = payload.get(key);

                            if (value instanceof Optional<?>) {
                                payload.put(key, ((Optional<?>) value).orElseThrow());
                            }
                        });
                    });

                    Transformer transformer = TransformerFactory.createTransformer(is, os);
                    XlsArea xlsArea = new XlsArea(TEMPLATE_SHEET_NAME + "!A1:" + column + list.size() + 1, transformer);
                    XlsArea employeeArea = new XlsArea(TEMPLATE_SHEET_NAME + "!A2:" + column + "2", transformer);
                    EachCommand employeeEachCommand = new EachCommand(clazz.getName(), "list", employeeArea);
                    xlsArea.addCommand("A2:" + column +"2", employeeEachCommand);
                    Context context = new Context();
                    context.putVar("list", list);
                    xlsArea.applyAt(new CellRef(RESULT_SHEET_NAME + "!A1"), context);
                    transformer.write();
                }
            }
        }
    }
}
