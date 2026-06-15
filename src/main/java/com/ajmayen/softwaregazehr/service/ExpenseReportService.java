package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.ExpenseReportFile;
import com.ajmayen.softwaregazehr.model.Expense;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExpenseReportService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DecimalFormat MONEY_FORMAT = new DecimalFormat("#,##0.00");

    public ExpenseReportFile exportAsPdf(List<Expense> expenses,
                                         String reportTitle,
                                         LocalDate startDate,
                                         LocalDate endDate) {
        BigDecimal total = expenses.stream()
                .map(Expense::getAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<List<PdfLine>> pages = buildReportPages(expenses, reportTitle, startDate, endDate, total);
        byte[] pdfBytes = createPdf(pages);
        String fileName = toSafeFileName(reportTitle) + ".pdf";
        return new ExpenseReportFile(fileName, "application/pdf", pdfBytes);
    }

    private List<List<PdfLine>> buildReportPages(List<Expense> expenses,
                                                 String reportTitle,
                                                 LocalDate startDate,
                                                 LocalDate endDate,
                                                 BigDecimal total) {
        List<String> rows = new ArrayList<>();
        rows.add(formatRow("Date", "Bill Type", "Tag", "Amount", "Comment", "Slip"));
        rows.add("-".repeat(134));

        for (Expense expense : expenses) {
            rows.add(formatRow(
                    safeDate(expense.getDate()),
                    nullToBlank(expense.getBillType()),
                    nullToBlank(String.valueOf(expense.getTag())),
                    MONEY_FORMAT.format(expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount()),
                    nullToBlank(expense.getComment()),
                    expense.getScreenshot() == null || expense.getScreenshot().length == 0 ? "No" : "Yes"
            ));
        }

        if (expenses.isEmpty()) {
            rows.add("No expense data found for the selected period.");
        }

        List<List<PdfLine>> pages = new ArrayList<>();
        int rowIndex = 0;
        int pageNumber = 1;
        final int firstPageRows = 28;
        final int nextPageRows = 34;

        while (rowIndex < rows.size()) {
            List<PdfLine> page = new ArrayList<>();
            page.add(new PdfLine(reportTitle, 16));
            page.add(new PdfLine("Period: " + safeDate(startDate) + " to " + safeDate(endDate), 10));
            page.add(new PdfLine("Generated: " + LocalDateTime.now().format(DATE_TIME_FORMAT), 10));
            page.add(new PdfLine("Total Records: " + expenses.size() + "    Total Amount: " + MONEY_FORMAT.format(total), 10));
            page.add(new PdfLine(" ", 8));

            int limit = pageNumber == 1 ? firstPageRows : nextPageRows;
            int count = 0;
            while (rowIndex < rows.size() && count < limit) {
                page.add(new PdfLine(rows.get(rowIndex), 8));
                rowIndex++;
                count++;
            }
            page.add(new PdfLine(" ", 8));
            page.add(new PdfLine("Page " + pageNumber, 8));
            pages.add(page);
            pageNumber++;
        }

        if (pages.isEmpty()) {
            List<PdfLine> page = new ArrayList<>();
            page.add(new PdfLine(reportTitle, 16));
            page.add(new PdfLine("No expense data found for the selected period.", 10));
            pages.add(page);
        }

        return pages;
    }

    private String formatRow(String date, String billType, String tag, String amount, String comment, String slip) {
        return fit(date, 10) + " | "
                + fit(billType, 22) + " | "
                + fit(tag, 16) + " | "
                + fitLeftPad(amount, 12) + " | "
                + fit(comment, 50) + " | "
                + fit(slip, 12);
    }

    private byte[] createPdf(List<List<PdfLine>> pages) {
        List<String> objects = new ArrayList<>();
        List<Integer> pageObjectNumbers = new ArrayList<>();

        objects.add("<< /Type /Catalog /Pages 2 0 R >>");
        objects.add("");
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>");

        for (int i = 0; i < pages.size(); i++) {
            int pageObjNumber = 4 + (i * 2);
            int contentObjNumber = pageObjNumber + 1;
            pageObjectNumbers.add(pageObjNumber);
            String content = buildPageContent(pages.get(i));
            objects.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 842 595] "
                    + "/Resources << /Font << /F1 3 0 R >> >> "
                    + "/Contents " + contentObjNumber + " 0 R >>");
            objects.add("<< /Length " + content.getBytes(StandardCharsets.ISO_8859_1).length + " >>\nstream\n"
                    + content + "\nendstream");
        }

        StringBuilder kids = new StringBuilder();
        for (Integer pageObjectNumber : pageObjectNumbers) {
            kids.append(pageObjectNumber).append(" 0 R ");
        }
        objects.set(1, "<< /Type /Pages /Kids [" + kids + "] /Count " + pages.size() + " >>");

        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));
            List<Integer> offsets = new ArrayList<>();
            offsets.add(0);

            for (int i = 0; i < objects.size(); i++) {
                offsets.add(out.size());
                String object = (i + 1) + " 0 obj\n" + objects.get(i) + "\nendobj\n";
                out.write(object.getBytes(StandardCharsets.ISO_8859_1));
            }

            int xrefStart = out.size();
            out.write(("xref\n0 " + (objects.size() + 1) + "\n").getBytes(StandardCharsets.ISO_8859_1));
            out.write("0000000000 65535 f \n".getBytes(StandardCharsets.ISO_8859_1));
            for (int i = 1; i < offsets.size(); i++) {
                out.write(String.format("%010d 00000 n \n", offsets.get(i)).getBytes(StandardCharsets.ISO_8859_1));
            }
            out.write(("trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\n"
                    + "startxref\n" + xrefStart + "\n%%EOF").getBytes(StandardCharsets.ISO_8859_1));
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate PDF report", e);
        }
    }

    private String buildPageContent(List<PdfLine> lines) {
        StringBuilder content = new StringBuilder();
        int y = 560;
        for (PdfLine line : lines) {
            int fontSize = line.fontSize();
            content.append("BT /F1 ")
                    .append(fontSize)
                    .append(" Tf 35 ")
                    .append(y)
                    .append(" Td (")
                    .append(escapePdfText(line.text()))
                    .append(") Tj ET\n");
            y -= fontSize >= 14 ? 22 : 14;
        }
        return content.toString();
    }

    private String fit(String value, int width) {
        String text = normalize(value);
        if (text.length() > width) {
            return text.substring(0, Math.max(width - 3, 0)) + "...";
        }
        return String.format("%-" + width + "s", text);
    }

    private String fitLeftPad(String value, int width) {
        String text = normalize(value);
        if (text.length() > width) {
            return text.substring(0, width);
        }
        return String.format("%" + width + "s", text);
    }

    private String normalize(String value) {
        if (value == null) return "";
        return value.replaceAll("\\s+", " ").trim();
    }

    private String safeDate(LocalDate date) {
        return date == null ? "" : date.format(DATE_FORMAT);
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }

    private String escapePdfText(String text) {
        String normalized = normalize(text)
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
        StringBuilder safe = new StringBuilder();
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            safe.append(c <= 255 ? c : '?');
        }
        return safe.toString();
    }

    private String toSafeFileName(String title) {
        return normalize(title).replaceAll("[^a-zA-Z0-9-_]", "-").replaceAll("-+", "-");
    }

    private record PdfLine(String text, int fontSize) {
    }
}
