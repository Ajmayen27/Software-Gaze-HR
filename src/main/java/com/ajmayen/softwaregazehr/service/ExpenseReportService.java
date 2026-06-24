package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.dto.ExpenseReportFile;
import com.ajmayen.softwaregazehr.model.Expense;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDEmbeddedFilesNameTreeNode;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentNameDictionary;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification;
import org.apache.pdfbox.pdmodel.common.filespecification.PDEmbeddedFile;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitDestination;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.apache.pdfbox.pdmodel.interactive.viewerpreferences.PDViewerPreferences;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ExpenseReportService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DecimalFormat MONEY_FORMAT = new DecimalFormat("#,##0.00");
    private static final PDType1Font FONT_REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font FONT_BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final Color DARK = new Color(31, 41, 55);
    private static final Color ORANGE = new Color(245, 166, 35);
    private static final Color MUTED = new Color(85, 85, 85);
    private static final Color BORDER = new Color(204, 204, 204);
    private static final Color ALT_ROW = new Color(247, 247, 247);
    private static final Color SUBTOTAL = new Color(237, 237, 237);

    public ExpenseReportFile exportAsPdf(List<Expense> expenses,
                                         String reportTitle,
                                         LocalDate startDate,
                                         LocalDate endDate) {
        BigDecimal total = totalAmount(expenses);

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Map<String, PDComplexFileSpecification> embeddedFiles = new LinkedHashMap<>();
            PDDocumentOutline outline = new PDDocumentOutline();
            document.getDocumentCatalog().setDocumentOutline(outline);
            document.getDocumentCatalog().setViewerPreferences(new PDViewerPreferences(document.getDocumentCatalog().getCOSObject()));

            drawStyledReport(document, outline, expenses, startDate, endDate, total);
            addSlipAttachmentsAndPreviewPages(document, outline, expenses, embeddedFiles);
            applyEmbeddedFiles(document, embeddedFiles);

            outline.openNode();
            document.save(out);
            String fileName = toSafeFileName(reportTitle) + ".pdf";
            return new ExpenseReportFile(fileName, "application/pdf", out.toByteArray());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate expense report PDF", ex);
        }
    }

    private void drawStyledReport(PDDocument document,
                                  PDDocumentOutline outline,
                                  List<Expense> expenses,
                                  LocalDate startDate,
                                  LocalDate endDate,
                                  BigDecimal total) throws IOException {
        ReportPage page = new ReportPage(document);
        addOutlineItem(outline, page.page, "Date-Wise Expense Report");
        drawHeader(page, startDate, endDate);

        Map<LocalDate, List<Expense>> groupedExpenses = groupByDate(expenses);
        if (groupedExpenses.isEmpty()) {
            page.ensureSpace(42);
            page.drawText("No expense data found for the selected period.", page.margin, page.y, 10, FONT_REGULAR, DARK);
            page.y -= 22;
        } else {
            for (Map.Entry<LocalDate, List<Expense>> entry : groupedExpenses.entrySet()) {
                drawDateSection(page, entry.getKey(), entry.getValue());
            }
        }

        drawGrandTotal(page, total);
        drawSignatures(page);
        page.close();
    }

    private void drawHeader(ReportPage page, LocalDate startDate, LocalDate endDate) throws IOException {
        drawLogo(page);
        page.y -= 10;
        page.drawCenteredText("Phone: 01988340833   |   Website: https://www.softwaregaze.com", page.y, 8, FONT_REGULAR, MUTED);
        page.y -= 38;
        page.drawCenteredText("DATE-WISE EXPENSE REPORT", page.y, 18, FONT_BOLD, DARK);
        page.y -= 18;
        page.drawCenteredText("Period: " + safeDate(startDate) + " to " + safeDate(endDate), page.y, 9, FONT_REGULAR, MUTED);
        page.y -= 18;
        page.drawLine(page.margin, page.y, page.pageWidth - page.margin, page.y, ORANGE, 3);
        page.y -= 30;
        page.justStarted = false;
    }

    private void drawLogo(ReportPage page) throws IOException {
        byte[] logoBytes = readLogoBytes();
        if (logoBytes == null) {
            page.drawCenteredText("SOFTWARE GAZE", page.y, 20, FONT_BOLD, DARK);
            page.y -= 26;
            page.drawCenteredText("CODE THE FUTURE WITH US", page.y, 10, FONT_REGULAR, ORANGE);
            return;
        }

        PDImageXObject logo = PDImageXObject.createFromByteArray(page.document, logoBytes, "company-logo.jpeg");
        float maxWidth = 210;
        float maxHeight = 75;
        float scale = Math.min(maxWidth / logo.getWidth(), maxHeight / logo.getHeight());
        float width = logo.getWidth() * scale;
        float height = logo.getHeight() * scale;
        float x = (page.pageWidth - width) / 2;
        page.content.drawImage(logo, x, page.y - height, width, height);
        page.y -= height;
    }

    private byte[] readLogoBytes() throws IOException {
        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("static/assets/company-logo.jpeg")) {
            return inputStream == null ? null : inputStream.readAllBytes();
        }
    }

    private void drawDateSection(ReportPage page, LocalDate date, List<Expense> expenses) throws IOException {
        page.ensureSpace(92);
        page.drawText(safeDate(date), page.margin, page.y, 12, FONT_BOLD, DARK);
        page.y -= 18;

        float[] widths = {92, 92, 58, 178, 90};
        drawTableHeader(page, widths);

        BigDecimal subtotal = BigDecimal.ZERO;
        int rowIndex = 0;
        for (Expense expense : expenses) {
            BigDecimal amount = expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount();
            subtotal = subtotal.add(amount);
            boolean newPage = page.ensureSpace(48);
            if (newPage) {
                page.drawText(safeDate(date) + " (continued)", page.margin, page.y, 12, FONT_BOLD, DARK);
                page.y -= 18;
                drawTableHeader(page, widths);
            }
            drawExpenseRow(page, expense, widths, rowIndex % 2 == 1);
            rowIndex++;
        }

        page.ensureSpace(34);
        drawSubtotalRow(page, widths, subtotal);
        page.y -= 18;
    }

    private void drawTableHeader(ReportPage page, float[] widths) throws IOException {
        String[] headers = {"Name", "Category", "Tag", "Comment", "Cost (BDT)"};
        drawRowBackground(page, page.margin, page.y, widths, DARK);
        float x = page.margin;
        for (int i = 0; i < headers.length; i++) {
            page.drawText(headers[i], x + 6, page.y - 13, 8, FONT_BOLD, Color.WHITE);
            x += widths[i];
        }
        drawRowBorders(page, page.margin, page.y, widths, 20);
        page.y -= 20;
    }

    private void drawExpenseRow(ReportPage page,
                                Expense expense,
                                float[] widths,
                                boolean alternate) throws IOException {
        if (alternate) {
            drawRowBackground(page, page.margin, page.y, widths, ALT_ROW);
        }
        String[] values = {
                nullToBlank(expense.getBillType()),
                nullToBlank(expense.getBillType()),
                expense.getTag() == null ? "" : expense.getTag().name(),
                blankAsDash(expense.getComment()),
                MONEY_FORMAT.format(expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount())
        };
        float x = page.margin;
        for (int i = 0; i < values.length; i++) {
            boolean rightAlign = i == values.length - 1;
            String text = fit(values[i], widths[i] - 12, 8);
            float textX = rightAlign ? x + widths[i] - 6 - textWidth(text, FONT_REGULAR, 8) : x + 6;
            page.drawText(text, textX, page.y - 13, 8, FONT_REGULAR, DARK);
            x += widths[i];
        }
        drawRowBorders(page, page.margin, page.y, widths, 20);
        page.y -= 20;
    }

    private void drawSubtotalRow(ReportPage page, float[] widths, BigDecimal subtotal) throws IOException {
        drawRowBackground(page, page.margin, page.y, widths, SUBTOTAL);
        float labelWidth = widths[0] + widths[1] + widths[2] + widths[3];
        page.drawText("Subtotal", page.margin + labelWidth - 52, page.y - 13, 8, FONT_BOLD, DARK);
        String amount = MONEY_FORMAT.format(subtotal);
        float amountX = page.margin + labelWidth + widths[4] - 6 - textWidth(amount, FONT_BOLD, 8);
        page.drawText(amount, amountX, page.y - 13, 8, FONT_BOLD, DARK);
        drawRowBorders(page, page.margin, page.y, widths, 20);
        page.y -= 20;
    }

    private void drawGrandTotal(ReportPage page, BigDecimal total) throws IOException {
        page.ensureSpace(58);
        float width = page.pageWidth - (page.margin * 2);
        page.drawFilledRect(page.margin, page.y - 34, width, 34, DARK);
        page.drawText("GRAND TOTAL", page.margin + 14, page.y - 22, 11, FONT_BOLD, Color.WHITE);
        String amount = MONEY_FORMAT.format(total) + " BDT";
        page.drawText(amount, page.margin + width - 14 - textWidth(amount, FONT_BOLD, 11),
                page.y - 22, 11, FONT_BOLD, ORANGE);
        page.y -= 58;
    }

    private void drawSignatures(ReportPage page) throws IOException {
        page.ensureSpace(92);
        float blockWidth = (page.pageWidth - (page.margin * 2) - 54) / 2;
        float leftX = page.margin;
        float rightX = page.margin + blockWidth + 54;

        page.drawText("Prepared By: Auto Generated Report", leftX, page.y, 9, FONT_REGULAR, DARK);
        page.drawText("Approved By", rightX, page.y, 9, FONT_REGULAR, DARK);
        page.y -= 56;
        page.drawLine(leftX, page.y, leftX + blockWidth, page.y, new Color(136, 136, 136), 0.8f);
        page.drawLine(rightX, page.y, rightX + blockWidth, page.y, new Color(136, 136, 136), 0.8f);
        page.y -= 20;
    }

    private void drawRowBackground(ReportPage page, float x, float y, float[] widths, Color color) throws IOException {
        float totalWidth = 0;
        for (float width : widths) {
            totalWidth += width;
        }
        page.drawFilledRect(x, y - 20, totalWidth, 20, color);
    }

    private void drawRowBorders(ReportPage page, float x, float y, float[] widths, float height) throws IOException {
        float currentX = x;
        for (float width : widths) {
            page.drawStrokedRect(currentX, y - height, width, height, BORDER, 0.5f);
            currentX += width;
        }
    }

    private Map<LocalDate, List<Expense>> groupByDate(List<Expense> expenses) {
        Map<LocalDate, List<Expense>> grouped = new LinkedHashMap<>();
        for (Expense expense : expenses) {
            grouped.computeIfAbsent(expense.getDate(), ignored -> new ArrayList<>()).add(expense);
        }
        return grouped;
    }

    private BigDecimal totalAmount(List<Expense> expenses) {
        return expenses.stream()
                .map(Expense::getAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void addSlipAttachmentsAndPreviewPages(PDDocument document,
                                                   PDDocumentOutline outline,
                                                   List<Expense> expenses,
                                                   Map<String, PDComplexFileSpecification> embeddedFiles) throws IOException {
        for (Expense expense : expenses) {
            if (!hasSlip(expense)) {
                continue;
            }

            String fileName = buildSlipFileName(expense);
            embeddedFiles.put(fileName, buildEmbeddedFile(document, expense, fileName));

            if (isPreviewableImage(expense)) {
                addImageSlipPage(document, outline, expense, fileName);
            } else if (isPdfSlip(expense)) {
                addPdfSlipPages(document, outline, expense, fileName);
            } else {
                addAttachmentNotePage(document, outline, expense, fileName);
            }
        }
    }

    private PDComplexFileSpecification buildEmbeddedFile(PDDocument document,
                                                         Expense expense,
                                                         String fileName) throws IOException {
        byte[] slipBytes = expense.getScreenshot();
        PDComplexFileSpecification fileSpecification = new PDComplexFileSpecification();
        fileSpecification.setFile(fileName);
        fileSpecification.setFileUnicode(fileName);
        fileSpecification.getCOSObject().setName("AFRelationship", "Data");

        PDEmbeddedFile embeddedFile = new PDEmbeddedFile(document, new ByteArrayInputStream(slipBytes));
        embeddedFile.setSubtype(nullToBlank(expense.getImageType()));
        embeddedFile.setSize(slipBytes.length);
        embeddedFile.setCreationDate(Calendar.getInstance());
        embeddedFile.setModDate(Calendar.getInstance());
        fileSpecification.setEmbeddedFile(embeddedFile);
        fileSpecification.setEmbeddedFileUnicode(embeddedFile);
        return fileSpecification;
    }

    private void applyEmbeddedFiles(PDDocument document,
                                    Map<String, PDComplexFileSpecification> embeddedFiles) throws IOException {
        if (embeddedFiles.isEmpty()) {
            return;
        }

        PDEmbeddedFilesNameTreeNode embeddedFilesTree = new PDEmbeddedFilesNameTreeNode();
        embeddedFilesTree.setNames(embeddedFiles);

        PDDocumentNameDictionary names = new PDDocumentNameDictionary(document.getDocumentCatalog());
        names.setEmbeddedFiles(embeddedFilesTree);
        document.getDocumentCatalog().setNames(names);

        COSArray associatedFiles = new COSArray();
        for (PDComplexFileSpecification specification : embeddedFiles.values()) {
            associatedFiles.add(specification.getCOSObject());
        }
        document.getDocumentCatalog().getCOSObject().setItem(COSName.AF, associatedFiles);
    }

    private void addImageSlipPage(PDDocument document,
                                  PDDocumentOutline outline,
                                  Expense expense,
                                  String fileName) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        addOutlineItem(outline, page, "Slip - Expense #" + expense.getId());

        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
            float pageWidth = page.getMediaBox().getWidth();
            float pageHeight = page.getMediaBox().getHeight();
            float margin = 42;
            float y = pageHeight - margin;

            drawText(content, "Transaction Slip", margin, y, 15, FONT_BOLD, DARK);
            y -= 18;
            drawText(content, "Expense #" + expense.getId() + " | " + safeDate(expense.getDate())
                            + " | " + nullToBlank(expense.getBillType())
                            + " | BDT " + MONEY_FORMAT.format(expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount()),
                    margin, y, 9, FONT_REGULAR, DARK);
            y -= 18;
            drawText(content, "Attached file: " + fileName, margin, y, 8, FONT_REGULAR, MUTED);

            PDImageXObject image = PDImageXObject.createFromByteArray(document, expense.getScreenshot(), fileName);
            float availableWidth = pageWidth - (margin * 2);
            float availableHeight = y - 42;
            float scale = Math.min(availableWidth / image.getWidth(), availableHeight / image.getHeight());
            float imageWidth = image.getWidth() * scale;
            float imageHeight = image.getHeight() * scale;
            float x = margin + ((availableWidth - imageWidth) / 2);
            float imageY = 36 + ((availableHeight - imageHeight) / 2);
            content.drawImage(image, x, imageY, imageWidth, imageHeight);
        } catch (IOException ex) {
            document.removePage(page);
            addAttachmentNotePage(document, outline, expense, fileName);
        }
    }

    private void addPdfSlipPages(PDDocument document,
                                 PDDocumentOutline outline,
                                 Expense expense,
                                 String fileName) throws IOException {
        try (PDDocument slipDocument = Loader.loadPDF(expense.getScreenshot())) {
            if (slipDocument.getNumberOfPages() == 0) {
                addAttachmentNotePage(document, outline, expense, fileName);
                return;
            }

            boolean firstImportedPage = true;
            for (PDPage sourcePage : slipDocument.getPages()) {
                PDPage importedPage = document.importPage(sourcePage);
                if (firstImportedPage) {
                    addOutlineItem(outline, importedPage, "Slip - Expense #" + expense.getId());
                    firstImportedPage = false;
                }
            }
        } catch (IOException ex) {
            addAttachmentNotePage(document, outline, expense, fileName);
        }
    }

    private void addAttachmentNotePage(PDDocument document,
                                       PDDocumentOutline outline,
                                       Expense expense,
                                       String fileName) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        addOutlineItem(outline, page, "Attachment - Expense #" + expense.getId());

        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
            float y = page.getMediaBox().getHeight() - 56;
            drawText(content, "Transaction Slip Attached", 42, y, 15, FONT_BOLD, DARK);
            y -= 24;
            drawText(content, "Expense ID: " + expense.getId(), 42, y, 10, FONT_REGULAR, DARK);
            y -= 16;
            drawText(content, "Date: " + safeDate(expense.getDate()), 42, y, 10, FONT_REGULAR, DARK);
            y -= 16;
            drawText(content, "Bill Type: " + nullToBlank(expense.getBillType()), 42, y, 10, FONT_REGULAR, DARK);
            y -= 16;
            drawText(content, "Amount: BDT " + MONEY_FORMAT.format(expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount()), 42, y, 10, FONT_REGULAR, DARK);
            y -= 24;
            drawText(content, "The original transaction slip is embedded in this PDF as an attachment.", 42, y, 10, FONT_REGULAR, DARK);
            y -= 16;
            drawText(content, "Attachment name: " + fileName, 42, y, 10, FONT_BOLD, DARK);
        }
    }

    private void addOutlineItem(PDDocumentOutline outline, PDPage page, String title) {
        PDPageFitDestination destination = new PDPageFitDestination();
        destination.setPage(page);
        PDOutlineItem item = new PDOutlineItem();
        item.setDestination(destination);
        item.setTitle(title);
        outline.addLast(item);
    }

    private void drawText(PDPageContentStream content,
                          String text,
                          float x,
                          float y,
                          int fontSize,
                          PDType1Font font,
                          Color color) throws IOException {
        content.beginText();
        content.setNonStrokingColor(color);
        content.setFont(font, fontSize);
        content.newLineAtOffset(x, y);
        content.showText(safePdfText(text));
        content.endText();
    }

    private float textWidth(String text, PDType1Font font, int fontSize) throws IOException {
        return font.getStringWidth(safePdfText(text)) / 1000 * fontSize;
    }

    private String fit(String value, float width, int fontSize) throws IOException {
        String text = normalize(value);
        while (!text.isEmpty() && textWidth(text, FONT_REGULAR, fontSize) > width) {
            text = text.substring(0, text.length() - 1);
        }
        if (!normalize(value).equals(text) && text.length() > 3) {
            text = text.substring(0, text.length() - 3) + "...";
        }
        return text;
    }

    private boolean hasSlip(Expense expense) {
        return expense.getScreenshot() != null && expense.getScreenshot().length > 0;
    }

    private boolean isPreviewableImage(Expense expense) {
        String contentType = nullToBlank(expense.getImageType()).toLowerCase(Locale.ROOT);
        String fileName = nullToBlank(expense.getFileName()).toLowerCase(Locale.ROOT);
        return contentType.equals("image/jpeg")
                || contentType.equals("image/jpg")
                || contentType.equals("image/png")
                || fileName.endsWith(".jpg")
                || fileName.endsWith(".jpeg")
                || fileName.endsWith(".png");
    }

    private boolean isPdfSlip(Expense expense) {
        String contentType = nullToBlank(expense.getImageType()).toLowerCase(Locale.ROOT);
        String fileName = nullToBlank(expense.getFileName()).toLowerCase(Locale.ROOT);
        return contentType.equals("application/pdf") || fileName.endsWith(".pdf");
    }

    private String buildSlipFileName(Expense expense) {
        String originalName = nullToBlank(expense.getFileName());
        String extension = extensionFromName(originalName);
        if (extension.isBlank()) {
            extension = extensionFromContentType(expense.getImageType());
        }
        return "expense-" + expense.getId() + "-transaction-slip" + extension;
    }

    private String extensionFromName(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "";
        }
        String extension = fileName.substring(dotIndex).toLowerCase(Locale.ROOT);
        return extension.replaceAll("[^a-z0-9.]", "");
    }

    private String extensionFromContentType(String contentType) {
        String value = nullToBlank(contentType).toLowerCase(Locale.ROOT);
        return switch (value) {
            case "image/jpeg", "image/jpg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            default -> ".bin";
        };
    }

    private String safeDate(LocalDate date) {
        return date == null ? "" : date.format(DATE_FORMAT);
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }

    private String blankAsDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("\\s+", " ").trim();
    }

    private String safePdfText(String text) {
        String normalized = normalize(text);
        byte[] bytes = normalized.getBytes(StandardCharsets.ISO_8859_1);
        return new String(bytes, StandardCharsets.ISO_8859_1);
    }

    private String toSafeFileName(String title) {
        return normalize(title).replaceAll("[^a-zA-Z0-9-_]", "-").replaceAll("-+", "-");
    }

    private class ReportPage {
        private static final float BOTTOM_MARGIN = 54;

        private final PDDocument document;
        private final float margin = 42;
        private PDPage page;
        private PDPageContentStream content;
        private float pageWidth;
        private float y;
        private boolean justStarted;

        private ReportPage(PDDocument document) throws IOException {
            this.document = document;
            newPage();
            justStarted = false;
        }

        private void newPage() throws IOException {
            if (content != null) {
                content.close();
            }
            page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            pageWidth = page.getMediaBox().getWidth();
            y = page.getMediaBox().getHeight() - 50;
            justStarted = true;
        }

        private boolean ensureSpace(float requiredHeight) throws IOException {
            if (y - requiredHeight < BOTTOM_MARGIN) {
                newPage();
                return true;
            }
            return false;
        }

        private void drawText(String text, float x, float y, int fontSize, PDType1Font font, Color color) throws IOException {
            ExpenseReportService.this.drawText(content, text, x, y, fontSize, font, color);
        }

        private void drawCenteredText(String text, float y, int fontSize, PDType1Font font, Color color) throws IOException {
            float x = (pageWidth - textWidth(text, font, fontSize)) / 2;
            drawText(text, x, y, fontSize, font, color);
        }

        private void drawLine(float startX, float startY, float endX, float endY, Color color, float width) throws IOException {
            content.setStrokingColor(color);
            content.setLineWidth(width);
            content.moveTo(startX, startY);
            content.lineTo(endX, endY);
            content.stroke();
        }

        private void drawFilledRect(float x, float y, float width, float height, Color color) throws IOException {
            content.setNonStrokingColor(color);
            content.addRect(x, y, width, height);
            content.fill();
        }

        private void drawStrokedRect(float x, float y, float width, float height, Color color, float lineWidth) throws IOException {
            content.setStrokingColor(color);
            content.setLineWidth(lineWidth);
            content.addRect(x, y, width, height);
            content.stroke();
        }

        private void close() throws IOException {
            if (content != null) {
                content.close();
                content = null;
            }
        }
    }
}
