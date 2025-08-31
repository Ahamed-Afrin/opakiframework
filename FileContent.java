package com.App.model;

import java.util.List;

public class FileContent {
    private String fileName;
    private String fileType;
    private List<String> textSegments;
    private String fullText;
    private List<FormattedElement> formattedElements; // NEW: Formatting information

    // Constructors
    public FileContent() {}

    public FileContent(String fileName, String fileType, List<String> textSegments, String fullText) {
        this.fileName = fileName;
        this.fileType = fileType;
        this.textSegments = textSegments;
        this.fullText = fullText;
    }

    public FileContent(String fileName, String fileType, List<String> textSegments,
                       String fullText, List<FormattedElement> formattedElements) {
        this.fileName = fileName;
        this.fileType = fileType;
        this.textSegments = textSegments;
        this.fullText = fullText;
        this.formattedElements = formattedElements;
    }

    // Getters and Setters
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }

    public List<String> getTextSegments() { return textSegments; }
    public void setTextSegments(List<String> textSegments) { this.textSegments = textSegments; }

    public String getFullText() { return fullText; }
    public void setFullText(String fullText) { this.fullText = fullText; }

    public List<FormattedElement> getFormattedElements() { return formattedElements; }
    public void setFormattedElements(List<FormattedElement> formattedElements) {
        this.formattedElements = formattedElements;
    }

    @Override
    public String toString() {
        return "FileContent{" +
                "fileName='" + fileName + '\'' +
                ", fileType='" + fileType + '\'' +
                ", textSegments=" + textSegments +
                ", fullText='" + fullText + '\'' +
                ", formattedElements=" + formattedElements +
                '}';
    }
}