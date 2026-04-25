package com.jobtracker.controller;

import com.jobtracker.dao.UserDAO;
import com.jobtracker.model.User;
import com.jobtracker.service.EmailService;
import com.jobtracker.util.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AuthController extends BaseHandler implements HttpHandler {

    private static final long OTP_EXPIRY_MILLIS = 5 * 60 * 1000;
    private static final long OTP_RESEND_COOLDOWN_MILLIS = 30 * 1000;
    private static final int MAX_OTP_ATTEMPTS = 3;

    private final UserDAO userDAO = new UserDAO();
    private final EmailService emailService = new EmailService();
    private final Map<String, String> otpStore = new ConcurrentHashMap<>();
    private final Map<String, Long> otpExpiry = new ConcurrentHashMap<>();
    private final Map<String, Integer> otpAttempts = new ConcurrentHashMap<>();
    private final Map<String, Long> otpLastSent = new ConcurrentHashMap<>();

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
            } else if (path.endsWith("/verify-otp") && "POST".equals(method)) {
                verifyOtp(exchange);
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

        String email = data.get("email") == null ? null : data.get("email").trim();
        String pass  = data.get("password");

        if (email == null || pass == null || email.isBlank() || pass.isBlank()) {
            sendJson(exchange, 400, JsonUtil.error("Email and password required"));
            return;
        }

        User user = userDAO.findByEmail(email);
        if (user == null || !PasswordUtil.verify(pass, user.getPassword())) {
            sendJson(exchange, 401, JsonUtil.error("Invalid credentials"));
            return;
        }

        String otpKey = email.toLowerCase();
        long now = System.currentTimeMillis();
        Long lastSent = otpLastSent.get(otpKey);
        if (lastSent != null && now - lastSent < OTP_RESEND_COOLDOWN_MILLIS) {
            sendJson(exchange, 429, JsonUtil.error("OTP already sent. Please wait before requesting another OTP"));
            return;
        }

        String otp = OtpUtil.generateOTP();
        otpStore.put(otpKey, otp);
        otpExpiry.put(otpKey, now + OTP_EXPIRY_MILLIS);
        otpAttempts.put(otpKey, 0);
        otpLastSent.put(otpKey, now);

        String emailBody = """
                Hello,

                Your OTP for login is: %s

                This OTP will expire in 5 minutes.

                Do not share this code.
                """.formatted(otp);

        try {
            emailService.sendEmail(user.getEmail(), "Your OTP Code", emailBody);
        } catch (Exception e) {
            System.out.println("[OTP] Failed to send OTP to " + user.getEmail() + ": " + e.getMessage());
            clearOtp(otpKey);
            sendJson(exchange, 500, JsonUtil.error("Failed to send OTP"));
            return;
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("message", "OTP sent");
        resp.put("requiresOtp", true);
        sendJson(exchange, 200, JsonUtil.toJson(resp));
    }

    private void verifyOtp(HttpExchange exchange) throws Exception {
        String body = readBody(exchange);
        Map<String, String> data = JsonUtil.parseSimple(body);

        String email = data.get("email") == null ? null : data.get("email").trim();
        String otp = data.get("otp") == null ? null : data.get("otp").trim();

        if (email == null || otp == null || email.isBlank() || otp.isBlank()) {
            sendJson(exchange, 400, JsonUtil.error("Email and OTP required"));
            return;
        }

        String otpKey = email.toLowerCase();
        String storedOtp = otpStore.get(otpKey);
        Long expiry = otpExpiry.get(otpKey);

        if (storedOtp == null || expiry == null) {
            sendJson(exchange, 400, JsonUtil.error("Invalid OTP"));
            return;
        }

        if (System.currentTimeMillis() > expiry) {
            clearOtp(otpKey);
            sendJson(exchange, 400, JsonUtil.error("OTP expired"));
            return;
        }

        if (!storedOtp.equals(otp)) {
            int attempts = otpAttempts.merge(otpKey, 1, Integer::sum);
            if (attempts >= MAX_OTP_ATTEMPTS) {
                clearOtp(otpKey);
                sendJson(exchange, 400, JsonUtil.error("Invalid OTP"));
                return;
            }
            sendJson(exchange, 400, JsonUtil.error("Invalid OTP"));
            return;
        }

        User user = userDAO.findByEmail(email);
        if (user == null) {
            clearOtp(otpKey);
            sendJson(exchange, 401, JsonUtil.error("Invalid OTP"));
            return;
        }

        String token = SessionManager.getInstance().createSession(user.getId());
        clearOtp(otpKey);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", true);
        resp.put("token", token);
        resp.put("message", "Login successful");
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

    private void clearOtp(String otpKey) {
        otpStore.remove(otpKey);
        otpExpiry.remove(otpKey);
        otpAttempts.remove(otpKey);
        otpLastSent.remove(otpKey);
    }
}
