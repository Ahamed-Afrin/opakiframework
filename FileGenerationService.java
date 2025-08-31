package com.App.service;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextBox;
import org.apache.poi.xslf.usermodel.XSLFTextParagraph;
import org.apache.poi.xslf.usermodel.XSLFTextRun;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class FileGenerationService {

    public String generateTranslatedFile(String originalFileName, String translatedText, String fileType) throws Exception {
        String outputDir = "uploads/output/";
        Path outputPath = Paths.get(outputDir);

        if (!Files.exists(outputPath)) {
            Files.createDirectories(outputPath);
        }

        String outputFileName = "translated_" + originalFileName;
        Path outputFilePath = outputPath.resolve(outputFileName);

        switch (fileType.toLowerCase()) {
            case "docx":
                generateDocxFromContent(outputFilePath.toFile(), translatedText);
                break;
            case "xlsx":
                generateXlsxFromContent(outputFilePath.toFile(), translatedText);
                break;
            case "pptx":
                generatePptxFromContent(outputFilePath.toFile(), translatedText);
                break;
            case "txt":
                generateTxt(outputFilePath.toFile(), translatedText);
                break;
            case "md":
                generateMarkdown(outputFilePath.toFile(), translatedText);
                break;
            case "html":
            case "htm":
                generateHtmlFromContent(outputFilePath.toFile(), translatedText, originalFileName);
                break;
            case "rtf":
                generateRtfFromContent(outputFilePath.toFile(), translatedText);
                break;
            default:
                generateTxt(outputFilePath.toFile(), translatedText);
                break;
        }

        return outputFilePath.toString();
    }

    private void generateDocxFromContent(File outputFile, String translatedText) throws Exception {
        try (XWPFDocument document = new XWPFDocument()) {

            // Check if input is HTML content
            if (isHtmlContent(translatedText)) {
                generateDocxFromHtml(document, translatedText);
            } else {
                generateDocxFromPlainText(document, translatedText);
            }

            try (FileOutputStream out = new FileOutputStream(outputFile)) {
                document.write(out);
            }
        }
    }

    private void generateDocxFromHtml(XWPFDocument document, String htmlContent) throws Exception {
        Document doc = Jsoup.parse(htmlContent);
        Elements paragraphs = doc.select("p");

        if (paragraphs.isEmpty()) {
            // Fallback to body content
            String bodyText = doc.body().text();
            if (!bodyText.trim().isEmpty()) {
                XWPFParagraph para = document.createParagraph();
                para.createRun().setText(bodyText);
            }
            return;
        }

        for (Element p : paragraphs) {
            XWPFParagraph paragraph = document.createParagraph();

            // Set paragraph alignment
            String textAlign = p.attr("style");
            if (textAlign.contains("text-align: center")) {
                paragraph.setAlignment(org.apache.poi.xwpf.usermodel.ParagraphAlignment.CENTER);
            } else if (textAlign.contains("text-align: right")) {
                paragraph.setAlignment(org.apache.poi.xwpf.usermodel.ParagraphAlignment.RIGHT);
            } else if (textAlign.contains("text-align: justify")) {
                paragraph.setAlignment(org.apache.poi.xwpf.usermodel.ParagraphAlignment.BOTH);
            }

            // Process spans with formatting
            Elements spans = p.select("span");
            if (spans.isEmpty()) {
                // No formatting, just add plain text
                String text = p.text();
                if (!text.trim().isEmpty()) {
                    paragraph.createRun().setText(text);
                }
            } else {
                // Process formatted spans
                processSpansForDocx(paragraph, p);
            }

            // Add empty paragraph for spacing
            if (p.text().trim().isEmpty()) {
                paragraph.createRun().addBreak();
            }
        }
    }

    private void processSpansForDocx(XWPFParagraph paragraph, Element parentElement) {
        Elements spans = parentElement.select("span");
        String parentText = parentElement.ownText(); // Text not in spans

        // Add text before spans
        if (!parentText.trim().isEmpty()) {
            paragraph.createRun().setText(parentText);
        }

        for (Element span : spans) {
            XWPFRun run = paragraph.createRun();
            run.setText(span.text());

            String style = span.attr("style");

            // Apply formatting based on style attribute
            if (style.contains("font-weight: bold")) {
                run.setBold(true);
            }
            if (style.contains("font-style: italic")) {
                run.setItalic(true);
            }
            if (style.contains("text-decoration: underline")) {
                run.setUnderline(org.apache.poi.xwpf.usermodel.UnderlinePatterns.SINGLE);
            }

            // Extract and apply color
            Pattern colorPattern = Pattern.compile("color:\\s*#([0-9a-fA-F]{6})");
            Matcher colorMatcher = colorPattern.matcher(style);
            if (colorMatcher.find()) {
                String colorHex = colorMatcher.group(1);
                run.setColor(colorHex);
            }

            // Extract and apply font size
            Pattern sizePattern = Pattern.compile("font-size:\\s*(\\d+)pt");
            Matcher sizeMatcher = sizePattern.matcher(style);
            if (sizeMatcher.find()) {
                int fontSize = Integer.parseInt(sizeMatcher.group(1));
                run.setFontSize(fontSize);
            }

            // Extract and apply font family
            Pattern familyPattern = Pattern.compile("font-family:\\s*([^;]+)");
            Matcher familyMatcher = familyPattern.matcher(style);
            if (familyMatcher.find()) {
                String fontFamily = familyMatcher.group(1).trim();
                run.setFontFamily(fontFamily);
            }
        }
    }

    private void generateDocxFromPlainText(XWPFDocument document, String plainText) {
        String[] paragraphs = plainText.split("\n");
        for (String paragraphText : paragraphs) {
            XWPFParagraph paragraph = document.createParagraph();
            if (!paragraphText.trim().isEmpty()) {
                paragraph.createRun().setText(paragraphText.trim());
            } else {
                paragraph.createRun().addBreak();
            }
        }
    }

    private void generateXlsxFromContent(File outputFile, String translatedText) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Translated Content");

            if (isHtmlContent(translatedText)) {
                generateXlsxFromHtml(workbook, sheet, translatedText);
            } else {
                generateXlsxFromPlainText(workbook, sheet, translatedText);
            }

            // Auto-size columns
            for (int i = 0; i < 10; i++) {
                try {
                    sheet.autoSizeColumn(i);
                } catch (Exception e) {
                    break;
                }
            }

            try (FileOutputStream out = new FileOutputStream(outputFile)) {
                workbook.write(out);
            }
        }
    }

    private void generateXlsxFromHtml(XSSFWorkbook workbook, XSSFSheet sheet, String htmlContent) {
        Document doc = Jsoup.parse(htmlContent);

        // Check for table content
        Elements tables = doc.select("table");
        if (!tables.isEmpty()) {
            generateXlsxFromHtmlTable(workbook, sheet, tables.first());
        } else {
            // Convert paragraphs to rows
            Elements paragraphs = doc.select("p");
            int rowNum = 0;

            for (Element p : paragraphs) {
                String text = p.text().trim();
                if (!text.isEmpty()) {
                    XSSFRow row = sheet.createRow(rowNum++);
                    XSSFCell cell = row.createCell(0);
                    cell.setCellValue(text);

                    // Apply basic formatting
                    applyExcelFormatting(workbook, cell, p);
                }
            }
        }
    }

    private void generateXlsxFromHtmlTable(XSSFWorkbook workbook, XSSFSheet sheet, Element table) {
        Elements rows = table.select("tr");
        int rowIndex = 0;

        for (Element row : rows) {
            XSSFRow excelRow = sheet.createRow(rowIndex++);
            Elements cells = row.select("td, th");
            int cellIndex = 0;

            for (Element cell : cells) {
                XSSFCell excelCell = excelRow.createCell(cellIndex++);
                excelCell.setCellValue(cell.text());

                // Apply formatting for header cells
                if (cell.tagName().equals("th")) {
                    XSSFCellStyle headerStyle = workbook.createCellStyle();
                    XSSFFont headerFont = workbook.createFont();
                    headerFont.setBold(true);
                    headerStyle.setFont(headerFont);
                    excelCell.setCellStyle(headerStyle);
                }
            }
        }
    }

    private void applyExcelFormatting(XSSFWorkbook workbook, XSSFCell cell, Element element) {
        Elements spans = element.select("span[style]");
        if (!spans.isEmpty()) {
            Element span = spans.first();
            String style = span.attr("style");

            XSSFCellStyle cellStyle = workbook.createCellStyle();
            XSSFFont font = workbook.createFont();
            boolean hasFormatting = false;

            if (style.contains("font-weight: bold")) {
                font.setBold(true);
                hasFormatting = true;
            }
            if (style.contains("font-style: italic")) {
                font.setItalic(true);
                hasFormatting = true;
            }

            if (hasFormatting) {
                cellStyle.setFont(font);
                cell.setCellStyle(cellStyle);
            }
        }
    }

    private void generateXlsxFromPlainText(XSSFWorkbook workbook, XSSFSheet sheet, String plainText) {
        String[] lines = plainText.split("\n");
        int rowNum = 0;

        for (String line : lines) {
            if (!line.trim().isEmpty()) {
                XSSFRow row = sheet.createRow(rowNum++);

                if (line.contains("\t")) {
                    String[] cells = line.split("\t");
                    for (int i = 0; i < cells.length; i++) {
                        XSSFCell cell = row.createCell(i);
                        cell.setCellValue(cells[i].trim());
                    }
                } else {
                    XSSFCell cell = row.createCell(0);
                    cell.setCellValue(line.trim());
                }
            }
        }
    }

    private void generatePptxFromContent(File outputFile, String translatedText) throws Exception {
        try (XMLSlideShow ppt = new XMLSlideShow()) {

            if (isHtmlContent(translatedText)) {
                generatePptxFromHtml(ppt, translatedText);
            } else {
                generatePptxFromPlainText(ppt, translatedText);
            }

            if (ppt.getSlides().isEmpty()) {
                // Create at least one slide
                XSLFSlide slide = ppt.createSlide();
                XSLFTextBox textBox = slide.createTextBox();
                textBox.setAnchor(new java.awt.Rectangle(50, 50, 600, 400));
                textBox.setText(translatedText);
            }

            try (FileOutputStream out = new FileOutputStream(outputFile)) {
                ppt.write(out);
            }
        }
    }

    private void generatePptxFromHtml(XMLSlideShow ppt, String htmlContent) {
        Document doc = Jsoup.parse(htmlContent);
        Elements slides = doc.select("div.slide");

        if (slides.isEmpty()) {
            // No slide divs found, create slides from paragraphs
            Elements paragraphs = doc.select("p");
            createSlidesFromParagraphs(ppt, paragraphs);
        } else {
            // Process slide divs
            for (Element slideDiv : slides) {
                XSLFSlide slide = ppt.createSlide();
                XSLFTextBox textBox = slide.createTextBox();
                textBox.setAnchor(new java.awt.Rectangle(50, 50, 600, 400));

                Elements slideParagraphs = slideDiv.select("p");
                StringBuilder slideContent = new StringBuilder();

                for (Element p : slideParagraphs) {
                    String text = p.text();
                    if (!text.trim().isEmpty()) {
                        slideContent.append(text).append("\n");
                    }
                }

                if (slideContent.length() > 0) {
                    textBox.setText(slideContent.toString().trim());
                }
            }
        }
    }

    private void createSlidesFromParagraphs(XMLSlideShow ppt, Elements paragraphs) {
        StringBuilder currentSlideContent = new StringBuilder();
        int maxWordsPerSlide = 50; // Approximate limit
        int currentWordCount = 0;

        for (Element p : paragraphs) {
            String text = p.text();
            if (text.trim().isEmpty()) continue;

            String[] words = text.split("\\s+");

            if (currentWordCount + words.length > maxWordsPerSlide && currentSlideContent.length() > 0) {
                // Create new slide
                createSlideWithContent(ppt, currentSlideContent.toString());
                currentSlideContent = new StringBuilder();
                currentWordCount = 0;
            }

            currentSlideContent.append(text).append("\n");
            currentWordCount += words.length;
        }

        // Create final slide if there's remaining content
        if (currentSlideContent.length() > 0) {
            createSlideWithContent(ppt, currentSlideContent.toString());
        }
    }

    private void createSlideWithContent(XMLSlideShow ppt, String content) {
        XSLFSlide slide = ppt.createSlide();
        XSLFTextBox textBox = slide.createTextBox();
        textBox.setAnchor(new java.awt.Rectangle(50, 50, 600, 400));
        textBox.setText(content.trim());
    }

    private void generatePptxFromPlainText(XMLSlideShow ppt, String plainText) {
        String[] slides = plainText.split("(?i)slide\\s*\\d+|new\\s*slide|---");

        if (slides.length <= 1) {
            slides = plainText.split("\n\n");
        }

        for (String slideContent : slides) {
            if (!slideContent.trim().isEmpty()) {
                XSLFSlide slide = ppt.createSlide();
                XSLFTextBox textBox = slide.createTextBox();
                textBox.setAnchor(new java.awt.Rectangle(50, 50, 600, 400));
                textBox.setText(slideContent.trim());
            }
        }
    }

    private void generateTxt(File outputFile, String translatedText) throws Exception {
        try (PrintWriter writer = new PrintWriter(outputFile, "UTF-8")) {
            if (isHtmlContent(translatedText)) {
                // Convert HTML to plain text
                Document doc = Jsoup.parse(translatedText);
                writer.print(doc.text());
            } else {
                writer.print(translatedText);
            }
        }
    }

    private void generateMarkdown(File outputFile, String translatedText) throws Exception {
        try (PrintWriter writer = new PrintWriter(outputFile, "UTF-8")) {
            if (isHtmlContent(translatedText)) {
                // Convert HTML to Markdown-friendly format
                String markdownContent = convertHtmlToMarkdown(translatedText);
                writer.print(markdownContent);
            } else {
                writer.print(translatedText);
            }
        }
    }

    private String convertHtmlToMarkdown(String htmlContent) {
        Document doc = Jsoup.parse(htmlContent);
        StringBuilder markdown = new StringBuilder();

        Elements paragraphs = doc.select("p");
        for (Element p : paragraphs) {
            // Check for formatting within paragraph
            Elements spans = p.select("span");
            if (spans.isEmpty()) {
                markdown.append(p.text()).append("\n\n");
            } else {
                // Process formatted text
                String paragraphText = p.html();
                paragraphText = paragraphText.replaceAll("<span[^>]*font-weight:\\s*bold[^>]*>([^<]*)</span>", "**$1**");
                paragraphText = paragraphText.replaceAll("<span[^>]*font-style:\\s*italic[^>]*>([^<]*)</span>", "*$1*");
                paragraphText = paragraphText.replaceAll("<span[^>]*>([^<]*)</span>", "$1");
                paragraphText = paragraphText.replaceAll("<[^>]+>", "");
                markdown.append(paragraphText).append("\n\n");
            }
        }

        // Process headers if any
        Elements headers = doc.select("h1, h2, h3, h4, h5, h6");
        for (Element header : headers) {
            String headerLevel = "#".repeat(Integer.parseInt(header.tagName().substring(1)));
            markdown.append(headerLevel).append(" ").append(header.text()).append("\n\n");
        }

        return markdown.toString().trim();
    }

    private void generateHtmlFromContent(File outputFile, String translatedText, String originalFileName) throws Exception {
        try (PrintWriter writer = new PrintWriter(outputFile, "UTF-8")) {
            if (isHtmlContent(translatedText)) {
                // Input is already HTML, enhance it
                enhanceHtmlContent(writer, translatedText, originalFileName);
            } else {
                // Convert plain text to HTML
                generateHtmlFromPlainText(writer, translatedText, originalFileName);
            }
        }
    }

    private void enhanceHtmlContent(PrintWriter writer, String htmlContent, String originalFileName) {
        Document doc = Jsoup.parse(htmlContent);

        // Ensure proper HTML structure
        if (doc.head().select("title").isEmpty()) {
            doc.head().appendElement("title").text("Translated - " + originalFileName);
        }

        // Add CSS for better styling
        Element style = doc.head().appendElement("style");
        style.text("body { font-family: Arial, sans-serif; margin: 40px; line-height: 1.6; max-width: 800px; margin: 40px auto; }");

        writer.println(doc.html());
    }

    private void generateHtmlFromPlainText(PrintWriter writer, String plainText, String originalFileName) {
        writer.println("<!DOCTYPE html>");
        writer.println("<html>");
        writer.println("<head>");
        writer.println("    <meta charset=\"UTF-8\">");
        writer.println("    <title>Translated - " + originalFileName + "</title>");
        writer.println("    <style>");
        writer.println("        body { font-family: Arial, sans-serif; margin: 40px; line-height: 1.6; }");
        writer.println("        .content { max-width: 800px; margin: 0 auto; }");
        writer.println("    </style>");
        writer.println("</head>");
        writer.println("<body>");
        writer.println("    <div class=\"content\">");

        String[] paragraphs = plainText.split("\n");
        for (String paragraph : paragraphs) {
            if (!paragraph.trim().isEmpty()) {
                writer.println("        <p>" + escapeHtml(paragraph.trim()) + "</p>");
            } else {
                writer.println("        <br>");
            }
        }

        writer.println("    </div>");
        writer.println("</body>");
        writer.println("</html>");
    }

    private void generateRtfFromContent(File outputFile, String translatedText) throws Exception {
        try (PrintWriter writer = new PrintWriter(outputFile, "UTF-8")) {
            writer.println("{\\rtf1\\ansi\\deff0 {\\fonttbl {\\f0 Times New Roman;}}");
            writer.println("\\f0\\fs24");

            if (isHtmlContent(translatedText)) {
                // Convert HTML to RTF
                Document doc = Jsoup.parse(translatedText);
                String plainText = doc.text();
                String rtfText = plainText.replace("\n", "\\par ");
                writer.println(rtfText);
            } else {
                String rtfText = translatedText.replace("\n", "\\par ");
                writer.println(rtfText);
            }

            writer.println("}");
        }
    }

    // Helper methods
    private boolean isHtmlContent(String content) {
        return content != null && (content.contains("<html>") || content.contains("<p>") || content.contains("</p>"));
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    // Method to handle different content types for translation preservation
    public String processTranslatedContent(String originalContent, String translatedContent) {
        if (isHtmlContent(originalContent)) {
            return mergeTranslationWithFormatting(originalContent, translatedContent);
        }
        return translatedContent;
    }

    private String mergeTranslationWithFormatting(String originalHtml, String translatedText) {
        try {
            Document originalDoc = Jsoup.parse(originalHtml);
            Elements originalParagraphs = originalDoc.select("p");

            // Split translated text into paragraphs
            String[] translatedParagraphs = translatedText.split("\n\n");

            // Match translated paragraphs with original formatting
            for (int i = 0; i < Math.min(originalParagraphs.size(), translatedParagraphs.length); i++) {
                Element originalP = originalParagraphs.get(i);
                String translatedP = translatedParagraphs[i].trim();

                // Preserve the structure but replace text content
                Elements spans = originalP.select("span");
                if (spans.isEmpty()) {
                    originalP.text(translatedP);
                } else {
                    // For complex formatting, replace the whole paragraph text
                    // This is a simplified approach - more sophisticated merging could be implemented
                    originalP.text(translatedP);
                }
            }

            return originalDoc.html();
        } catch (Exception e) {
            // Fallback to plain translated text if formatting merge fails
            return translatedText;
        }
    }
}