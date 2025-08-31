package com.App.controller;

import com.App.model.FileContent;
import com.App.model.TranslationRequest;
import com.App.service.FileGenerationService;
import com.App.service.FileParsingService;
import com.App.service.TranslationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Controller
public class FileTranslationController {

    @Autowired
    private FileParsingService fileParsingService;

    @Autowired
    private TranslationService translationService;

    @Autowired
    private FileGenerationService fileGenerationService;

    @Autowired
    private ObjectMapper objectMapper;

    // Enhanced cache to store complete file information
    private Map<String, FileContent> fileContentCache = new ConcurrentHashMap<>();
    private Map<String, String> fileInfoCache = new ConcurrentHashMap<>();

    // Add these missing methods to the controller
    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }

    private boolean isFileTypeSupported(String fileExtension) {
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

    private String getContentType(String fileName) {
        String extension = getFileExtension(fileName).toLowerCase();
        switch (extension) {
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xlsx":
                return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "pptx":
                return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "pdf":
                return "application/pdf";
            case "txt":
                return "text/plain";
            case "html":
            case "htm":
                return "text/html";
            case "md":
                return "text/markdown";
            case "rtf":
                return "application/rtf";
            default:
                return "application/octet-stream";
        }
    }

    @GetMapping("/")
    public ResponseEntity<Resource> index() {
        try {
            Resource resource = new ClassPathResource("templates/index.html");
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_HTML)
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/api/upload")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (file.isEmpty()) {
                response.put("success", false);
                response.put("error", "No file selected");
                return ResponseEntity.badRequest().body(response);
            }
            if (file.getSize() > 50 * 1024 * 1024) {
                response.put("success", false);
                response.put("error", "File size exceeds 50MB limit");
                return ResponseEntity.badRequest().body(response);
            }

            String fileName = file.getOriginalFilename();
            if (fileName == null || fileName.trim().isEmpty()) {
                response.put("success", false);
                response.put("error", "Invalid file name");
                return ResponseEntity.badRequest().body(response);
            }

            String fileExtension = getFileExtension(fileName);
            if (!isFileTypeSupported(fileExtension)) {
                response.put("success", false);
                response.put("error", "Unsupported file type: " + fileExtension);
                return ResponseEntity.badRequest().body(response);
            }

            // Enhanced file parsing with formatting support
            FileContent fileContent = fileParsingService.parseFile(file);

            if (fileContent.getFullText() == null || fileContent.getFullText().trim().isEmpty()) {
                response.put("success", false);
                response.put("error", "No text content found in the file");
                return ResponseEntity.badRequest().body(response);
            }

            // Store complete file content with formatting information
            String fileId = System.currentTimeMillis() + "_" + fileName.hashCode();
            fileContentCache.put(fileId, fileContent);
            fileInfoCache.put(fileId, fileName);

            response.put("success", true);
            response.put("fileContent", fileContent);
            response.put("fileId", fileId);

            Map<String, Object> fileInfo = new HashMap<>();
            fileInfo.put("originalName", fileName);
            fileInfo.put("fileType", fileExtension);
            fileInfo.put("fileSize", file.getSize());
            fileInfo.put("textLength", fileContent.getFullText().length());
            fileInfo.put("segmentCount", fileContent.getTextSegments().size());
            response.put("fileInfo", fileInfo);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("error", "Error processing file: " + e.getMessage());
            return ResponseEntity.badRequest()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(response);
        }
    }

    @PostMapping("/api/translate")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> translateAndGenerate(@RequestBody TranslationRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (request.getTranslatedText() == null || request.getTranslatedText().trim().isEmpty()) {
                response.put("success", false);
                response.put("error", "Translation text cannot be empty");
                return ResponseEntity.badRequest().body(response);
            }

            // Get original filename and file content from cache
            String originalFileName = request.getOriginalFileName();
            FileContent originalFileContent = null;

            if (originalFileName == null || originalFileName.trim().isEmpty()) {
                String fileId = request.getFileId();
                if (fileId != null && fileInfoCache.containsKey(fileId)) {
                    originalFileName = fileInfoCache.get(fileId);
                    originalFileContent = fileContentCache.get(fileId);
                } else {
                    response.put("success", false);
                    response.put("error", "Original filename is required");
                    return ResponseEntity.badRequest().body(response);
                }
            }

            // Process translation
            String processedTranslation = translationService.processTranslation(
                    "",
                    request.getTranslatedText()
            );

            if (!translationService.validateTranslation("", processedTranslation)) {
                response.put("success", false);
                response.put("error", "Invalid translation provided");
                return ResponseEntity.badRequest().body(response);
            }

            // Get the original file extension to maintain format
            String fileExtension = getFileExtension(originalFileName);

            // Generate translated file
            String outputFilePath = fileGenerationService.generateTranslatedFile(
                    originalFileName,
                    processedTranslation,
                    fileExtension
            );

            File generatedFile = new File(outputFilePath);
            if (!generatedFile.exists()) {
                response.put("success", false);
                response.put("error", "Failed to create translated file");
                return ResponseEntity.badRequest().body(response);
            }

            String fileName = generatedFile.getName();
            response.put("success", true);
            response.put("message", "File generated successfully");
            response.put("downloadUrl", "/api/download/" + fileName);
            response.put("fileName", fileName);
            response.put("originalFormat", fileExtension.toUpperCase());
            response.put("originalFileName", originalFileName);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(response);

        } catch (Exception e) {
            e.printStackTrace();
            response.put("success", false);
            response.put("error", "Error generating translated file: " + e.getMessage());
            return ResponseEntity.badRequest()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(response);
        }
    }

    @GetMapping("/api/extract/{fileId}")
    public ResponseEntity<FileSystemResource> extractOriginalFile(@PathVariable String fileId) {
        try {
            String originalFileName = fileInfoCache.get(fileId);
            if (originalFileName == null) {
                return ResponseEntity.notFound().build();
            }

            if (originalFileName.contains("..") || originalFileName.contains("/") || originalFileName.contains("\\")) {
                return ResponseEntity.badRequest().build();
            }

            String uploadDir = "uploads/";
            File file = new File(uploadDir + originalFileName);

            if (!file.exists() || !file.isFile()) {
                System.out.println("Original file not found: " + file.getAbsolutePath());
                return ResponseEntity.notFound().build();
            }

            FileSystemResource resource = new FileSystemResource(file);
            String contentType = getContentType(originalFileName);

            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"extracted_" + originalFileName + "\"");
            headers.add(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");
            headers.add(HttpHeaders.PRAGMA, "no-cache");
            headers.add(HttpHeaders.EXPIRES, "0");

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentType(MediaType.parseMediaType(contentType))
                    .contentLength(file.length())
                    .body(resource);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/api/download/{fileName}")
    public ResponseEntity<FileSystemResource> downloadFile(@PathVariable String fileName) {
        try {
            if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
                return ResponseEntity.badRequest().build();
            }

            String outputDir = "uploads/output/";
            File file = new File(outputDir + fileName);

            if (!file.exists() || !file.isFile()) {
                System.out.println("File not found: " + file.getAbsolutePath());
                return ResponseEntity.notFound().build();
            }

            FileSystemResource resource = new FileSystemResource(file);
            String contentType = getContentType(fileName);

            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
            headers.add(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");
            headers.add(HttpHeaders.PRAGMA, "no-cache");
            headers.add(HttpHeaders.EXPIRES, "0");

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentType(MediaType.parseMediaType(contentType))
                    .contentLength(file.length())
                    .body(resource);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}