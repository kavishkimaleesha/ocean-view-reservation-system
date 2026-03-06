package com.oceanview.app.controller;

import com.oceanview.app.model.Reservation;
import com.oceanview.app.model.RoomType;
import com.oceanview.app.service.BillService;
import com.oceanview.app.service.ReservationService;
import com.oceanview.app.util.Config;
import com.oceanview.app.util.Db;
import com.oceanview.app.util.HttpUtil;
import com.oceanview.app.util.Validation;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class ReservationController implements HttpHandler {
    private final ReservationService reservationService = new ReservationService();
    private final BillService billService = new BillService();

    // Backward-compatible no-arg constructor (for older Main.java versions)
    public ReservationController() { }

    public ReservationController(Config cfg) { Db.init(cfg); }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpUtil.handlePreflight(exchange)) return;
        try {
            String method = exchange.getRequestMethod().toUpperCase();
            String path = exchange.getRequestURI().getPath(); // /reservations or /reservations/R001/bill
            String[] parts = path.split("/");

            // ✅ NEW: Staff report endpoint
            if (method.equals("GET") && parts.length == 2) { handleListAll(exchange); return; }

            if (method.equals("POST") && parts.length == 2) { handleAdd(exchange); return; }
            if (method.equals("GET") && parts.length == 3) { handleGet(exchange, parts[2]); return; }
            if (method.equals("GET") && parts.length == 4 && "bill".equalsIgnoreCase(parts[3])) { handleBill(exchange, parts[2]); return; }

            HttpUtil.sendJson(exchange, 404, "{\"error\":\"Not Found\"}");
        }
        // ✅ NEW: if reservation number already exists (or other validation issues)
        catch (IllegalArgumentException e) {
            HttpUtil.sendJson(exchange, 400, "{\"error\":\"" + HttpUtil.jsonEscape(e.getMessage()) + "\"}");
        }
        // keep generic errors as server error
        catch (Exception e) {
            HttpUtil.sendJson(exchange, 500, "{\"error\":\"" + HttpUtil.jsonEscape(e.getMessage()) + "\"}");
        }
    }

    // Generate a unique reservation number like OVR-123456
    private String generateReservationNo() throws Exception {
        for (int i = 0; i < 10; i++) {
            int n = ThreadLocalRandom.current().nextInt(100000, 999999);
            String candidate = "OVR-" + n;

            if (reservationService.get(candidate) == null) {
                return candidate;
            }
        }
        return "OVR-" + System.currentTimeMillis();
    }

    private void handleAdd(HttpExchange exchange) throws Exception {
        Map<String, String> form = HttpUtil.parseFormBody(exchange);

        // reservationNo is OPTIONAL now (auto-generated if empty)
        String reservationNo = form.getOrDefault("reservationNo", "").trim();
        String guestName = form.getOrDefault("guestName", "").trim();
        String address = form.getOrDefault("address", "").trim();
        String contactNo = form.getOrDefault("contactNo", "").trim();
        String roomTypeIdStr = form.getOrDefault("roomTypeId", "").trim();
        String checkInStr = form.getOrDefault("checkIn", "").trim();
        String checkOutStr = form.getOrDefault("checkOut", "").trim();

        Validation.requireNonBlank(guestName, "Guest Name");
        Validation.requireNonBlank(address, "Address");
        Validation.requirePhoneLike(contactNo, "Contact No");
        Validation.requireNonBlank(roomTypeIdStr, "Room Type");

        int roomTypeId;
        try { roomTypeId = Integer.parseInt(roomTypeIdStr); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Room Type must be numeric (roomTypeId)."); }

        LocalDate in = Validation.parseDate(checkInStr, "Check-in");
        LocalDate out = Validation.parseDate(checkOutStr, "Check-out");
        Validation.nights(in, out);

        // auto-generate if empty
        if (reservationNo.isEmpty()) {
            reservationNo = generateReservationNo();
        }

        Reservation created = new Reservation(reservationNo, guestName, address, contactNo, roomTypeId, in, out);

        reservationService.add(created);

        String json = String.format(
            "{\"success\":true," +
                "\"message\":\"Your reservation has been confirmed.\"," +
                "\"reservationNo\":\"%s\"," +
                "\"guestName\":\"%s\"," +
                "\"address\":\"%s\"," +
                "\"contactNo\":\"%s\"," +
                "\"roomTypeId\":%d," +
                "\"checkIn\":\"%s\"," +
                "\"checkOut\":\"%s\"}",
            HttpUtil.jsonEscape(created.getReservationNo()),
            HttpUtil.jsonEscape(created.getGuestName()),
            HttpUtil.jsonEscape(created.getAddress()),
            HttpUtil.jsonEscape(created.getContactNo()),
            created.getRoomTypeId(),
            created.getCheckIn().toString(),
            created.getCheckOut().toString()
        );

        HttpUtil.sendJson(exchange, 200, json);
    }

    private void handleGet(HttpExchange exchange, String reservationNo) throws Exception {
        Reservation r = reservationService.get(reservationNo);
        if (r == null) { HttpUtil.sendJson(exchange, 404, "{\"error\":\"Reservation not found\"}"); return; }

        String json = String.format(
            "{\"reservationNo\":\"%s\",\"guestName\":\"%s\",\"address\":\"%s\",\"contactNo\":\"%s\",\"roomTypeId\":%d,\"checkIn\":\"%s\",\"checkOut\":\"%s\"}",
            HttpUtil.jsonEscape(r.getReservationNo()),
            HttpUtil.jsonEscape(r.getGuestName()),
            HttpUtil.jsonEscape(r.getAddress()),
            HttpUtil.jsonEscape(r.getContactNo()),
            r.getRoomTypeId(),
            r.getCheckIn().toString(),
            r.getCheckOut().toString()
        );
        HttpUtil.sendJson(exchange, 200, json);
    }

    private void handleBill(HttpExchange exchange, String reservationNo) throws Exception {
        Reservation r = reservationService.get(reservationNo);
        if (r == null) { HttpUtil.sendJson(exchange, 404, "{\"error\":\"Reservation not found\"}"); return; }

        long nights = Validation.nights(r.getCheckIn(), r.getCheckOut());
        RoomType rt = billService.getRoomType(r.getRoomTypeId());
        double total = billService.calculateTotal(r.getRoomTypeId(), nights);

        String json = String.format(
            "{\"reservationNo\":\"%s\",\"roomType\":\"%s\",\"ratePerNight\":%.2f,\"nights\":%d,\"total\":%.2f}",
            HttpUtil.jsonEscape(r.getReservationNo()),
            HttpUtil.jsonEscape(rt.getTypeName()),
            rt.getRatePerNight(),
            nights,
            total
        );
        HttpUtil.sendJson(exchange, 200, json);
    }

    // ✅ NEW: Staff report - list all reservations (admin only)
    private void handleListAll(HttpExchange exchange) throws Exception {
        String role = exchange.getRequestHeaders().getFirst("X-Role");
        if (role == null || !role.equalsIgnoreCase("STAFF")) {
            HttpUtil.sendJson(exchange, 403, "{\"error\":\"Forbidden (STAFF only)\"}");
            return;
        }

        List<Reservation> list = reservationService.listAll();

        StringBuilder sb = new StringBuilder();
        sb.append("{\"success\":true,\"reservations\":[");
        for (int i = 0; i < list.size(); i++) {
            Reservation r = list.get(i);
            sb.append(String.format(
                "{\"reservationNo\":\"%s\",\"guestName\":\"%s\",\"contactNo\":\"%s\",\"roomTypeId\":%d,\"checkIn\":\"%s\",\"checkOut\":\"%s\"}",
                HttpUtil.jsonEscape(r.getReservationNo()),
                HttpUtil.jsonEscape(r.getGuestName()),
                HttpUtil.jsonEscape(r.getContactNo()),
                r.getRoomTypeId(),
                r.getCheckIn().toString(),
                r.getCheckOut().toString()
            ));
            if (i < list.size() - 1) sb.append(",");
        }
        sb.append("]}");

        HttpUtil.sendJson(exchange, 200, sb.toString());
    }
}