package com.minishop.backend.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Service
public class SessionService {

    private static final DateTimeFormatter LOGIN_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public LoginSession login(String rawUsername, HttpServletRequest request) {
        String username = rawUsername == null ? "" : rawUsername.trim();
        if (username.isEmpty()) {
            throw new IllegalArgumentException("Username is required");
        }

        List<GrantedAuthority> authorities = buildAuthorities(username);
        Authentication authentication = new UsernamePasswordAuthenticationToken(username, null, authorities);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        String loginTime = LocalDateTime.now().format(LOGIN_TIME_FORMATTER);
        session.setAttribute("username", username);
        session.setAttribute("loginTime", loginTime);
        session.setAttribute("profileVisitCount", 0);

        return new LoginSession(username, loginTime, authorities.stream().map(GrantedAuthority::getAuthority).toList());
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }

    public ProfileData getProfileData(HttpSession session, Authentication authentication, boolean incrementCounter) {
        Integer currentCount = (Integer) session.getAttribute("profileVisitCount");
        if (currentCount == null) {
            currentCount = 0;
        }

        if (incrementCounter) {
            currentCount += 1;
            session.setAttribute("profileVisitCount", currentCount);
        }

        String loginTime = (String) session.getAttribute("loginTime");
        if (loginTime == null) {
            loginTime = LocalDateTime.now().format(LOGIN_TIME_FORMATTER);
            session.setAttribute("loginTime", loginTime);
        }

        return new ProfileData(authentication.getName(), loginTime, currentCount);
    }

    public String resolveTheme(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return "light";
        }

        for (Cookie cookie : request.getCookies()) {
            if ("theme".equals(cookie.getName()) && isThemeAllowed(cookie.getValue())) {
                return cookie.getValue();
            }
        }

        return "light";
    }

    public boolean setThemeCookie(String theme, HttpServletResponse response) {
        if (!isThemeAllowed(theme)) {
            return false;
        }

        Cookie cookie = new Cookie("theme", theme);
        cookie.setPath("/");
        cookie.setMaxAge((int) Duration.ofMinutes(10).getSeconds());
        cookie.setHttpOnly(false);
        response.addCookie(cookie);
        return true;
    }

    public boolean isAuthenticated(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated() && authentication.getAuthorities() != null
            && authentication.getAuthorities().stream().noneMatch(auth -> "ROLE_ANONYMOUS".equals(auth.getAuthority()));
    }

    private List<GrantedAuthority> buildAuthorities(String username) {
        if ("admin".equalsIgnoreCase(username)) {
            return List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_USER"));
        }
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private boolean isThemeAllowed(String theme) {
        return "light".equals(theme) || "dark".equals(theme);
    }

    public record LoginSession(String username, String loginTime, List<String> roles) {
    }

    public record ProfileData(String username, String loginTime, Integer profileVisitCount) {
    }
}
