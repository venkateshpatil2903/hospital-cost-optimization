// ============================================================
// EXCEL EXPORT SERVICE
// Package: com.hospital.optimizer.service
// Exports recommendation history to .xlsx using Apache POI
// Add to pom.xml: org.apache.poi:poi-ooxml:5.2.4
// ============================================================

package com.hospital.optimizer.service;

import com.hospital.optimizer.entity.RecommendationHistory;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@Slf4j
public class ExcelExportService {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");

    /**
     * Generates an Excel workbook containing the user's recommendation history.
     *
     * @param history List of RecommendationHistory records
     * @param username The requesting user's name (shown in title)
     * @return ByteArrayOutputStream with the .xlsx file content
     */
    public ByteArrayOutputStream exportRecommendationHistory(
            List<RecommendationHistory> history,
            String username) throws IOException {

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {

            // ── Styles ──────────────────────────────────────────
            CellStyle titleStyle = createTitleStyle(workbook);
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dateStyle = createDateStyle(workbook);
            CellStyle moneyStyle = createMoneyStyle(workbook);
            CellStyle scoreGoodStyle = createScoreStyle(workbook, new byte[]{(byte)25,(byte)135,(byte)84});
            CellStyle scoreMidStyle  = createScoreStyle(workbook, new byte[]{(byte)255,(byte)193,(byte)7});
            CellStyle scoreBadStyle  = createScoreStyle(workbook, new byte[]{(byte)220,(byte)53,(byte)69});

            // ── Sheet 1: Recommendation History ─────────────────
            XSSFSheet sheet = workbook.createSheet("Recommendation History");
            sheet.setColumnWidth(0, 6 * 256);      // Rank
            sheet.setColumnWidth(1, 28 * 256);     // Hospital
            sheet.setColumnWidth(2, 16 * 256);     // City
            sheet.setColumnWidth(3, 25 * 256);     // Treatment
            sheet.setColumnWidth(4, 14 * 256);     // Cost
            sheet.setColumnWidth(5, 14 * 256);     // Overall Score
            sheet.setColumnWidth(6, 14 * 256);     // Success Score
            sheet.setColumnWidth(7, 14 * 256);     // Cost Score
            sheet.setColumnWidth(8, 14 * 256);     // Quality Score
            sheet.setColumnWidth(9, 14 * 256);     // Insurance Score
            sheet.setColumnWidth(10, 22 * 256);    // Date

            // Title row
            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(28);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("Hospital Recommendation History — " + username);
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 10));

            // Header row
            Row headerRow = sheet.createRow(2);
            headerRow.setHeightInPoints(20);
            String[] headers = {
                "Rank", "Hospital", "City", "Treatment", "Cost (₹)",
                "Overall Score", "Success Score", "Cost Score",
                "Quality Score", "Insurance Score", "Generated At"
            };
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Data rows
            int rowIdx = 3;
            for (RecommendationHistory rec : history) {
                Row row = sheet.createRow(rowIdx++);
                row.setHeightInPoints(18);

                row.createCell(0).setCellValue(rec.getRank() != null ? rec.getRank() : 0);
                row.createCell(1).setCellValue(rec.getHospital().getName());
                row.createCell(2).setCellValue(rec.getHospital().getCity());
                row.createCell(3).setCellValue(rec.getTreatmentName() != null ? rec.getTreatmentName() : "");

                // Cost cell
                Cell costCell = row.createCell(4);
                if (rec.getEstimatedCost() != null) {
                    costCell.setCellValue(rec.getEstimatedCost().doubleValue());
                    costCell.setCellStyle(moneyStyle);
                }

                // Score cells with conditional formatting
                double overall = rec.getOverallScore() != null ? rec.getOverallScore() : 0;
                Cell scoreCell = row.createCell(5);
                scoreCell.setCellValue(overall);
                scoreCell.setCellStyle(overall >= 80 ? scoreGoodStyle
                                     : overall >= 60 ? scoreMidStyle
                                     : scoreBadStyle);

                row.createCell(6).setCellValue(rec.getSuccessScore()  != null ? rec.getSuccessScore()  : 0);
                row.createCell(7).setCellValue(rec.getCostScore()     != null ? rec.getCostScore()     : 0);
                row.createCell(8).setCellValue(rec.getQualityScore()  != null ? rec.getQualityScore()  : 0);
                row.createCell(9).setCellValue(rec.getInsuranceScore()!= null ? rec.getInsuranceScore(): 0);

                // Date cell
                Cell dateCell = row.createCell(10);
                if (rec.getCreatedAt() != null) {
                    dateCell.setCellValue(rec.getCreatedAt().format(DATE_FMT));
                    dateCell.setCellStyle(dateStyle);
                }
            }

            // Auto-filter on headers
            sheet.setAutoFilter(new CellRangeAddress(2, rowIdx - 1, 0, 10));
            sheet.createFreezePane(0, 3);   // Freeze title + header rows

            // ── Sheet 2: Score Formula Reference ────────────────
            XSSFSheet formulaSheet = workbook.createSheet("Scoring Formula");
            addFormulaReference(formulaSheet, workbook, headerStyle, titleStyle);

            // Write to stream
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            log.info("Excel export generated: {} rows for user={}", history.size(), username);
            return out;
        }
    }

    // ── Style helpers ──────────────────────────────────────────
    private CellStyle createTitleStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        XSSFFont font = wb.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        font.setColor(new XSSFColor(new byte[]{(byte)13,(byte)110,(byte)253}, null));
        style.setFont(font);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createHeaderStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        XSSFFont font = wb.createFont();
        font.setBold(true);
        font.setColor(new XSSFColor(new byte[]{(byte)255,(byte)255,(byte)255}, null));
        style.setFont(font);
        style.setFillForegroundColor(new XSSFColor(new byte[]{(byte)13,(byte)110,(byte)253}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        style.setWrapText(false);
        return style;
    }

    private CellStyle createDateStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);
        XSSFFont font = wb.createFont();
        font.setColor(new XSSFColor(new byte[]{(byte)108,(byte)117,(byte)125}, null));
        style.setFont(font);
        return style;
    }

    private CellStyle createMoneyStyle(XSSFWorkbook wb) {
        CellStyle style = wb.createCellStyle();
        DataFormat fmt = wb.createDataFormat();
        style.setDataFormat(fmt.getFormat("#,##0.00"));
        XSSFFont font = wb.createFont();
        font.setColor(new XSSFColor(new byte[]{(byte)25,(byte)135,(byte)84}, null));
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private CellStyle createScoreStyle(XSSFWorkbook wb, byte[] rgb) {
        CellStyle style = wb.createCellStyle();
        DataFormat fmt = wb.createDataFormat();
        style.setDataFormat(fmt.getFormat("0.00"));
        XSSFFont font = wb.createFont();
        font.setColor(new XSSFColor(rgb, null));
        font.setBold(true);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private void addFormulaReference(XSSFSheet sheet, XSSFWorkbook wb,
                                     CellStyle headerStyle, CellStyle titleStyle) {
        int r = 0;
        Row titleRow = sheet.createRow(r++);
        Cell tc = titleRow.createCell(0);
        tc.setCellValue("Recommendation Scoring Formula");
        tc.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 2));
        r++;

        String[][] data = {
            {"Dimension",        "Weight", "Normalization Method"},
            {"Success Rate",     "40%",    "Direct — successRate value (0–100)"},
            {"Cost Efficiency",  "30%",    "Inverse min-max: 100×(maxCost–cost)/(maxCost–minCost)"},
            {"Quality Rating",   "20%",    "Scale map: (rating–1)/4×100 (1–5 → 0–100)"},
            {"Insurance Score",  "10%",    "Tiered: ≥70% coverage→100, 30–69%→50, <30%→25, none→0"},
        };

        for (String[] rowData : data) {
            Row row = sheet.createRow(r++);
            for (int c = 0; c < rowData.length; c++) {
                Cell cell = row.createCell(c);
                cell.setCellValue(rowData[c]);
                if (r == 3) cell.setCellStyle(headerStyle);  // Header row styling
            }
        }

        sheet.setColumnWidth(0, 20 * 256);
        sheet.setColumnWidth(1, 10 * 256);
        sheet.setColumnWidth(2, 55 * 256);
    }
}
