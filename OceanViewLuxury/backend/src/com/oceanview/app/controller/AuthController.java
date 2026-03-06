package com.oceanview.app.controller;

import com.oceanview.app.model.User;
import com.oceanview.app.service.AuthService;
import com.oceanview.app.util.Config;
import com.oceanview.app.util.Db;
import com.oceanview.app.util.HttpUtil;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.Map;

/**
 * Handles:
 *  - POST /auth/login   (form: username, password)
 *  - POST /auth/register (form: username, email, password)
 */
public class AuthController implements HttpHandler {
    private final AuthService authService = new AuthService();

    // Backward-compatible no-arg constructor (for older Main.java versions)
    public AuthController() { }

    public AuthController(Config cfg) {
        Db.init(cfg);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;

        try {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                HttpUtil.sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            String path = exchange.getHttpContext().getPath();
            Map<String, String> form = HttpUtil.parseFormBody(exchange);

            if ("/auth/login".equals(path)) {
                handleLogin(exchange, form);
                return;
            }

            if ("/auth/register".equals(path)) {
                handleRegister(exchange, form);
                return;
            }

            HttpUtil.sendJson(exchange, 404, "{\"error\":\"Not Found\"}");
        } catch (Exception e) {
            HttpUtil.sendJson(exchange, 500, "{\"error\":\"" + HttpUtil.jsonEscape(e.getMessage()) + "\"}");
        }
    }

    private void handleLogin(HttpExchange exchange, Map<String, String> form) throws Exception {
        String username = form.getOrDefault("username", "");
        String password = form.getOrDefault("password", "");

        User u = authService.login(username, password);
        if (u == null) {
            HttpUtil.sendJson(exchange, 401, "{\"success\":false,\"message\":\"Invalid credentials\"}");
            return;
        }

        String json = String.format(
                "{\"success\":true,\"username\":\"%s\",\"role\":\"%s\"}",
                HttpUtil.jsonEscape(u.getUsername()),
                HttpUtil.jsonEscape(u.getRole())
        );
        HttpUtil.sendJson(exchange, 200, json);
    }

    private void handleRegister(HttpExchange exchange, Map<String, String> form) throws Exception {
        String username = form.getOrDefault("username", "");
        String email = form.getOrDefault("email", "");
        String password = form.getOrDefault("password", "");

        String err = authService.registerGuest(username, email, password);
        if (err != null) {
            HttpUtil.sendJson(exchange, 400,
                    "{\"success\":false,\"message\":\"" + HttpUtil.jsonEscape(err) + "\"}");
            return;
        }

        HttpUtil.sendJson(exchange, 200, "{\"success\":true,\"message\":\"Account created\"}");
    }
}
