package com.App.service;

import org.springframework.stereotype.Service;
import java.util.regex.Pattern;

@Service
public class TranslationService {

    public String processTranslation(String originalText, String translatedText) {
        if (translatedText == null) {
            return "";
        }

        return translatedText.trim()
                .replaceAll("\\s+", " ")
                .replaceAll("\\n\\s*\\n", "\n\n");
    }

    public boolean validateTranslation(String original, String translated) {
        if (translated == null || translated.trim().isEmpty()) {
            return false;
        }

        if (translated.length() > 50000) {
            return false;
        }

        // Create pattern locally instead of as a field
        Pattern validTextPattern = Pattern.compile("^[\\p{L}\\p{N}\\p{P}\\p{Z}]+$", Pattern.UNICODE_CHARACTER_CLASS);
        return validTextPattern.matcher(translated).find();
    }
}