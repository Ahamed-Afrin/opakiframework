package com.App.model;

import java.util.List;

public class TranslationRequest {
    private String translatedText;
    private String originalFileName;
    private String fileId;
    private String targetLanguage;
    private List<FormattedElement> formattedElements; // NEW: Include formatting
    private Boolean preserveFormatting = true; // NEW: Option to preserve formatting

    // Constructors
    public TranslationRequest() {}

    // Getters and Setters
    public String getTranslatedText() { return translatedText; }
    public void setTranslatedText(String translatedText) { this.translatedText = translatedText; }

    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }

    public String getFileId() { return fileId; }
    public void setFileId(String fileId) { this.fileId = fileId; }

    public String getTargetLanguage() { return targetLanguage; }
    public void setTargetLanguage(String targetLanguage) { this.targetLanguage = targetLanguage; }

    public List<FormattedElement> getFormattedElements() { return formattedElements; }
    public void setFormattedElements(List<FormattedElement> formattedElements) { this.formattedElements = formattedElements; }

    public Boolean getPreserveFormatting() { return preserveFormatting; }
    public void setPreserveFormatting(Boolean preserveFormatting) { this.preserveFormatting = preserveFormatting; }
}