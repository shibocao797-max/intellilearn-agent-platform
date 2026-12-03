package com.ruoyi.web.controller.common;

import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.generator.util.GenUtils;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.List;
import java.util.ResourceBundle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnglishPublicationCompatibilityTest
{
    @Test
    void preservesLegacyChineseBooleanInputs()
    {
        assertTrue(Convert.toBool("\u662f"));
        assertFalse(Convert.toBool("\u5426"));
        assertTrue(Convert.toBool(" YES "));
        assertFalse(Convert.toBool("no"));
        assertNull(Convert.toBool("not-a-boolean"));
    }

    @Test
    void preservesChineseFinancialNumberConversion()
    {
        assertEquals("\u96f6\u5143\u6574", Convert.digitUppercase(0));
        assertEquals("\u58f9\u4f70\u8d30\u62fe\u53c1\u5143\u8086\u89d2\u4f0d\u5206",
                Convert.digitUppercase(123.45));
        assertEquals("\u8d1f\u58f9\u62fe\u5143\u6574", Convert.digitUppercase(-10));
    }

    @Test
    void preservesLegacyTableNameCleanupWithoutRemovingEnglishWords()
    {
        assertEquals("User", GenUtils.replaceText("\u82e5\u4f9dUser\u8868"));
        assertEquals("Tabletop Exercises", GenUtils.replaceText("Tabletop Exercises"));
        assertEquals("Users", GenUtils.replaceText("Users"));
    }

    @Test
    void supportsEnglishAndLegacyExcelNoteHeaders() throws Exception
    {
        try (XSSFWorkbook workbook = new XSSFWorkbook())
        {
            Sheet sheet = workbook.createSheet("Notes");
            ExcelUtil<NoteHeaders> util = new ExcelUtil<>(NoteHeaders.class);
            Field sheetField = ExcelUtil.class.getDeclaredField("sheet");
            sheetField.setAccessible(true);
            sheetField.set(util, sheet);

            util.setDataValidation(annotation("english"), sheet.createRow(0), 0);
            util.setDataValidation(annotation("legacy"), sheet.getRow(0), 1);
            util.setDataValidation(annotation("ordinary"), sheet.getRow(0), 2);

            assertEquals(6000, sheet.getColumnWidth(0));
            assertEquals(6000, sheet.getColumnWidth(1));
            assertEquals((int) ((16 + 0.72) * 256), sheet.getColumnWidth(2));
        }
    }

    @Test
    void defaultsToEnglishAndKeepsMessagePlaceholders()
    {
        assertEquals(Locale.ENGLISH, Constants.DEFAULT_LOCALE);
        ResourceBundle messages = ResourceBundle.getBundle("i18n/messages", Locale.ENGLISH);
        String lockMessage = MessageFormat.format(
                messages.getString("user.password.retry.limit.exceed"), 5, 10);
        assertEquals("Incorrect password: 5 failed attempts. Account locked for 10 minutes", lockMessage);
        assertEquals("Captcha has expired", messages.getString("user.jcaptcha.expire"));
        assertEquals("Operation successful", AjaxResult.success().get("msg"));
    }

    @Test
    void importsLegacyUserWorkbookHeadersAndValues() throws Exception
    {
        assertUserWorkbookImports(new String[] {
                "\u767b\u5f55\u540d\u79f0", "\u7528\u6237\u540d\u79f0", "\u7528\u6237\u90ae\u7bb1",
                "\u624b\u673a\u53f7\u7801", "\u7528\u6237\u6027\u522b", "\u8d26\u53f7\u72b6\u6001", "\u90e8\u95e8\u7f16\u53f7"
        }, "\u5973", "\u6b63\u5e38", false);
    }

    @Test
    void importsEnglishUserWorkbookHeadersAndValues() throws Exception
    {
        assertUserWorkbookImports(new String[] {
                "Login name", "User name", "User email", "Phone number", "Gender", "Account status", "Department ID"
        }, "Female", "Active", false);
    }

    @Test
    void prefersEnglishHeadersWhenLegacyAliasesAreAlsoPresent() throws Exception
    {
        assertUserWorkbookImports(new String[] {
                "Login name", "User name", "User email", "Phone number", "Gender", "Account status", "Department ID"
        }, "Female", "Active", true);
    }

    private static void assertUserWorkbookImports(String[] headers, String gender, String status,
            boolean includeLegacyDuplicate) throws Exception
    {
        byte[] data;
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("Users");
            org.apache.poi.ss.usermodel.Row header = sheet.createRow(0);
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(1);
            String[] values = {"legacy-user", "Legacy User", "legacy@example.test", "13800000000", gender, status, "101"};
            for (int column = 0; column < headers.length; column++)
            {
                header.createCell(column).setCellValue(headers[column]);
                row.createCell(column).setCellValue(values[column]);
            }
            if (includeLegacyDuplicate)
            {
                header.createCell(headers.length).setCellValue("\u767b\u5f55\u540d\u79f0");
                row.createCell(headers.length).setCellValue("wrong-user");
            }
            workbook.write(output);
            data = output.toByteArray();
        }
        List<SysUser> users = new ExcelUtil<>(SysUser.class).importExcel(new ByteArrayInputStream(data));
        assertEquals(1, users.size());
        SysUser user = users.get(0);
        assertNotNull(user, "Recognized workbook headers must produce a user record");
        assertEquals("legacy-user", user.getUserName());
        assertEquals("Legacy User", user.getNickName());
        assertEquals("legacy@example.test", user.getEmail());
        assertEquals("13800000000", user.getPhonenumber());
        assertEquals("1", user.getSex());
        assertEquals("0", user.getStatus());
        assertEquals(101L, user.getDeptId());
    }

    private static Excel annotation(String name) throws Exception
    {
        return NoteHeaders.class.getDeclaredField(name).getAnnotation(Excel.class);
    }

    private static class NoteHeaders
    {
        @Excel(name = "Note: optional value")
        private String english;

        @Excel(name = "\u6ce8\uff1aoptional value")
        private String legacy;

        @Excel(name = "Value", width = 16)
        private String ordinary;
    }
}
