package com.jobtracker.controller;

import com.jobtracker.dao.ApplicationDAO;
import com.jobtracker.model.Application;
import com.jobtracker.util.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.*;

public class ApplicationController extends BaseHandler implements HttpHandler {

    private final ApplicationDAO appDAO = new ApplicationDAO();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        if ("OPTIONS".equals(method)) { handleOptions(exchange); return; }

        Integer userId = getAuthUserId(exchange);
        if (userId == null) {
            sendJson(exchange, 401, JsonUtil.error("Unauthorized"));
            return;
        }

        try {
            String path = exchange.getRequestURI().getPath();
            // /api/applications/{id}/status  -> PATCH status
            // /api/applications/{id}          -> GET/PUT/DELETE
            // /api/applications               -> GET/POST

            if (path.matches(".*/applications/\\d+/status")) {
                if ("PATCH".equals(method) || "PUT".equals(method)) patchStatus(exchange, userId);
                else sendJson(exchange, 405, JsonUtil.error("Method not allowed"));
            } else if (path.matches(".*/applications/\\d+")) {
                int id = getPathId(exchange);
                switch (method) {
                    case "GET"    -> getOne(exchange, userId, id);
                    case "PUT"    -> update(exchange, userId, id);
                    case "DELETE" -> delete(exchange, userId, id);
                    default       -> sendJson(exchange, 405, JsonUtil.error("Method not allowed"));
                }
            } else {
                switch (method) {
                    case "GET"  -> getAll(exchange, userId);
                    case "POST" -> create(exchange, userId);
                    default     -> sendJson(exchange, 405, JsonUtil.error("Method not allowed"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, JsonUtil.error("Server error: " + e.getMessage()));
        }
    }

    private void getAll(HttpExchange exchange, int userId) throws Exception {
        List<Application> apps = appDAO.findByUser(userId);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Application a : apps) list.add(appToMap(a));
        sendJson(exchange, 200, JsonUtil.toJsonArray(list));
    }

    private void getOne(HttpExchange exchange, int userId, int id) throws Exception {
        Application a = appDAO.findById(id, userId);
        if (a == null) { sendJson(exchange, 404, JsonUtil.error("Not found")); return; }
        sendJson(exchange, 200, JsonUtil.toJson(appToMap(a)));
    }

    private void create(HttpExchange exchange, int userId) throws Exception {
        String body = readBody(exchange);
        Map<String, String> data = JsonUtil.parseSimple(body);
        Application app = mapToApp(data, userId);
        if (app.getCompany() == null || app.getCompany().isBlank()) {
            sendJson(exchange, 400, JsonUtil.error("Company is required")); return;
        }
        if (app.getRole() == null || app.getRole().isBlank()) {
            sendJson(exchange, 400, JsonUtil.error("Role is required")); return;
        }
        Application created = appDAO.create(app);
        sendJson(exchange, 201, JsonUtil.toJson(appToMap(created)));
    }

    private void update(HttpExchange exchange, int userId, int id) throws Exception {
        String body = readBody(exchange);
        Map<String, String> data = JsonUtil.parseSimple(body);
        Application app = mapToApp(data, userId);
        app.setId(id);
        Application updated = appDAO.update(app);
        if (updated == null) { sendJson(exchange, 404, JsonUtil.error("Not found")); return; }
        sendJson(exchange, 200, JsonUtil.toJson(appToMap(updated)));
    }

    private void delete(HttpExchange exchange, int userId, int id) throws Exception {
        boolean deleted = appDAO.delete(id, userId);
        if (!deleted) { sendJson(exchange, 404, JsonUtil.error("Not found")); return; }
        sendJson(exchange, 200, JsonUtil.success("Deleted"));
    }

    private void patchStatus(HttpExchange exchange, int userId) throws Exception {
        String path = exchange.getRequestURI().getPath();
        String[] parts = path.split("/");
        int id = Integer.parseInt(parts[parts.length - 2]);
        String body = readBody(exchange);
        Map<String, String> data = JsonUtil.parseSimple(body);
        String status = data.get("status");
        if (status == null || status.isBlank()) {
            sendJson(exchange, 400, JsonUtil.error("Status required")); return;
        }
        boolean ok = appDAO.updateStatus(id, userId, status);
        if (!ok) { sendJson(exchange, 404, JsonUtil.error("Not found")); return; }
        sendJson(exchange, 200, JsonUtil.success("Status updated"));
    }

    private Application mapToApp(Map<String, String> data, int userId) {
        Application a = new Application();
        a.setUserId(userId);
        a.setCompany(data.getOrDefault("company", ""));
        a.setRole(data.getOrDefault("role", ""));
        a.setType(data.getOrDefault("type", "Internship"));
        a.setStatus(data.getOrDefault("status", "Applied"));
        a.setAppliedDate(data.getOrDefault("applied", data.getOrDefault("appliedDate", "")));
        a.setDeadline(data.getOrDefault("deadline", ""));
        a.setNotes(data.getOrDefault("notes", ""));
        a.setJobUrl(data.getOrDefault("jobUrl", ""));
        a.setLocation(data.getOrDefault("location", ""));
        return a;
    }

    private Map<String, Object> appToMap(Application a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",          a.getId());
        m.put("userId",      a.getUserId());
        m.put("company",     a.getCompany());
        m.put("role",        a.getRole());
        m.put("type",        a.getType());
        m.put("status",      a.getStatus());
        m.put("applied",     a.getAppliedDate());
        m.put("deadline",    a.getDeadline());
        m.put("notes",       a.getNotes());
        m.put("jobUrl",      a.getJobUrl());
        m.put("location",    a.getLocation());
        m.put("createdAt",   a.getCreatedAt());
        m.put("updatedAt",   a.getUpdatedAt());
        return m;
    }
}
