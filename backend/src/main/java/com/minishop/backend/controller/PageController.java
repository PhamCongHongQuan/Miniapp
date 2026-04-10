package com.minishop.backend.controller;

import java.net.URI;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.minishop.backend.service.SessionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@RestController
public class PageController {

    private final SessionService sessionService;

    public PageController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home(Authentication authentication, HttpServletRequest request) {
        boolean authenticated = sessionService.isAuthenticated(authentication);
        String username = authenticated ? escapeHtml(authentication.getName()) : "";
        String greeting = authenticated ? "Xin chao, " + username : "Ban chua dang nhap";
        String theme = sessionService.resolveTheme(request);

        String background = "dark".equals(theme) ? "#151515" : "#f5f7fb";
        String textColor = "dark".equals(theme) ? "#f2f2f2" : "#1f2937";
        String cardColor = "dark".equals(theme) ? "#1f1f1f" : "#ffffff";

        return """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>Mini Profile App</title>
              <style>
                body { font-family: Segoe UI, sans-serif; background: %s; color: %s; margin: 0; padding: 24px; }
                .card { max-width: 700px; margin: 0 auto; background: %s; border-radius: 12px; padding: 20px; box-shadow: 0 8px 24px rgba(0,0,0,.08); }
                a { color: #0d6efd; text-decoration: none; margin-right: 10px; }
                .theme { margin-top: 12px; }
              </style>
            </head>
            <body>
              <div class="card">
                <h1>Mini Profile App</h1>
                <p>%s</p>
                <p>Theme hien tai: <strong>%s</strong></p>
                <div class="theme">
                  <a href="/set-theme/light">Chon Light</a>
                  <a href="/set-theme/dark">Chon Dark</a>
                </div>
                <div style="margin-top:16px;">
                  <a href="/login">Dang nhap</a>
                  <a href="/profile">Profile</a>
                  <a href="/logout">Dang xuat</a>
                  <a href="/admin">Quan tri</a>
                </div>
              </div>
            </body>
            </html>
            """.formatted(background, textColor, cardColor, greeting, theme);
    }

    @GetMapping(value = "/login", produces = MediaType.TEXT_HTML_VALUE)
    public String loginForm(@RequestParam(name = "error", required = false) String error) {
        String errorMessage = error == null ? "" : "<p style='color:#dc2626'>Username khong duoc de trong.</p>";
        return """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>Login</title>
              <style>
                body { font-family: Segoe UI, sans-serif; background: #f5f7fb; margin: 0; padding: 24px; }
                .card { max-width: 420px; margin: 0 auto; background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 8px 24px rgba(0,0,0,.08); }
                input, button { width: 100%%; padding: 10px; border-radius: 8px; margin-top: 10px; }
                button { border: none; background: #0d6efd; color: #fff; cursor: pointer; }
              </style>
            </head>
            <body>
              <div class="card">
                <h2>Dang nhap</h2>
                %s
                <form method="post" action="/login">
                  <label for="username">Username</label>
                  <input id="username" name="username" type="text" placeholder="Nhap username" required />
                  <button type="submit">Dang nhap</button>
                </form>
              </div>
            </body>
            </html>
            """.formatted(errorMessage);
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@RequestParam("username") String username, HttpServletRequest request) {
        if (username == null || username.trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.FOUND).location(URI.create("/login?error=1")).build();
        }

        sessionService.login(username, request);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create("/profile")).build();
    }

    @GetMapping(value = "/profile", produces = MediaType.TEXT_HTML_VALUE)
    public String profile(Authentication authentication, HttpSession session) {
        SessionService.ProfileData profileData = sessionService.getProfileData(session, authentication, true);

        return """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>Profile</title>
              <style>
                body { font-family: Segoe UI, sans-serif; background: #f9fafb; margin: 0; padding: 24px; }
                .card { max-width: 650px; margin: 0 auto; background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 8px 24px rgba(0,0,0,.08); }
                li { margin-bottom: 8px; }
                a { margin-right: 12px; }
              </style>
            </head>
            <body>
              <div class="card">
                <h2>Trang ca nhan</h2>
                <ul>
                  <li>Username: <strong>%s</strong></li>
                  <li>Thoi diem dang nhap: <strong>%s</strong></li>
                  <li>So lan truy cap /profile trong phien hien tai: <strong>%d</strong></li>
                </ul>
                <p>F5 trang nay de thay bo dem tang len 1.</p>
                <a href="/">Trang chu</a>
                <a href="/logout">Dang xuat</a>
              </div>
            </body>
            </html>
            """.formatted(
            escapeHtml(profileData.username()),
            escapeHtml(profileData.loginTime()),
            profileData.profileVisitCount()
        );
    }

    @GetMapping("/set-theme/{theme}")
    public ResponseEntity<Void> setTheme(@PathVariable("theme") String theme, HttpServletResponse response) {
        if (!sessionService.setThemeCookie(theme, response)) {
            return ResponseEntity.badRequest().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setLocation(URI.create("/"));
        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }

    @GetMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        sessionService.logout(request, response);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create("/login")).build();
    }

    @GetMapping(value = "/admin", produces = MediaType.TEXT_HTML_VALUE)
    public String admin(Authentication authentication) {
        return """
            <!DOCTYPE html>
            <html lang="vi">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>Admin</title>
            </head>
            <body>
              <h2>Trang quan tri</h2>
              <p>Xin chao, %s</p>
              <a href="/">Ve trang chu</a>
            </body>
            </html>
            """.formatted(escapeHtml(authentication.getName()));
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }
}
