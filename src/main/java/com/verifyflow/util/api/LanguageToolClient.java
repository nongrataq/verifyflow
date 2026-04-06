package com.verifyflow.util.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;

/**
 * Клиент для публичного API LanguageTool.
 *
 * Запрос:   POST https://api.languagetool.org/v2/check
 * Тело:     application/x-www-form-urlencoded
 *           text=<...>&language=<ru-RU>
 *
 * Используется OkHttp напрямую, без готовых SDK.
 * JSON разбирается вручную через Jackson ObjectMapper в DTO {@link LanguageToolResponse}.
 */
@Slf4j
@Component
public class LanguageToolClient {

    private static final MediaType FORM = MediaType.parse("application/x-www-form-urlencoded; charset=utf-8");
    private static final int MAX_TEXT_LEN = 20_000;   // лимит API
    private static final int MAX_DETAILS = 50;         // храним не более 50 ошибок в JSON

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String endpoint;
    private final String defaultLanguage;
    private final boolean enabled;

    public LanguageToolClient(ObjectMapper objectMapper,
                              @Value("${verifyflow.languagetool.url}") String endpoint,
                              @Value("${verifyflow.languagetool.language}") String defaultLanguage,
                              @Value("${verifyflow.languagetool.timeout-seconds:20}") long timeoutSeconds,
                              @Value("${verifyflow.languagetool.enabled:true}") boolean enabled) {
        this.objectMapper = objectMapper;
        this.endpoint = endpoint;
        this.defaultLanguage = defaultLanguage;
        this.enabled = enabled;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .readTimeout(Duration.ofSeconds(timeoutSeconds))
                .writeTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    /**
     * Проверяет текст через LanguageTool и возвращает агрегированный результат.
     *
     * Если клиент отключён (verifyflow.languagetool.enabled=false) или текст пуст —
     * возвращает пустой {@link CheckSummary} без сетевого вызова.
     */
    public CheckSummary check(String text) {
        return check(text, defaultLanguage);
    }

    public CheckSummary check(String rawText, String language) {
        if (!enabled) {
            log.info("LanguageTool отключён, пропускаю проверку");
            return empty(rawText, language);
        }
        if (rawText == null || rawText.isBlank()) {
            return empty(rawText, language);
        }

        String text = rawText.length() > MAX_TEXT_LEN ? rawText.substring(0, MAX_TEXT_LEN) : rawText;

        RequestBody body = RequestBody.create(
                "text=" + formUrlEncode(text) + "&language=" + formUrlEncode(language),
                FORM
        );
        Request request = new Request.Builder()
                .url(endpoint)
                .post(body)
                .header("Accept", "application/json")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                log.warn("LanguageTool ответил HTTP {}", response.code());
                return empty(text, language);
            }
            String json = response.body().string();
            LanguageToolResponse parsed = objectMapper.readValue(json, LanguageToolResponse.class);
            return aggregate(parsed, text);
        } catch (IOException e) {
            log.error("Ошибка вызова LanguageTool API", e);
            return empty(text, language);
        } catch (RuntimeException e) {
            log.error("Непредвиденная ошибка при проверке текста LanguageTool", e);
            return empty(text, language);
        }
    }

    private CheckSummary aggregate(LanguageToolResponse r, String text) {
        int spelling = 0, grammar = 0, style = 0;
        for (LanguageToolResponse.Match m : r.getMatches()) {
            String cat = m.getRule() != null && m.getRule().getCategory() != null
                    ? m.getRule().getCategory().getId() : "";
            if ("TYPOS".equalsIgnoreCase(cat)) spelling++;
            else if ("GRAMMAR".equalsIgnoreCase(cat)) grammar++;
            else if ("STYLE".equalsIgnoreCase(cat) || "REDUNDANCY".equalsIgnoreCase(cat)) style++;
        }

        String details = buildDetailsJson(r);
        String lang = r.getLanguage() != null ? r.getLanguage().getCode() : null;

        return CheckSummary.builder()
                .totalErrors(r.getMatches().size())
                .spellingErrors(spelling)
                .grammarErrors(grammar)
                .styleErrors(style)
                .textLength(text.length())
                .language(lang)
                .detailsJson(details)
                .build();
    }

    private String buildDetailsJson(LanguageToolResponse r) {
        ArrayNode arr = objectMapper.createArrayNode();
        int limit = Math.min(r.getMatches().size(), MAX_DETAILS);
        for (int i = 0; i < limit; i++) {
            LanguageToolResponse.Match m = r.getMatches().get(i);
            ObjectNode node = objectMapper.createObjectNode();
            node.put("offset", m.getOffset());
            node.put("length", m.getLength());
            node.put("message", m.getMessage());
            if (m.getRule() != null) {
                node.put("ruleId", m.getRule().getId());
                if (m.getRule().getCategory() != null) {
                    node.put("category", m.getRule().getCategory().getId());
                }
            }
            if (m.getContext() != null) {
                node.put("context", m.getContext().getText());
            }
            arr.add(node);
        }
        try {
            return objectMapper.writeValueAsString(arr);
        } catch (Exception e) {
            return "[]";
        }
    }

    private CheckSummary empty(String text, String language) {
        return CheckSummary.builder()
                .totalErrors(0)
                .textLength(text == null ? 0 : text.length())
                .language(language)
                .detailsJson("[]")
                .build();
    }

    private String formUrlEncode(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
    }
}
