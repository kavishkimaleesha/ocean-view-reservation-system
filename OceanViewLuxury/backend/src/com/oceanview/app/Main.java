package com.oceanview.app;

import com.oceanview.app.controller.AuthController;
import com.oceanview.app.controller.ReservationController;
import com.oceanview.app.controller.GuestController; // ✅ NEW
import com.oceanview.app.util.Config;
import com.oceanview.app.util.HttpUtil;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;

public class Main {
    public static void main(String[] args) throws Exception {
        Config cfg = Config.load("resources/config.properties");
        int port = cfg.getInt("server.port", 8080);

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/help", exchange -> {
            if (HttpUtil.handlePreflight(exchange)) return;
            String body = """
                <h2>Ocean View Resort API</h2>
                <ul>
                  <li>POST /auth/login (username, password)</li>
                  <li>POST /auth/register (username, email, password)</li>
                  <li>POST /reservations (reservationNo optional, guestName, address, contactNo, roomTypeId, checkIn, checkOut)</li>
                  <li>GET  /reservations  (STAFF only: send header X-Role: STAFF)</li>
                  <li>GET  /reservations/{reservationNo}</li>
                  <li>GET  /reservations/{reservationNo}/bill</li>
                  <li>POST /guest/booking (reservationNo, contactNo)</li>
                </ul>
            """;
            HttpUtil.sendHtml(exchange, 200, body);
        });

        server.createContext("/auth/login", new AuthController(cfg));
        server.createContext("/auth/register", new AuthController(cfg));

        // Reservation endpoints (POST create, GET list, GET details, GET bill)
        server.createContext("/reservations", new ReservationController(cfg));

        // ✅ NEW: Guest booking check endpoint
        server.createContext("/guest/booking", new GuestController());

        server.setExecutor(null);
        server.start();

        System.out.println("Backend running on http://localhost:" + port);
        System.out.println("Try: http://localhost:" + port + "/help");
    }
}