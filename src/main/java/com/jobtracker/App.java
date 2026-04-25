package com.jobtracker;

import com.jobtracker.controller.ApplicationController;
import com.jobtracker.controller.AuthController;
import com.jobtracker.controller.JobScraperController;
import com.jobtracker.controller.ProfileController;
import com.jobtracker.dao.ApplicationDAO;
import com.jobtracker.dao.DatabaseManager;
import com.jobtracker.dao.UserDAO;
import com.jobtracker.model.Application;
import com.jobtracker.model.User;
import com.jobtracker.service.EmailService;
import com.sun.net.httpserver.HttpServer;
import io.github.bonigarcia.wdm.WebDriverManager;
import jakarta.mail.MessagingException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class App {
    private static final int DEFAULT_PORT = 8080;
    private static final int DEADLINE_REMINDER_DAYS = 3;
    private static final Set<String> deadlineEmailsSentToday = ConcurrentHashMap.newKeySet();

    private static final ApplicationDAO applicationDAO = new ApplicationDAO();
    private static final UserDAO userDAO = new UserDAO();
    private static final EmailService emailService = new EmailService();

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
        server.createContext("/api/auth/verify-otp", authCtrl);
        server.createContext("/api/auth/logout", authCtrl);
        server.createContext("/api/applications", appCtrl);
        server.createContext("/api/profile", profileCtrl);
        server.createContext("/api/scraper/start", scraperCtrl);
        server.createContext("/api/scraper/status", scraperCtrl);
        server.createContext("/api/scraper/results", scraperCtrl);
        server.createContext("/api/scraper/clear", scraperCtrl);
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(Executors.newFixedThreadPool(10));
        startDeadlineReminderScheduler();
        server.start();

        System.out.println("=================================================");
        System.out.println("  Smart Job Tracker - Server Started!");
        System.out.println("  Open in browser: http://localhost:" + port);
        System.out.println("=================================================");
    }

    private static void startDeadlineReminderScheduler() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(App::checkDeadlinesAndNotify, 0, 24, TimeUnit.HOURS);
    }

    private static void checkDeadlinesAndNotify() {
        try {
            deadlineEmailsSentToday.clear();
            List<User> users = userDAO.findAll();
            for (User user : users) {
                List<Application> applications = applicationDAO.getApplicationsWithUpcomingDeadlines(
                        user.getId(), DEADLINE_REMINDER_DAYS);

                for (Application application : applications) {
                    String notificationKey = LocalDate.now() + ":" + user.getId() + ":" + application.getId();
                    if (!deadlineEmailsSentToday.add(notificationKey)) continue;

                    String body = """
                        Hello %s,

                        This is a reminder that your application for %s at %s is due on %s.

                        Please take necessary action.

                        Regards,
                        Smart Job Tracker
                        """.formatted(user.getName(), application.getRole(), application.getCompany(), application.getDeadline());

                    try {
                        emailService.sendEmail(user.getEmail(), "Reminder: Upcoming Job Application Deadline", body);
                    } catch (MessagingException e) {
                        System.out.println("[EMAIL] Deadline reminder failed for " + user.getEmail() + ": " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("[EMAIL] Deadline reminder scheduler error: " + e.getMessage());
        }
    }

    private static int resolvePort() {
        int startPort = DEFAULT_PORT;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            try {
                startPort = Integer.parseInt(envPort.trim());
            } catch (NumberFormatException e) {
                System.out.println("[WARN] Invalid PORT value '" + envPort + "'. Falling back to " + DEFAULT_PORT + ".");
            }
        }

        // Attempt to find an available port starting from the configured/preferred port.
        for (int port = startPort; port < startPort + 100; port++) {
            try (java.net.ServerSocket socket = new java.net.ServerSocket(port)) {
                if (port != startPort) {
                    System.out.println("[WARN] Port " + startPort + " is in use. Using port " + port + " instead.");
                }
                return port;
            } catch (IOException ignored) {
                // Port is in use, try the next one
            }
        }

        throw new IllegalStateException("No available port found between " + startPort + " and " + (startPort + 99) + ".");
    }
}
