package com.oceanview.app.controller;

import com.oceanview.app.model.Reservation;
import com.oceanview.app.service.ReservationService;
import com.oceanview.app.util.HttpUtil;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.Map;

public class GuestController implements HttpHandler {

    private final ReservationService reservationService = new ReservationService();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;

        try {
            String method = exchange.getRequestMethod().toUpperCase();
            String path = exchange.getRequestURI().getPath(); // /guest/booking

            if (!"POST".equals(method) || !"/guest/booking".equals(path)) {
                HttpUtil.sendJson(exchange, 404, "{\"found\":false,\"message\":\"Not Found\"}");
                return;
            }

            Map<String, String> form = HttpUtil.parseFormBody(exchange);

            String reservationNo = form.getOrDefault("reservationNo", "").trim();
            String contactNo = form.getOrDefault("contactNo", "").trim();

            if (reservationNo.isEmpty() || contactNo.isEmpty()) {
                HttpUtil.sendJson(exchange, 400, "{\"found\":false,\"message\":\"reservationNo and contactNo are required\"}");
                return;
            }

            Reservation r = reservationService.guestLookup(reservationNo, contactNo);
            if (r == null) {
                HttpUtil.sendJson(exchange, 404, "{\"found\":false,\"message\":\"Reservation not found or contact number mismatch\"}");
                return;
            }

            String json = String.format(
                    "{\"found\":true,\"reservationNo\":\"%s\",\"guestName\":\"%s\",\"roomTypeId\":%d,\"checkIn\":\"%s\",\"checkOut\":\"%s\"}",
                    HttpUtil.jsonEscape(r.getReservationNo()),
                    HttpUtil.jsonEscape(r.getGuestName()),
                    r.getRoomTypeId(),
                    r.getCheckIn().toString(),
                    r.getCheckOut().toString()
            );

            HttpUtil.sendJson(exchange, 200, json);
        } catch (Exception e) {
            HttpUtil.sendJson(exchange, 500, "{\"found\":false,\"message\":\"Server error\"}");
        }
    }
}