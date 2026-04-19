package com.jobtracker.scraper;

import com.jobtracker.model.ScrapedJob;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

/**
 * FINAL Adzuna Scraper (DOM-aligned + loc-based URL)
 */
public class AdzunaJobScraper {

    private static final String BASE_URL = "https://www.adzuna.in/search";
    private static final String DEFAULT_LOC_ID = "124345"; // Yerwada / Pune region

    private static final int MAX_PAGES = 3;
    private static final int MAX_JOBS = 15;
    private static final int WAIT_TIME = 15;

    public List<ScrapedJob> scrape(WebDriver driver, List<String> keywords, String location) {

        List<ScrapedJob> jobs = new ArrayList<>();
        Set<String> seenUrls = new HashSet<>();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(WAIT_TIME));

        for (String keyword : keywords) {
            if (jobs.size() >= MAX_JOBS)
                break;

            for (int page = 1; page <= MAX_PAGES && jobs.size() < MAX_JOBS; page++) {

                try {
                    String url = buildUrl(keyword, page);
                    System.out.println("[Adzuna] Fetching: " + url);

                    driver.get(url);

                    // Smart wait
                    try {
                        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));
                    } catch (Exception ignored) {
                    }

                    dismissCookies(driver);
                    scrollToBottom(driver);

                    List<WebElement> cards = driver.findElements(By.cssSelector("article.a"));

                    if (cards.isEmpty()) {
                        System.out.println("[Adzuna] No jobs found on page " + page + ". Stopping.");
                        break;
                    }

                    for (WebElement card : cards) {
                        if (jobs.size() >= MAX_JOBS)
                            break;

                        ScrapedJob job = parseJobCard(card);

                        if (job != null && !seenUrls.contains(job.getJobUrl())) {
                            jobs.add(job);
                            seenUrls.add(job.getJobUrl());
                        }
                    }

                } catch (Exception e) {
                    System.out.println("[Adzuna ERROR] " + e.getMessage());
                    break;
                }
            }
        }

        System.out.println("[Adzuna] Total jobs scraped: " + jobs.size());
        return jobs;
    }

    /**
     * Build URL using new loc parameter
     */
    private String buildUrl(String keyword, int page) {
        try {
            String encodedKeyword = URLEncoder.encode(keyword, StandardCharsets.UTF_8);

            return String.format(
                    "%s?q=%s&loc=%s&p=%d",
                    BASE_URL,
                    encodedKeyword,
                    DEFAULT_LOC_ID,
                    page);

        } catch (Exception e) {
            throw new RuntimeException("URL build failed", e);
        }
    }

    /**
     * Parse job card using REAL DOM structure
     */
    private ScrapedJob parseJobCard(WebElement card) {
        try {
            ScrapedJob job = new ScrapedJob();
            job.setSource("Adzuna");

            // 🔹 Job ID (advanced use)
            String jobId = card.getAttribute("data-aid");

            // 🔹 Title + URL
            WebElement link = card.findElement(By.cssSelector("h2 a"));
            job.setTitle(link.getText().trim());
            job.setJobUrl(link.getAttribute("href"));

            // 🔹 Company
            job.setCompany(getText(card, ".ui-company"));

            // 🔹 Location
            job.setLocation(getText(card, ".ui-location"));

            // 🔹 Salary (optional)
            job.setSalary(getText(card, ".ui-salary"));

            // 🔹 Description
            job.setDescription(getText(card, ".max-snippet-height"));

            // Validate
            if (job.getTitle() == null || job.getTitle().isEmpty()) {
                return null;
            }

            return job;

        } catch (Exception e) {
            return null;
        }
    }

    // ---------- Utility Methods ----------

    private String getText(WebElement parent, String selector) {
        try {
            WebElement el = parent.findElement(By.cssSelector(selector));
            String text = el.getText();
            return (text != null && !text.trim().isEmpty()) ? text.trim() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void dismissCookies(WebDriver driver) {
        try {
            WebElement btn = driver.findElement(
                    By.cssSelector("#onetrust-accept-btn-handler, button[id*='accept']"));
            btn.click();
            Thread.sleep(500);
        } catch (Exception ignored) {
        }
    }

    private void scrollToBottom(WebDriver driver) {
        try {
            ((JavascriptExecutor) driver)
                    .executeScript("window.scrollTo(0, document.body.scrollHeight);");
            Thread.sleep(1000);
        } catch (Exception ignored) {
        }
    }
}