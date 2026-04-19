package com.jobtracker;

import com.jobtracker.controller.ApplicationController;
import com.jobtracker.controller.AuthController;
import com.jobtracker.controller.JobScraperController;
import com.jobtracker.controller.ProfileController;
import com.jobtracker.dao.DatabaseManager;
import com.sun.net.httpserver.HttpServer;
import io.github.bonigarcia.wdm.WebDriverManager;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class App {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws IOException {
        // Initialize database
        DatabaseManager.getInstance().initialize();

        // Auto-setup ChromeDriver (no manual install needed)
        try {
            WebDriverManager.chromedriver().setup();
            System.out.println("[WDM] ChromeDriver configured successfully.");
        } catch (Exception e) {
            System.out.println("[WDM] Warning: Could not auto-configure ChromeDriver: " + e.getMessage());
            System.out.println("[WDM] Job scraping may not work. Ensure Chrome + ChromeDriver are installed.");
        }

        int port = resolvePort();

        // Create HTTP server on configured port
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Register routes
        AuthController authCtrl = new AuthController();
        ApplicationController appCtrl = new ApplicationController();
        ProfileController profileCtrl = new ProfileController();
        JobScraperController scraperCtrl = new JobScraperController();

        server.createContext("/api/auth/register", authCtrl);
        server.createContext("/api/auth/login", authCtrl);
        server.createContext("/api/auth/logout", authCtrl);
        server.createContext("/api/applications", appCtrl);
        server.createContext("/api/profile", profileCtrl);
        server.createContext("/api/scraper/start", scraperCtrl);
        server.createContext("/api/scraper/status", scraperCtrl);
        server.createContext("/api/scraper/results", scraperCtrl);
        server.createContext("/api/scraper/clear", scraperCtrl);
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        System.out.println("=================================================");
        System.out.println("  Smart Job Tracker - Server Started!");
        System.out.println("  Open in browser: http://localhost:" + port);
        System.out.println("=================================================");
    }

    private static int resolvePort() {
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            try {
                return Integer.parseInt(envPort.trim());
            } catch (NumberFormatException e) {
                System.out.println("[WARN] Invalid PORT value '" + envPort + "'. Falling back to " + DEFAULT_PORT + ".");
            }
        }

        // Attempt to find an available port starting from DEFAULT_PORT
        for (int port = DEFAULT_PORT; port < DEFAULT_PORT + 100; port++) {
            try (java.net.ServerSocket socket = new java.net.ServerSocket(port)) {
                return port;
            } catch (IOException ignored) {
                // Port is in use, try the next one
            }
        }
        return DEFAULT_PORT;
    }
}
