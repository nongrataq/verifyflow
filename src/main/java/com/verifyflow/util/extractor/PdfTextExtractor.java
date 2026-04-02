package com.verifyflow.util.extractor;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class PdfTextExtractor implements TextExtractor {

    @Override
    public boolean supports(String contentType, String filename) {
        if (contentType != null && contentType.equals("application/pdf")) return true;
        return filename != null && filename.toLowerCase().endsWith(".pdf");
    }

    @Override
    public String extract(InputStream is) throws IOException {
        try (PDDocument doc = Loader.loadPDF(is.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        }
    }
}
