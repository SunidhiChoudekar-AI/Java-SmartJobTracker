package com.jobtracker.controller;

import com.jobtracker.dao.ProfileDAO;
import com.jobtracker.dao.UserDAO;
import com.jobtracker.model.User;
import com.jobtracker.model.UserProfile;
import com.jobtracker.util.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.*;

public class ProfileController extends BaseHandler implements HttpHandler {

    private final ProfileDAO profileDAO = new ProfileDAO();
    private final UserDAO    userDAO    = new UserDAO();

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
            switch (method) {
                case "GET" -> getProfile(exchange, userId);
                case "PUT" -> updateProfile(exchange, userId);
                default    -> sendJson(exchange, 405, JsonUtil.error("Method not allowed"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, JsonUtil.error("Server error: " + e.getMessage()));
        }
    }

    private void getProfile(HttpExchange exchange, int userId) throws Exception {
        User user = userDAO.findById(userId);
        UserProfile profile = profileDAO.findByUserId(userId);

        Map<String, Object> resp = new LinkedHashMap<>();
        if (user != null) {
            resp.put("name",  user.getName());
            resp.put("email", user.getEmail());
        }
        if (profile != null) {
            resp.put("experienceLevel",    profile.getExperienceLevel());
            resp.put("skills",             profile.getSkills());
            resp.put("preferredRoles",     profile.getPreferredRoles());
            resp.put("preferredLocations", profile.getPreferredLocations());
        } else {
            resp.put("experienceLevel",    "Fresher");
            resp.put("skills",             "");
            resp.put("preferredRoles",     "");
            resp.put("preferredLocations", "");
        }
        sendJson(exchange, 200, JsonUtil.toJson(resp));
    }

    private void updateProfile(HttpExchange exchange, int userId) throws Exception {
        String body = readBody(exchange);
        Map<String, String> data = JsonUtil.parseSimple(body);

        UserProfile profile = new UserProfile();
        profile.setUserId(userId);
        profile.setExperienceLevel(data.getOrDefault("experienceLevel", "Fresher"));
        profile.setSkills(data.getOrDefault("skills", ""));
        profile.setPreferredRoles(data.getOrDefault("preferredRoles", ""));
        profile.setPreferredLocations(data.getOrDefault("preferredLocations", ""));

        profileDAO.save(profile);
        sendJson(exchange, 200, JsonUtil.success("Profile updated"));
    }
}
