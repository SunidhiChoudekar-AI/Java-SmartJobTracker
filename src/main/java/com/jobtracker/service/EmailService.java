package com.jobtracker.service;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

public class EmailService {

    private static final int MAX_ATTEMPTS = 2;

    private final String username;
    private final String appPassword;
    private final Session session;

    public EmailService() {
        this.username = clean(System.getenv("GMAIL_USERNAME"));
        this.appPassword = normalizeAppPassword(System.getenv("GMAIL_APP_PASSWORD"));

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");

        this.session = Session.getInstance(props, new jakarta.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, appPassword);
            }
        });
    }

    public void sendEmail(String to, String subject, String body) throws MessagingException {
        if (username == null || username.isBlank() || appPassword == null || appPassword.isBlank()) {
            System.out.println("[EMAIL] Missing GMAIL_USERNAME or GMAIL_APP_PASSWORD environment variable.");
            return;
        }
        if (!username.contains("@")) {
            System.out.println("[EMAIL] Invalid GMAIL_USERNAME. Use the full Gmail address, for example user@gmail.com.");
            return;
        }
        if (appPassword.length() != 16) {
            System.out.println("[EMAIL] Gmail App Password should be 16 characters after removing spaces. Current length: " + appPassword.length());
        }

        MessagingException lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                Message message = new MimeMessage(session);
                message.setFrom(new InternetAddress(username));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
                message.setSubject(subject);
                message.setText(body);

                Transport.send(message);
                return;
            } catch (MessagingException e) {
                lastError = e;
                System.out.println("[EMAIL] Failed to send email to " + to + " (attempt " + attempt + "): " + e.getMessage());
            }
        }

        throw lastError;
    }

    private String clean(String value) {
        if (value == null) return null;
        return value.trim();
    }

    private String normalizeAppPassword(String value) {
        if (value == null) return null;
        return value.trim().replace(" ", "");
    }
}
