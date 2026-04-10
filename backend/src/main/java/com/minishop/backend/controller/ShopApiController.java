package com.minishop.backend.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.minishop.backend.model.AddToCartRequest;
import com.minishop.backend.service.SessionService;
import com.minishop.backend.service.ShopService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@Validated
public class ShopApiController {

    private final ShopService shopService;
    private final SessionService sessionService;

    public ShopApiController(ShopService shopService, SessionService sessionService) {
        this.shopService = shopService;
        this.sessionService = sessionService;
    }

    @GetMapping("/api/products")
    public ResponseEntity<?> products() {
        return ResponseEntity.ok(shopService.getProducts());
    }

    @GetMapping("/api/session")
    public ResponseEntity<?> currentSession(Authentication authentication, HttpServletRequest request, HttpSession session) {
        Map<String, Object> payload = new LinkedHashMap<>();
        boolean authenticated = sessionService.isAuthenticated(authentication);

        payload.put("authenticated", authenticated);
        payload.put("theme", sessionService.resolveTheme(request));

        if (authenticated) {
            payload.put("username", authentication.getName());
            payload.put("loginTime", session.getAttribute("loginTime"));
            payload.put("roles", authentication.getAuthorities().stream().map(Object::toString).toList());
        }

        return ResponseEntity.ok(payload);
    }

    @PostMapping("/api/login")
    public ResponseEntity<?> apiLogin(@Valid @RequestBody LoginRequest loginRequest, HttpServletRequest request) {
        SessionService.LoginSession loginSession = sessionService.login(loginRequest.username(), request);
        return ResponseEntity.ok(loginSession);
    }

    @GetMapping("/api/profile")
    public ResponseEntity<?> profile(Authentication authentication, HttpSession session) {
        SessionService.ProfileData profileData = sessionService.getProfileData(session, authentication, true);
        return ResponseEntity.ok(profileData);
    }

    @PostMapping("/api/logout")
    public ResponseEntity<?> apiLogout(HttpServletRequest request, HttpServletResponse response) {
        sessionService.logout(request, response);
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    @GetMapping("/api/theme/{theme}")
    public ResponseEntity<?> setThemeForApi(@PathVariable("theme") String theme, HttpServletResponse response) {
        if (!sessionService.setThemeCookie(theme, response)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Theme must be light or dark"));
        }

        return ResponseEntity.ok(Map.of("message", "Theme updated", "theme", theme));
    }

    @GetMapping("/api/cart")
    public ResponseEntity<?> getCart(HttpSession session) {
        return ResponseEntity.ok(shopService.getCart(session));
    }

    @PostMapping("/api/cart/add")
    public ResponseEntity<?> addToCart(@Valid @RequestBody AddToCartRequest request, HttpSession session) {
        try {
            return ResponseEntity.ok(shopService.addToCart(session, request.getProductId(), request.getQuantity()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/api/admin/summary")
    public ResponseEntity<?> adminSummary() {
        return ResponseEntity.ok(shopService.getAdminSummary());
    }

    public record LoginRequest(@NotBlank String username) {
    }
}
