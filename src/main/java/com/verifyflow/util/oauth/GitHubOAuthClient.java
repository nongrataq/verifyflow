package com.verifyflow.util.oauth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.verifyflow.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Slf4j
@Component
public class GitHubOAuthClient {

    private static final String AUTHORIZE_URL = "https://github.com/login/oauth/authorize";
    private static final String TOKEN_URL = "https://github.com/login/oauth/access_token";
    private static final String USER_URL = "https://api.github.com/user";
    private static final String EMAILS_URL = "https://api.github.com/user/emails";

    private final OkHttpClient http;
    private final ObjectMapper mapper;
    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;

    public GitHubOAuthClient(ObjectMapper mapper,
                             @Value("${verifyflow.oauth.github.client-id:}") String clientId,
                             @Value("${verifyflow.oauth.github.client-secret:}") String clientSecret,
                             @Value("${verifyflow.oauth.github.redirect-uri:http://localhost:8080/oauth/github/callback}") String redirectUri) {
        this.mapper = mapper;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.redirectUri = redirectUri;
        this.http = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(15))
                .build();
    }

    public boolean isConfigured() {
        return clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank();
    }

    public String buildAuthorizeUrl(String state) {
        return AUTHORIZE_URL
                + "?client_id=" + enc(clientId)
                + "&redirect_uri=" + enc(redirectUri)
                + "&scope=" + enc("read:user user:email")
                + "&state=" + enc(state);
    }

    public String exchangeCodeForToken(String code) {
        RequestBody body = new FormBody.Builder()
                .add("client_id", clientId)
                .add("client_secret", clientSecret)
                .add("code", code)
                .add("redirect_uri", redirectUri)
                .build();

        Request request = new Request.Builder()
                .url(TOKEN_URL)
                .header("Accept", "application/json")
                .post(body)
                .build();

        try (Response response = http.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new BusinessException("GitHub не отдал токен (код " + response.code() + ")");
            }
            JsonNode node = mapper.readTree(response.body().string());
            JsonNode token = node.get("access_token");
            if (token == null || token.asText().isBlank()) {
                throw new BusinessException("В ответе GitHub нет access_token");
            }
            return token.asText();
        } catch (IOException e) {
            throw new BusinessException("Ошибка обмена кода на токен GitHub", e);
        }
    }

    public GitHubProfile fetchProfile(String accessToken) {
        JsonNode user = get(USER_URL, accessToken);

        String email = user.hasNonNull("email") ? user.get("email").asText() : null;
        if (email == null) {
            email = fetchPrimaryEmail(accessToken);
        }

        return GitHubProfile.builder()
                .id(user.get("id").asText())
                .login(user.get("login").asText())
                .name(user.hasNonNull("name") ? user.get("name").asText() : null)
                .email(email)
                .build();
    }

    private String fetchPrimaryEmail(String accessToken) {
        try {
            JsonNode emails = get(EMAILS_URL, accessToken);
            if (emails.isArray()) {
                for (JsonNode e : emails) {
                    if (e.path("primary").asBoolean(false)) {
                        return e.path("email").asText(null);
                    }
                }
                if (!emails.isEmpty()) {
                    return emails.get(0).path("email").asText(null);
                }
            }
        } catch (Exception e) {
            log.warn("Не удалось получить email из GitHub: {}", e.getMessage());
        }
        return null;
    }

    private JsonNode get(String url, String accessToken) {
        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + accessToken)
                .header("Accept", "application/vnd.github+json")
                .get()
                .build();
        try (Response response = http.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new BusinessException("GitHub API вернул код " + response.code());
            }
            return mapper.readTree(response.body().string());
        } catch (IOException e) {
            throw new BusinessException("Ошибка запроса к GitHub API", e);
        }
    }

    private static String enc(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
