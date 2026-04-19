package com.jobtracker.controller;

import com.jobtracker.dao.UserDAO;
import com.jobtracker.model.User;
import com.jobtracker.util.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class AuthController extends BaseHandler implements HttpHandler {

    private final UserDAO userDAO = new UserDAO();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path   = exchange.getRequestURI().getPath();

        if ("OPTIONS".equals(method)) { handleOptions(exchange); return; }

        try {
            if (path.endsWith("/register") && "POST".equals(method)) {
                doRegister(exchange);
            } else if (path.endsWith("/login") && "POST".equals(method)) {
                doLogin(exchange);
            } else if (path.endsWith("/logout") && "POST".equals(method)) {
                doLogout(exchange);
            } else {
                sendJson(exchange, 404, JsonUtil.error("Not found"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, JsonUtil.error("Server error: " + e.getMessage()));
        }
    }

    private void doRegister(HttpExchange exchange) throws Exception {
        String body = readBody(exchange);
        Map<String, String> data = JsonUtil.parseSimple(body);

        String name  = data.get("name");
        String email = data.get("email");
        String pass  = data.get("password");

        if (name == null || email == null || pass == null || name.isBlank() || email.isBlank() || pass.isBlank()) {
            sendJson(exchange, 400, JsonUtil.error("Name, email and password are required"));
            return;
        }
        if (pass.length() < 6) {
            sendJson(exchange, 400, JsonUtil.error("Password must be at least 6 characters"));
            return;
        }
        if (userDAO.emailExists(email)) {
            sendJson(exchange, 409, JsonUtil.error("Email already registered"));
            return;
        }

        User user = userDAO.create(name, email, PasswordUtil.hash(pass));
        String token = SessionManager.getInstance().createSession(user.getId());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", true);
        resp.put("token", token);
        resp.put("user", buildUserMap(user));
        sendJson(exchange, 201, JsonUtil.toJson(resp));
    }

    private void doLogin(HttpExchange exchange) throws Exception {
        String body = readBody(exchange);
        Map<String, String> data = JsonUtil.parseSimple(body);

        String email = data.get("email");
        String pass  = data.get("password");

        if (email == null || pass == null) {
            sendJson(exchange, 400, JsonUtil.error("Email and password required"));
            return;
        }

        User user = userDAO.findByEmail(email);
        if (user == null || !PasswordUtil.verify(pass, user.getPassword())) {
            sendJson(exchange, 401, JsonUtil.error("Invalid credentials"));
            return;
        }

        String token = SessionManager.getInstance().createSession(user.getId());
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", true);
        resp.put("token", token);
        resp.put("user", buildUserMap(user));
        sendJson(exchange, 200, JsonUtil.toJson(resp));
    }

    private void doLogout(HttpExchange exchange) throws Exception {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        SessionManager.getInstance().invalidate(auth);
        sendJson(exchange, 200, JsonUtil.success("Logged out"));
    }

    private Map<String, Object> buildUserMap(User user) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",    user.getId());
        m.put("name",  user.getName());
        m.put("email", user.getEmail());
        return m;
    }
}
