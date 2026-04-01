package com.verifyflow.util.extractor;

import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class DocxTextExtractor implements TextExtractor {

    @Override
    public boolean supports(String contentType, String filename) {
        if (contentType != null && contentType.contains("wordprocessingml")) return true;
        return filename != null && filename.toLowerCase().endsWith(".docx");
    }

    @Override
    public String extract(InputStream is) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(is);
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            String text = extractor.getText();
            return text == null ? "" : text;
        }
    }
}
