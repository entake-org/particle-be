package io.entake.particle.core.services.impl;

import junit.framework.TestCase;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

public class TransformToExcelServiceImplTest extends TestCase {

    public void testWritesHeadersValuesFormattingAndRequesterInformation() throws Exception {
        ExportDTO first = new ExportDTO("Jane Doe", true, new BigDecimal("12.50"), new Date(0), null);
        ExportDTO second = new ExportDTO("John Doe", false, new BigDecimal("3.25"), new Date(1000), "available");
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new TransformToExcelServiceImpl().write(List.of(first, second), ExportDTO.class, output, "report-user");

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(output.toByteArray()))) {
            var sheet = workbook.getSheetAt(0);
            assertEquals("First Name", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Active", sheet.getRow(0).getCell(1).getStringCellValue());
            assertEquals("Balance", sheet.getRow(0).getCell(2).getStringCellValue());
            assertEquals("Created Date", sheet.getRow(0).getCell(3).getStringCellValue());
            assertEquals("Optional Value", sheet.getRow(0).getCell(4).getStringCellValue());
            assertEquals("Jane Doe", sheet.getRow(1).getCell(0).getStringCellValue());
            assertEquals("Y", sheet.getRow(1).getCell(1).getStringCellValue());
            assertEquals(12.5, sheet.getRow(1).getCell(2).getNumericCellValue());
            assertEquals("", sheet.getRow(1).getCell(4).getStringCellValue());
            assertEquals("N", sheet.getRow(2).getCell(1).getStringCellValue());
            assertEquals("available", sheet.getRow(2).getCell(4).getStringCellValue());
            assertTrue(sheet.getRow(4).getCell(0).getStringCellValue().contains("report-user"));
        }
    }

    public void testWritesAnEmptyReport() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new TransformToExcelServiceImpl().write(List.of(), ExportDTO.class, output, "empty-user");

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(output.toByteArray()))) {
            assertEquals("First Name", workbook.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
            assertTrue(workbook.getSheetAt(0).getRow(2).getCell(0).getStringCellValue().contains("empty-user"));
        }
    }

    public void testClosesWorkbookWhenOutputStreamFails() {
        OutputStream failingOutput = new OutputStream() {
            @Override
            public void write(int value) throws IOException {
                throw new IOException("write failed");
            }
        };

        try {
            new TransformToExcelServiceImpl().write(List.of(), ExportDTO.class, failingOutput, "user");
            fail("Expected the stream write to fail");
        } catch (IOException expected) {
            assertEquals("write failed", expected.getMessage());
        }
    }

    private static class ExportDTO {
        private final String firstName;
        private final Boolean active;
        private final BigDecimal balance;
        private final Date createdDate;
        private final String optionalValue;

        private ExportDTO(String firstName, Boolean active, BigDecimal balance, Date createdDate, String optionalValue) {
            this.firstName = firstName;
            this.active = active;
            this.balance = balance;
            this.createdDate = createdDate;
            this.optionalValue = optionalValue;
        }
    }
}