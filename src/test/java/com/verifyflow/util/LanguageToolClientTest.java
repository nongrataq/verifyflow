package com.verifyflow.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.verifyflow.util.api.CheckSummary;
import com.verifyflow.util.api.LanguageToolClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class LanguageToolClientTest {

    private MockWebServer server;
    private LanguageToolClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        String url = server.url("/v2/check").toString();
        client = new LanguageToolClient(new ObjectMapper(), url, "ru-RU", 5, true);
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void check_parsesMatchesAndCategorizes() {
        String json = """
            {
              "software": {"name":"LanguageTool","version":"6.4"},
              "language": {"name":"Russian","code":"ru-RU"},
              "matches": [
                {"message":"Typo","offset":0,"length":5,"rule":{"id":"R1","category":{"id":"TYPOS","name":"Typo"}}},
                {"message":"Typo2","offset":10,"length":3,"rule":{"id":"R2","category":{"id":"TYPOS","name":"Typo"}}},
                {"message":"Gram","offset":20,"length":4,"rule":{"id":"R3","category":{"id":"GRAMMAR","name":"Gr"}}},
                {"message":"Style","offset":30,"length":2,"rule":{"id":"R4","category":{"id":"STYLE","name":"St"}}}
              ]
            }""";
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(json));

        CheckSummary result = client.check("Привет мир это тестовый текст");

        assertThat(result.getTotalErrors()).isEqualTo(4);
        assertThat(result.getSpellingErrors()).isEqualTo(2);
        assertThat(result.getGrammarErrors()).isEqualTo(1);
        assertThat(result.getStyleErrors()).isEqualTo(1);
        assertThat(result.getLanguage()).isEqualTo("ru-RU");
        assertThat(result.getDetailsJson()).contains("TYPOS");
    }

    @Test
    void check_emptyText_noCall() {
        CheckSummary r = client.check("");
        assertThat(r.getTotalErrors()).isZero();
        assertThat(server.getRequestCount()).isZero();
    }

    @Test
    void check_httpError_returnsEmpty() {
        server.enqueue(new MockResponse().setResponseCode(500));
        CheckSummary r = client.check("Какой-то текст");
        assertThat(r.getTotalErrors()).isZero();
    }

    @Test
    void check_disabled_noNetworkCall() {
        LanguageToolClient disabled = new LanguageToolClient(
                new ObjectMapper(), server.url("/v2/check").toString(), "ru-RU", 5, false);
        CheckSummary r = disabled.check("Hello");
        assertThat(r.getTotalErrors()).isZero();
        assertThat(server.getRequestCount()).isZero();
    }
}
