package com.jobtracker.controller;

import com.jobtracker.dao.ScrapedJobDAO;
import com.jobtracker.model.ScrapedJob;
import com.jobtracker.scraper.JobScraper;
import com.jobtracker.util.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

public class JobScraperController extends BaseHandler implements HttpHandler {

    private final ScrapedJobDAO scrapedJobDAO = new ScrapedJobDAO();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Track active scraping tasks per user
    private final Map<Integer, Future<?>> activeTasks = new ConcurrentHashMap<>();
    private final Map<Integer, String>    taskStatus  = new ConcurrentHashMap<>();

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
            if (path.endsWith("/scraper/start") && "POST".equals(method)) {
                startScraping(exchange, userId);
            } else if (path.endsWith("/scraper/status") && "GET".equals(method)) {
                getStatus(exchange, userId);
            } else if (path.endsWith("/scraper/results") && "GET".equals(method)) {
                getResults(exchange, userId);
            } else if (path.endsWith("/scraper/clear") && "DELETE".equals(method)) {
                clearResults(exchange, userId);
            } else {
                sendJson(exchange, 404, JsonUtil.error("Not found"));
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, JsonUtil.error("Server error: " + e.getMessage()));
        }
    }

    private void startScraping(HttpExchange exchange, int userId) throws IOException {
        // Check if already running
        Future<?> existing = activeTasks.get(userId);
        if (existing != null && !existing.isDone()) {
            sendJson(exchange, 409, JsonUtil.error("Scraping already in progress"));
            return;
        }

        taskStatus.put(userId, "running");

        Future<?> task = executor.submit(() -> {
            try {
                JobScraper scraper = new JobScraper(userId);
                List<ScrapedJob> jobs = scraper.scrape();
                taskStatus.put(userId, "done:" + jobs.size());
            } catch (Exception e) {
                taskStatus.put(userId, "error:" + e.getMessage());
            }
        });

        activeTasks.put(userId, task);
        sendJson(exchange, 202, JsonUtil.success("Scraping started"));
    }

    private void getStatus(HttpExchange exchange, int userId) throws IOException {
        String status = taskStatus.getOrDefault(userId, "idle");
        Map<String, Object> resp = new LinkedHashMap<>();

        if (status.startsWith("done:")) {
            resp.put("status", "done");
            resp.put("count", Integer.parseInt(status.substring(5)));
        } else if (status.startsWith("error:")) {
            resp.put("status", "error");
            resp.put("message", status.substring(6));
        } else {
            resp.put("status", status); // "idle" or "running"
        }
        sendJson(exchange, 200, JsonUtil.toJson(resp));
    }

    private void getResults(HttpExchange exchange, int userId) throws Exception {
        List<ScrapedJob> jobs = scrapedJobDAO.findByUser(userId);
        List<Map<String, Object>> list = new ArrayList<>();
        for (ScrapedJob j : jobs) list.add(jobToMap(j));
        sendJson(exchange, 200, JsonUtil.toJsonArray(list));
    }

    private void clearResults(HttpExchange exchange, int userId) throws Exception {
        scrapedJobDAO.deleteForUser(userId);
        taskStatus.put(userId, "idle");
        sendJson(exchange, 200, JsonUtil.success("Cleared"));
    }

    private Map<String, Object> jobToMap(ScrapedJob j) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",          j.getId());
        m.put("title",       j.getTitle());
        m.put("company",     j.getCompany());
        m.put("location",    j.getLocation());
        m.put("description", j.getDescription());
        m.put("jobUrl",      j.getJobUrl());
        m.put("source",      j.getSource());
        m.put("salary",      j.getSalary());
        m.put("scrapedAt",   j.getScrapedAt());
        return m;
    }
}
