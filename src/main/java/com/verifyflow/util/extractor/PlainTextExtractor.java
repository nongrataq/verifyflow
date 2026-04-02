package com.verifyflow.util.extractor;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@Component
public class PlainTextExtractor implements TextExtractor {

    @Override
    public boolean supports(String contentType, String filename) {
        if (contentType != null && contentType.startsWith("text/")) return true;
        return filename != null && filename.toLowerCase().endsWith(".txt");
    }

    @Override
    public String extract(InputStream is) throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            return r.lines().collect(Collectors.joining("\n"));
        }
    }
}
