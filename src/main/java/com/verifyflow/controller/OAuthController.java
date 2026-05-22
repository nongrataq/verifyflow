package com.verifyflow.controller;

import com.verifyflow.entity.User;
import com.verifyflow.security.CustomUserDetails;
import com.verifyflow.service.AuditService;
import com.verifyflow.service.OAuthService;
import com.verifyflow.util.oauth.GitHubOAuthClient;
import com.verifyflow.util.oauth.GitHubProfile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.SecureRandom;
import java.util.Base64;

@Slf4j
@Controller
@RequiredArgsConstructor
public class OAuthController {

    private static final String STATE_ATTR = "oauth_state";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final GitHubOAuthClient gitHubClient;
    private final OAuthService oAuthService;
    private final AuditService auditService;

    @GetMapping("/oauth/github")
    public String start(HttpSession session) {
        if (!gitHubClient.isConfigured()) {
            return "redirect:/login?oauth_unavailable";
        }
        String state = randomState();
        session.setAttribute(STATE_ATTR, state);
        return "redirect:" + gitHubClient.buildAuthorizeUrl(state);
    }

    @GetMapping("/oauth/github/callback")
    public String callback(@RequestParam(required = false) String code,
                           @RequestParam(required = false) String state,
                           HttpServletRequest request,
                           HttpSession session) {
        String expectedState = (String) session.getAttribute(STATE_ATTR);
        session.removeAttribute(STATE_ATTR);

        if (code == null || state == null || expectedState == null || !expectedState.equals(state)) {
            log.warn("OAuth callback с неверным state");
            return "redirect:/login?oauth_error";
        }

        try {
            String token = gitHubClient.exchangeCodeForToken(code);
            GitHubProfile profile = gitHubClient.fetchProfile(token);
            User user = oAuthService.findOrCreateFromGitHub(profile);
            authenticate(user, request);
            return "redirect:/dashboard";
        } catch (Exception e) {
            log.error("Ошибка входа через GitHub", e);
            return "redirect:/login?oauth_error";
        }
    }

    private void authenticate(User user, HttpServletRequest request) {
        request.changeSessionId();
        CustomUserDetails details = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        request.getSession().setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        auditService.record("OAUTH_LOGIN", user.getId(), user.getUsername(), "Вход через GitHub");
    }

    private String randomState() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
