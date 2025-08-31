package com.App.service;

import com.App.model.FileContent;
import com.App.util.OkapiUtil;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextShape;
import org.apache.poi.xslf.usermodel.XSLFShape;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

@Service
public class FileParsingService {

    @Autowired
    private OkapiUtil okapiUtil;

    public FileContent parseFile(MultipartFile file) throws Exception {
        String uploadDir = "uploads/";
        Path uploadPath = Paths.get(uploadDir);

        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid file name");
        }

        Path filePath = uploadPath.resolve(fileName);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        String fileExtension = getFileExtension(fileName);
        List<String> textSegments = new ArrayList<>();
        String fullText = "";

        try {
            // First try with enhanced OkapiUtil
            if (okapiUtil.isFileTypeSupported(fileExtension)) {
                fullText = okapiUtil.extractText(filePath.toFile(), fileExtension);
                textSegments = okapiUtil.extractTextSegments(filePath.toFile(), fileExtension);
            } else {
                // Fallback to manual parsing for unsupported formats
                fullText = parseFileManually(filePath.toFile(), fileExtension);
                textSegments = splitIntoSegments(fullText);
            }
        } catch (Exception e) {
            System.out.println("Enhanced extraction failed, falling back to manual parsing: " + e.getMessage());
            fullText = parseFileManually(filePath.toFile(), fileExtension);
            textSegments = splitIntoSegments(fullText);
        } finally {
            // Clean up uploaded file
            Files.deleteIfExists(filePath);
        }

        return new FileContent(fileName, fileExtension, textSegments, fullText);
    }

    private String parseFileManually(File file, String fileExtension) throws Exception {
        switch (fileExtension.toLowerCase()) {
            case "docx":
                return parseDocxPlain(file);
            case "pptx":
                return parsePptxPlain(file);
            case "xlsx":
                return parseXlsxPlain(file);
            case "txt":
                return parseTxt(file);
            case "md":
                return parseMarkdown(file);
            case "html":
            case "htm":
                return parseHtml(file);
            case "rtf":
                return parseRtf(file);
            case "pdf":
                return parsePdf(file);
            default:
                throw new UnsupportedOperationException("Unsupported file type: " + fileExtension);
        }
    }

    private String parseDocxPlain(File file) throws Exception {
        try (XWPFDocument document = new XWPFDocument(new FileInputStream(file))) {
            StringBuilder text = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String paragraphText = paragraph.getText();
                if (paragraphText != null && !paragraphText.trim().isEmpty()) {
                    text.append(paragraphText.trim()).append("\n");
                }
            }
            return text.toString().trim();
        }
    }

    private String parsePptxPlain(File file) throws Exception {
        try (XMLSlideShow ppt = new XMLSlideShow(new FileInputStream(file))) {
            StringBuilder text = new StringBuilder();
            int slideNumber = 1;

            for (XSLFSlide slide : ppt.getSlides()) {
                text.append("Slide ").append(slideNumber++).append(":\n");

                // Get all placeholders first
                List<XSLFTextShape> placeholders = List.of(slide.getPlaceholders());

                for (XSLFTextShape shape : placeholders) {
                    String shapeText = shape.getText();
                    if (shapeText != null && !shapeText.trim().isEmpty()) {
                        text.append(shapeText.trim()).append("\n");
                    }
                }

                // Process other shapes that aren't placeholders
                for (XSLFShape shape : slide.getShapes()) {
                    if (!placeholders.contains(shape) && shape instanceof XSLFTextShape) {
                        XSLFTextShape textShape = (XSLFTextShape) shape;
                        String shapeText = textShape.getText();
                        if (shapeText != null && !shapeText.trim().isEmpty()) {
                            text.append(shapeText.trim()).append("\n");
                        }
                    }
                }

                text.append("\n");
            }
            return text.toString().trim();
        }
    }

    private String parseXlsxPlain(File file) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(new FileInputStream(file))) {
            StringBuilder text = new StringBuilder();

            for (int sheetIndex = 0; sheetIndex < workbook.getNumberOfSheets(); sheetIndex++) {
                XSSFSheet sheet = workbook.getSheetAt(sheetIndex);

                if (workbook.getNumberOfSheets() > 1) {
                    text.append("Sheet: ").append(sheet.getSheetName()).append("\n");
                }

                for (int rowIndex = 0; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                    XSSFRow row = sheet.getRow(rowIndex);
                    if (row == null) continue;

                    StringBuilder rowText = new StringBuilder();
                    for (int cellIndex = 0; cellIndex < row.getLastCellNum(); cellIndex++) {
                        XSSFCell cell = row.getCell(cellIndex);
                        if (cell != null) {
                            String cellText = cell.toString();
                            if (!cellText.trim().isEmpty()) {
                                if (rowText.length() > 0) {
                                    rowText.append("\t");
                                }
                                rowText.append(cellText.trim());
                            }
                        }
                    }

                    if (rowText.length() > 0) {
                        text.append(rowText).append("\n");
                    }
                }

                if (workbook.getNumberOfSheets() > 1) {
                    text.append("\n");
                }
            }
            return text.toString().trim();
        }
    }

    private String parseTxt(File file) throws Exception {
        return new String(Files.readAllBytes(file.toPath()), "UTF-8").trim();
    }

    private String parseMarkdown(File file) throws Exception {
        return new String(Files.readAllBytes(file.toPath()), "UTF-8").trim();
    }

    private String parseHtml(File file) throws Exception {
        String content = new String(Files.readAllBytes(file.toPath()), "UTF-8");

        // Basic HTML tag removal for plain text extraction
        return content.replaceAll("<[^>]+>", " ")
                .replaceAll("&nbsp;", " ")
                .replaceAll("&amp;", "&")
                .replaceAll("&lt;", "<")
                .replaceAll("&gt;", ">")
                .replaceAll("&quot;", "\"")
                .replaceAll("&#39;", "'")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String parseRtf(File file) throws Exception {
        String content = new String(Files.readAllBytes(file.toPath()), "UTF-8");

        // Basic RTF control word removal
        return content.replaceAll("\\\\[a-z]+\\d*\\s?", "")
                .replaceAll("\\{|\\}", "")
                .replaceAll("\\\\['`^~\"].", "")
                .replaceAll("\\\\.", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String parsePdf(File file) throws Exception {
        try (PDDocument document = PDDocument.load(file)) {
            if (document.isEncrypted()) {
                throw new Exception("PDF is encrypted and cannot be processed");
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document).trim();
        }
    }

    private List<String> splitIntoSegments(String text) {
        List<String> segments = new ArrayList<>();

        if (text == null || text.trim().isEmpty()) {
            return segments;
        }

        // For HTML content, preserve HTML segments
        if (text.contains("<p>") || text.contains("<html>")) {
            return splitHtmlSegments(text);
        }

        // For plain text, split by paragraphs and sentences
        String[] paragraphs = text.split("\\n\\s*\\n");

        for (String paragraph : paragraphs) {
            if (paragraph.trim().isEmpty()) continue;

            // If paragraph is long, split into sentences
            if (paragraph.length() > 300) {
                String[] sentences = paragraph.split("(?<=[.!?])\\s+");
                for (String sentence : sentences) {
                    if (sentence.trim().length() > 0) {
                        segments.add(sentence.trim());
                    }
                }
            } else {
                segments.add(paragraph.trim());
            }
        }

        return segments;
    }

    private List<String> splitHtmlSegments(String htmlText) {
        List<String> segments = new ArrayList<>();

        // Split by paragraph tags while preserving the HTML structure
        String[] parts = htmlText.split("(?=<p[^>]*>)");

        for (String part : parts) {
            if (part.trim().isEmpty()) continue;

            // Extract content between <p> and </p> tags
            if (part.contains("<p") && part.contains("</p>")) {
                int start = part.indexOf(">") + 1;
                int end = part.indexOf("</p>");
                if (start > 0 && end > start) {
                    String content = part.substring(0, end + 4); // Include </p>
                    if (!content.trim().isEmpty() && !content.trim().equals("<p></p>")) {
                        segments.add(content.trim());
                    }
                }
            } else if (part.trim().startsWith("<")) {
                // Handle other HTML elements
                segments.add(part.trim());
            }
        }

        return segments;
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }

    public OkapiUtil.FileMetadata getFileMetadata(File file, String fileType) throws Exception {
        return okapiUtil.getFileMetadata(file, fileType);
    }

    // Helper method to validate file types
    public boolean isFileTypeSupported(String fileExtension) {
        return fileExtension != null && (
                fileExtension.equals("txt") ||
                        fileExtension.equals("docx") ||
                        fileExtension.equals("xlsx") ||
                        fileExtension.equals("pptx") ||
                        fileExtension.equals("html") ||
                        fileExtension.equals("htm") ||
                        fileExtension.equals("md") ||
                        fileExtension.equals("rtf") ||
                        fileExtension.equals("pdf")
        );
    }
}