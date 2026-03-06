package com.oceanview.app.util;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HttpUtil {

    // Simple CORS (for local HTML calling Java API)
    public static boolean handlePreflight(HttpExchange exchange) throws IOException {
        addCors(exchange);
        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return true;
        }
        return false;
    }

    public static void addCors(HttpExchange exchange) {
    Headers h = exchange.getResponseHeaders();
    h.set("Access-Control-Allow-Origin", "*");
    h.set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
    // ✅ allow custom headers for simple auth/role checks
    h.set("Access-Control-Allow-Headers", "Content-Type, X-Role");
}

    /**
     * Parses request body into a map.
     * Supports BOTH:
     *  - application/x-www-form-urlencoded  (k=v&k2=v2)
     *  - application/json                  ({"k":"v"})
     */
    public static Map<String, String> parseBody(HttpExchange exchange) throws IOException {
        String raw = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isBlank()) return map;

        String trimmed = raw.trim();

        // JSON?
        String ctype = exchange.getRequestHeaders().getFirst("Content-Type");
        boolean looksJson = trimmed.startsWith("{") && trimmed.endsWith("}");
        boolean isJson = (ctype != null && ctype.toLowerCase().contains("application/json")) || looksJson;

        if (isJson) {
            // Very small JSON reader (enough for assignment: strings + numbers)
            String[] keys = {"username", "password", "email", "role", "reservationNo", "guestName", "address", "contactNo", "roomTypeId", "checkIn", "checkOut"};
            for (String k : keys) {
                String v = jsonGet(trimmed, k);
                if (v != null) map.put(k, v);
            }
            return map;
        }

        // Form URL Encoded
        for (String pair : trimmed.split("&")) {
            String[] parts = pair.split("=", 2);
            String k = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String v = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            map.put(k, v);
        }
        return map;
    }

    // Backward compatible name used by older code
    public static Map<String, String> parseFormBody(HttpExchange exchange) throws IOException {
        return parseBody(exchange);
    }

    public static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        addCors(exchange);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        Headers h = exchange.getResponseHeaders();
        h.set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    public static void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        addCors(exchange);
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        Headers h = exchange.getResponseHeaders();
        h.set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    public static String jsonEscape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    // ---- Compatibility helpers (some older code uses these names) ----
    public static String escapeJson(String s) { return jsonEscape(s); }

    /**
     * Extract a string/primitive value from a very simple JSON object.
     * Returns null if key not found.
     */
    public static String jsonGet(String json, String key) {
        if (json == null || key == null) return null;
        String j = json.trim();
        String needle = "\"" + key + "\"";
        int i = j.indexOf(needle);
        if (i < 0) return null;
        int colon = j.indexOf(':', i + needle.length());
        if (colon < 0) return null;
        int p = colon + 1;
        while (p < j.length() && Character.isWhitespace(j.charAt(p))) p++;
        if (p >= j.length()) return null;

        char ch = j.charAt(p);
        if (ch == '"') {
            p++;
            StringBuilder sb = new StringBuilder();
            while (p < j.length()) {
                char c = j.charAt(p);
                if (c == '\\' && p + 1 < j.length()) {
                    sb.append(j.charAt(p + 1));
                    p += 2;
                    continue;
                }
                if (c == '"') break;
                sb.append(c);
                p++;
            }
            return sb.toString();
        }

        int end = p;
        while (end < j.length() && j.charAt(end) != ',' && j.charAt(end) != '}') end++;
        String val = j.substring(p, end).trim();
        if (val.isEmpty() || "null".equalsIgnoreCase(val)) return null;
        return val;
    }
}
