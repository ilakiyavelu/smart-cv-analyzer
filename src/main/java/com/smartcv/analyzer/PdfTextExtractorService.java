package com.smartcv.analyzer;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PdfTextExtractorService {

    public static class ExtractedResume {
        private final String text;
        private final int pageCount;

        public ExtractedResume(String text, int pageCount) {
            this.text = text;
            this.pageCount = pageCount;
        }

        public String getText() { return text; }
        public int getPageCount() { return pageCount; }
    }

    public ExtractedResume extractResumeData(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();

        if (filename != null && filename.toLowerCase().endsWith(".pdf")) {
            try (PDDocument document = Loader.loadPDF(file.getBytes())) {
                PDFTextStripper stripper = new PDFTextStripper();
                return new ExtractedResume(stripper.getText(document), document.getNumberOfPages());
            }
        } else {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
                StringBuilder builder = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    builder.append(line).append("\n");
                }
                return new ExtractedResume(builder.toString(), 1);
            }
        }
    }

    public String extractText(MultipartFile file) throws IOException {
        return extractResumeData(file).getText();
    }

    public double extractCgpa(String text) {
        if (text == null || text.isBlank()) return 0.0;

        Pattern pattern = Pattern.compile(
                "(?i)(?:cgpa|gpa)\\s*[:\\-]?\\s*(\\d+(?:\\.\\d+)?)|(\\d+(?:\\.\\d+)?)\\s*(?:/10)?\\s*(?i)(?:cgpa|gpa)"
        );
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            String rawVal = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
            try {
                double val = Double.parseDouble(rawVal);
                if (val > 0.0 && val <= 10.0) {
                    return val;
                }
            } catch (NumberFormatException ignored) {
                // Continue checking next match
            }
        }
        return 0.0;
    }

    public int extractBacklogs(String text) {
        if (text == null || text.isBlank()) return 0;
        Pattern pattern = Pattern.compile(
                "(?i)(?:backlogs?|arrears?|standing\\s*arrears?)\\s*[:\\-]?\\s*(\\d+)"
        );
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            try {
                int count = Integer.parseInt(matcher.group(1));
                return Math.max(0, count);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }
}