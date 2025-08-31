package com.App.util;

import org.apache.poi.xwpf.usermodel.*;
import org.apache.poi.xslf.usermodel.*;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

@Component
public class OkapiUtil {

    public String extractText(File file, String fileType) throws Exception {
        switch (fileType.toLowerCase()) {
            case "docx":
                return extractFormattedDocx(file);
            case "pptx":
                return extractFormattedPptx(file);
            case "xlsx":
                return extractFormattedXlsx(file);
            case "txt":
            case "md":
                return new String(Files.readAllBytes(file.toPath()));
            default:
                throw new Exception("File format " + fileType + " not supported");
        }
    }

    private String extractFormattedDocx(File file) throws Exception {
        StringBuilder htmlContent = new StringBuilder();
        htmlContent.append("<html><head><meta charset='UTF-8'></head><body>");

        try (XWPFDocument document = new XWPFDocument(new FileInputStream(file))) {
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                if (paragraph.getText().trim().isEmpty()) {
                    htmlContent.append("<p>&nbsp;</p>");
                    continue;
                }

                htmlContent.append("<p style='");

                // Add paragraph alignment - using correct enum values
                ParagraphAlignment alignment = paragraph.getAlignment();
                if (alignment != null) {
                    switch (alignment) {
                        case CENTER:
                            htmlContent.append("text-align: center; ");
                            break;
                        case RIGHT:
                            htmlContent.append("text-align: right; ");
                            break;
                        case BOTH: // This is the correct enum for justified text
                            htmlContent.append("text-align: justify; ");
                            break;
                        case LEFT:
                        default:
                            htmlContent.append("text-align: left; ");
                    }
                } else {
                    htmlContent.append("text-align: left; ");
                }

                htmlContent.append("'>");

                // Process runs (formatted text segments)
                for (XWPFRun run : paragraph.getRuns()) {
                    String text = run.getText(0);
                    if (text == null) continue;

                    StringBuilder runStyle = new StringBuilder();

                    // Font family
                    if (run.getFontFamily() != null) {
                        runStyle.append("font-family: ").append(run.getFontFamily()).append("; ");
                    }

                    // Font size
                    if (run.getFontSize() > 0) {
                        runStyle.append("font-size: ").append(run.getFontSize()).append("pt; ");
                    }

                    // Bold
                    if (run.isBold()) {
                        runStyle.append("font-weight: bold; ");
                    }

                    // Italic
                    if (run.isItalic()) {
                        runStyle.append("font-style: italic; ");
                    }

                    // Underline
                    if (run.getUnderline() != UnderlinePatterns.NONE) {
                        runStyle.append("text-decoration: underline; ");
                    }

                    // Color
                    if (run.getColor() != null && !run.getColor().equals("auto")) {
                        runStyle.append("color: #").append(run.getColor()).append("; ");
                    }

                    if (runStyle.length() > 0) {
                        htmlContent.append("<span style='").append(runStyle).append("'>");
                        htmlContent.append(escapeHtml(text));
                        htmlContent.append("</span>");
                    } else {
                        htmlContent.append(escapeHtml(text));
                    }
                }

                htmlContent.append("</p>");
            }
        }

        htmlContent.append("</body></html>");
        return htmlContent.toString();
    }

    private String extractFormattedPptx(File file) throws Exception {
        StringBuilder htmlContent = new StringBuilder();
        htmlContent.append("<html><head><meta charset='UTF-8'></head><body>");

        try (XMLSlideShow ppt = new XMLSlideShow(new FileInputStream(file))) {
            int slideNum = 1;
            for (XSLFSlide slide : ppt.getSlides()) {
                htmlContent.append("<div class='slide' style='page-break-after: always; margin-bottom: 20px;'>");
                htmlContent.append("<h2>Slide ").append(slideNum++).append("</h2>");

                for (XSLFShape shape : slide.getShapes()) {
                    if (shape instanceof XSLFTextShape) {
                        XSLFTextShape textShape = (XSLFTextShape) shape;

                        for (XSLFTextParagraph paragraph : textShape.getTextParagraphs()) {
                            htmlContent.append("<p style='");

                            // Add alignment
                            if (paragraph.getTextAlign() != null) {
                                switch (paragraph.getTextAlign()) {
                                    case CENTER:
                                        htmlContent.append("text-align: center; ");
                                        break;
                                    case RIGHT:
                                        htmlContent.append("text-align: right; ");
                                        break;
                                    case JUSTIFY: // PowerPoint has JUSTIFY alignment
                                        htmlContent.append("text-align: justify; ");
                                        break;
                                    case LEFT:
                                    default:
                                        htmlContent.append("text-align: left; ");
                                }
                            } else {
                                htmlContent.append("text-align: left; ");
                            }

                            htmlContent.append("'>");

                            for (XSLFTextRun run : paragraph.getTextRuns()) {
                                String text = run.getRawText();
                                if (text == null || text.trim().isEmpty()) continue;

                                StringBuilder runStyle = new StringBuilder();

                                // Font family
                                if (run.getFontFamily() != null) {
                                    runStyle.append("font-family: ").append(run.getFontFamily()).append("; ");
                                }

                                // Font size
                                if (run.getFontSize() != null) {
                                    runStyle.append("font-size: ").append(run.getFontSize()).append("pt; ");
                                }

                                // Bold
                                if (run.isBold()) {
                                    runStyle.append("font-weight: bold; ");
                                }

                                // Italic
                                if (run.isItalic()) {
                                    runStyle.append("font-style: italic; ");
                                }

                                // Color
                                Color color = (Color) run.getFontColor();
                                if (color != null) {
                                    runStyle.append("color: rgb(")
                                            .append(color.getRed()).append(",")
                                            .append(color.getGreen()).append(",")
                                            .append(color.getBlue()).append("); ");
                                }

                                if (runStyle.length() > 0) {
                                    htmlContent.append("<span style='").append(runStyle).append("'>");
                                    htmlContent.append(escapeHtml(text));
                                    htmlContent.append("</span>");
                                } else {
                                    htmlContent.append(escapeHtml(text));
                                }
                            }

                            htmlContent.append("</p>");
                        }
                    }
                }

                htmlContent.append("</div>");
            }
        }

        htmlContent.append("</body></html>");
        return htmlContent.toString();
    }

    private String extractFormattedXlsx(File file) throws Exception {
        StringBuilder htmlContent = new StringBuilder();
        htmlContent.append("<html><head><meta charset='UTF-8'><style>");
        htmlContent.append("table { border-collapse: collapse; width: 100%; }");
        htmlContent.append("td, th { border: 1px solid #ddd; padding: 8px; }");
        htmlContent.append("</style></head><body>");

        try (XSSFWorkbook workbook = new XSSFWorkbook(new FileInputStream(file))) {
            for (int sheetIndex = 0; sheetIndex < workbook.getNumberOfSheets(); sheetIndex++) {
                XSSFSheet sheet = workbook.getSheetAt(sheetIndex);

                if (workbook.getNumberOfSheets() > 1) {
                    htmlContent.append("<h2>Sheet: ").append(sheet.getSheetName()).append("</h2>");
                }

                htmlContent.append("<table>");

                for (int rowIndex = 0; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                    XSSFRow row = sheet.getRow(rowIndex);
                    if (row == null) continue;

                    htmlContent.append("<tr>");

                    for (int cellIndex = 0; cellIndex < row.getLastCellNum(); cellIndex++) {
                        XSSFCell cell = row.getCell(cellIndex);
                        htmlContent.append("<td");

                        if (cell != null) {
                            // Add cell styling
                            XSSFCellStyle cellStyle = cell.getCellStyle();
                            StringBuilder cellStyleStr = new StringBuilder();

                            // Font
                            XSSFFont font = cellStyle.getFont();
                            if (font.getBold()) {
                                cellStyleStr.append("font-weight: bold; ");
                            }
                            if (font.getItalic()) {
                                cellStyleStr.append("font-style: italic; ");
                            }
                            if (font.getFontName() != null) {
                                cellStyleStr.append("font-family: ").append(font.getFontName()).append("; ");
                            }

                            // Background color
                            if (cellStyle.getFillForegroundColor() != 64) { // 64 is automatic/default
                                // Add background color logic here
                            }

                            if (cellStyleStr.length() > 0) {
                                htmlContent.append(" style='").append(cellStyleStr).append("'");
                            }
                        }

                        htmlContent.append(">");

                        if (cell != null) {
                            htmlContent.append(escapeHtml(cell.toString()));
                        }

                        htmlContent.append("</td>");
                    }

                    htmlContent.append("</tr>");
                }

                htmlContent.append("</table>");
            }
        }

        htmlContent.append("</body></html>");
        return htmlContent.toString();
    }

    public List<String> extractTextSegments(File file, String fileType) throws Exception {
        String formattedContent = extractText(file, fileType);
        List<String> segments = new ArrayList<>();

        // For HTML content, extract segments by paragraphs while preserving formatting
        if (formattedContent.contains("<p")) {
            String[] paragraphs = formattedContent.split("<p[^>]*>");
            for (String paragraph : paragraphs) {
                if (paragraph.contains("</p>")) {
                    String content = paragraph.substring(0, paragraph.indexOf("</p>"));
                    if (!content.trim().isEmpty() && !content.trim().equals("&nbsp;")) {
                        segments.add("<p>" + content + "</p>");
                    }
                }
            }
        } else {
            // Fallback for plain text
            String[] lines = formattedContent.split("\\r?\\n");
            for (String line : lines) {
                if (!line.trim().isEmpty()) {
                    segments.add(line.trim());
                }
            }
        }

        return segments;
    }

    public void generateTranslatedFile(File originalFile, String translatedText,
                                       File outputFile, String fileType) throws Exception {
        switch (fileType.toLowerCase()) {
            case "txt":
            case "md":
                Files.write(outputFile.toPath(), translatedText.getBytes("UTF-8"));
                break;
            case "html":
                Files.write(outputFile.toPath(), translatedText.getBytes("UTF-8"));
                break;
            default:
                throw new Exception("File format " + fileType + " generation not implemented yet");
        }
    }

    public boolean isFileTypeSupported(String fileType) {
        return fileType != null && (
                fileType.equalsIgnoreCase("txt") ||
                        fileType.equalsIgnoreCase("md") ||
                        fileType.equalsIgnoreCase("docx") ||
                        fileType.equalsIgnoreCase("pptx") ||
                        fileType.equalsIgnoreCase("xlsx") ||
                        fileType.equalsIgnoreCase("html")
        );
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public FileMetadata getFileMetadata(File file, String fileType) throws Exception {
        FileMetadata metadata = new FileMetadata();

        try {
            String content = extractText(file, fileType);
            int totalCharacters = content.length();
            int textUnitCount = content.split("\\s+").length;

            metadata.setTextUnitCount(textUnitCount);
            metadata.setTotalCharacters(totalCharacters);
            metadata.setFileSize(file.length());
            metadata.setFileName(file.getName());

        } catch (Exception e) {
            throw new Exception("Error getting file metadata: " + e.getMessage(), e);
        }

        return metadata;
    }

    public static class FileMetadata {
        private String fileName;
        private long fileSize;
        private int textUnitCount;
        private int totalCharacters;

        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }

        public long getFileSize() { return fileSize; }
        public void setFileSize(long fileSize) { this.fileSize = fileSize; }

        public int getTextUnitCount() { return textUnitCount; }
        public void setTextUnitCount(int textUnitCount) { this.textUnitCount = textUnitCount; }

        public int getTotalCharacters() { return totalCharacters; }
        public void setTotalCharacters(int totalCharacters) { this.totalCharacters = totalCharacters; }

        @Override
        public String toString() {
            return "FileMetadata{" +
                    "fileName='" + fileName + '\'' +
                    ", fileSize=" + fileSize +
                    ", textUnitCount=" + textUnitCount +
                    ", totalCharacters=" + totalCharacters +
                    '}';
        }
    }
}