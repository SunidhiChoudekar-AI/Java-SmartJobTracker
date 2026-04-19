package com.jobtracker.scraper;

import com.jobtracker.dao.ApplicationDAO;
import com.jobtracker.dao.ProfileDAO;
import com.jobtracker.dao.ScrapedJobDAO;
import com.jobtracker.model.Application;
import com.jobtracker.model.ScrapedJob;
import com.jobtracker.model.UserProfile;
import com.jobtracker.scraper.AdzunaJobScraper;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.time.Duration;
import java.util.*;
import java.util.logging.Logger;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class JobScraper {

    private static final Logger logger = Logger.getLogger(JobScraper.class.getName());

    private final int userId;
    private final ApplicationDAO appDAO = new ApplicationDAO();
    private final ProfileDAO profDAO = new ProfileDAO();
    private final ScrapedJobDAO jobDAO = new ScrapedJobDAO();

    public JobScraper(int userId) {
        this.userId = userId;
    }

    /**
     * Main scraping entry point.
     * Reads user's past applications and profile to build smart search keywords,
     * then scrapes Internshala and TimesJobs.
     */
    public List<ScrapedJob> scrape() throws Exception {
        List<ScrapedJob> results = new ArrayList<>();

        // Build context from existing applications + profile
        List<String> keywords = buildKeywords();
        String location = getPreferredLocation();
        boolean isFresher = isFresher();

        logger.info("[Scraper] Starting for userId=" + userId +
                " | keywords=" + keywords + " | fresher=" + isFresher);

        // Clear previous results
        jobDAO.deleteForUser(userId);

        ChromeOptions opts = buildChromeOptions();
        WebDriver driver = null;

        try {
            driver = new ChromeDriver(opts);
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(8));
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));

            // --- Scrape Internshala ---
            // List<ScrapedJob> internshalaJobs = scrapeInternshala(driver, keywords, isFresher);
            // results.addAll(internshalaJobs);

            // // --- Scrape TimesJobs ---
            // List<ScrapedJob> timesJobs = scrapeTimesJobs(driver, keywords, location);
            // results.addAll(timesJobs);

            // --- Scrape Adzuna ---
            List<ScrapedJob> adzunaJobs = scrapeAdzuna(driver, keywords, location);
            results.addAll(adzunaJobs);

        } finally {
            if (driver != null) {
                try {
                    driver.quit();
                } catch (Exception ignored) {
                }
            }
        }

        // Save to DB
        for (ScrapedJob job : results) {
            job.setUserId(userId);
            jobDAO.save(job);
        }

        logger.info("[Scraper] Done. Found " + results.size() + " jobs.");
        return results;
    }

    // ─── INTERNSHALA ────────────────────────────────────────────────
    private List<ScrapedJob> scrapeInternshala(WebDriver driver, List<String> keywords, boolean fresher) {
        List<ScrapedJob> jobs = new ArrayList<>();
        try {
            String query = String.join("%20", keywords.subList(0, Math.min(3, keywords.size())));
            String url = "https://internshala.com/internships/keywords-" + query;
            if (!fresher)
                url = "https://internshala.com/jobs/keywords-" + query;

            safeGet(driver, url);
            Thread.sleep(3000);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

            // Accept cookie banner if present
            try {
                WebElement cookieBtn = driver.findElement(By.id("close_popup"));
                cookieBtn.click();
                Thread.sleep(500);
            } catch (Exception ignored) {
            }

            List<WebElement> cards;
            try {
                wait.until(ExpectedConditions.or(
                        ExpectedConditions.presenceOfElementLocated(By.cssSelector(".individual_internship")),
                        ExpectedConditions.presenceOfElementLocated(By.tagName("body"))));
                cards = driver.findElements(By.cssSelector(".individual_internship"));
            } catch (Exception e) {
                logger.warning("[Scraper] Internshala: no cards found - " + e.getMessage());
                return jobs;
            }

            int count = 0;
            for (WebElement card : cards) {
                if (count >= 15)
                    break;
                try {
                    ScrapedJob job = new ScrapedJob();
                    job.setSource("Internshala");

                    safeSet(job, "title", card, ".profile");
                    safeSet(job, "company", card, ".company_name");
                    safeSet(job, "location", card, ".location_link, .locations_strip");
                    safeSet(job, "salary", card, ".stipend");

                    // Job URL
                    try {
                        WebElement link = card.findElement(By.cssSelector("a.view_detail_button"));
                        String href = link.getAttribute("href");
                        job.setJobUrl(href != null ? href : "https://internshala.com");
                    } catch (Exception e) {
                        try {
                            WebElement link = card.findElement(By.cssSelector("h3.heading a, .profile a"));
                            job.setJobUrl(link.getAttribute("href"));
                        } catch (Exception e2) {
                            job.setJobUrl("https://internshala.com");
                        }
                    }

                    // Description from card
                    try {
                        WebElement desc = card
                                .findElement(By.cssSelector(".internship_other_details_container, .other_detail_item"));
                        job.setDescription(desc.getText().trim());
                    } catch (Exception ignored) {
                        job.setDescription("");
                    }

                    if (job.getTitle() != null && !job.getTitle().isBlank()) {
                        jobs.add(job);
                        count++;
                    }
                } catch (Exception e) {
                    logger.fine("[Scraper] Internshala card parse error: " + e.getMessage());
                }
            }
            logger.info("[Scraper] Internshala: scraped " + jobs.size() + " jobs");
        } catch (Exception e) {
            logger.warning("[Scraper] Internshala failed: " + e.getMessage());
        }
        return jobs;
    }

    // ─── TIMESJOBS ──────────────────────────────────────────────────
    private List<ScrapedJob> scrapeTimesJobs(WebDriver driver, List<String> keywords, String location) {
        List<ScrapedJob> jobs = new ArrayList<>();
        try {
            String query = String.join("%20", keywords.subList(0, Math.min(2, keywords.size())));
            String loc = (location != null && !location.isBlank()) ? location.replace(" ", "%20") : "India";
            String url = "https://www.timesjobs.com/candidate/job-search.html?searchType=personalizedSearch&from=submit&searchTextSrc=&searchTextText=&txtKeywords="
                    + query + "&txtLocation=" + loc;

            safeGet(driver, url);
            Thread.sleep(3000);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

            List<WebElement> cards;
            try {
                wait.until(
                        ExpectedConditions.presenceOfElementLocated(By.cssSelector("li.clearfix.job-bx.wht-shd-bx")));
                cards = driver.findElements(By.cssSelector("li.clearfix.job-bx.wht-shd-bx"));
            } catch (Exception e) {
                logger.warning("[Scraper] TimesJobs: no cards found - " + e.getMessage());
                return jobs;
            }

            int count = 0;
            for (WebElement card : cards) {
                if (count >= 15)
                    break;
                try {
                    ScrapedJob job = new ScrapedJob();
                    job.setSource("TimesJobs");

                    safeSet(job, "title", card, "h2.heading-trun");
                    safeSet(job, "company", card, ".joblist-comp-name");
                    safeSet(job, "location", card, ".srp-skills li, ul.top-jd-dtl li");
                    safeSet(job, "salary", card, ".salary-det");

                    try {
                        WebElement link = card.findElement(By.cssSelector("h2.heading-trun a"));
                        job.setJobUrl(link.getAttribute("href"));
                    } catch (Exception ignored) {
                        job.setJobUrl("https://www.timesjobs.com");
                    }

                    try {
                        WebElement desc = card.findElement(By.cssSelector(".list-job-dtl"));
                        job.setDescription(desc.getText().trim());
                    } catch (Exception ignored) {
                        job.setDescription("");
                    }

                    if (job.getTitle() != null && !job.getTitle().isBlank()) {
                        jobs.add(job);
                        count++;
                    }
                } catch (Exception e) {
                    logger.fine("[Scraper] TimesJobs card parse error: " + e.getMessage());
                }
            }
            logger.info("[Scraper] TimesJobs: scraped " + jobs.size() + " jobs");
        } catch (Exception e) {
            logger.warning("[Scraper] TimesJobs failed: " + e.getMessage());
        }
        return jobs;
    }

    // ─── ADZUNA ────────────────────────────────────────────────────────
    private List<ScrapedJob> scrapeAdzuna(WebDriver driver, List<String> keywords, String location) {
        return new AdzunaJobScraper().scrape(driver, keywords, location);
    }

    private void safeGet(WebDriver driver, String url) {
        try {
            System.out.println("➡️ Opening URL: " + url);
            driver.get(url);
            System.out.println("✅ Page loaded: " + driver.getTitle());
        } catch (Exception e) {
            System.out.println("❌ Failed at URL: " + url);
            e.printStackTrace();
            throw e;
        }
    }

    private void safeSet(ScrapedJob job, String field, WebElement parent, String selector) {
        try {
            String[] selectors = selector.split(",");
            for (String sel : selectors) {
                try {
                    WebElement el = parent.findElement(By.cssSelector(sel.trim()));
                    String text = el.getText().trim();
                    if (!text.isEmpty()) {
                        switch (field) {
                            case "title" -> job.setTitle(text);
                            case "company" -> job.setCompany(text);
                            case "location" -> job.setLocation(text);
                            case "salary" -> job.setSalary(text);
                        }
                        return;
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void debugPage(WebDriver driver, String source) {
        try {
            logger.info("[DEBUG-" + source + "] Page Title: " + driver.getTitle());
            String sourceText = driver.getPageSource();
            int end = Math.min(sourceText.length(), 1000);
            logger.info("[DEBUG-" + source + "] Page Source Snippet: " + sourceText.substring(0, end));
        } catch (Exception e) {
            logger.warning("[DEBUG-" + source + "] Could not capture page state: " + e.getMessage());
        }
    }

    private List<String> buildKeywords() throws Exception {
        Set<String> kw = new LinkedHashSet<>();

        // From profile
        UserProfile profile = profDAO.findByUserId(userId);
        if (profile != null) {
            addTokens(kw, profile.getPreferredRoles());
            addTokens(kw, profile.getSkills());
        }

        // From past applications (most common roles)
        List<Application> apps = appDAO.findByUser(userId);
        Map<String, Integer> roleFreq = new HashMap<>();
        for (Application a : apps) {
            String role = a.getRole();
            if (role != null && !role.isBlank()) {
                roleFreq.merge(role.toLowerCase(), 1, Integer::sum);
            }
        }
        // Sort by frequency and take top 3
        roleFreq.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(3)
                .forEach(e -> addTokens(kw, e.getKey()));

        // Fallback
        if (kw.isEmpty())
            kw.add("software developer");

        return new ArrayList<>(kw);
    }

    private void addTokens(Set<String> kw, String text) {
        if (text == null || text.isBlank())
            return;
        for (String t : text.split("[,;|\\n]+")) {
            String clean = t.trim().toLowerCase();
            if (!clean.isEmpty())
                kw.add(clean);
        }
    }

    private String getPreferredLocation() throws Exception {
        UserProfile profile = profDAO.findByUserId(userId);
        if (profile != null && profile.getPreferredLocations() != null
                && !profile.getPreferredLocations().isBlank()) {
            return profile.getPreferredLocations().split("[,;]")[0].trim();
        }
        return "India";
    }

    private boolean isFresher() throws Exception {
        UserProfile profile = profDAO.findByUserId(userId);
        if (profile != null && profile.getExperienceLevel() != null) {
            return profile.getExperienceLevel().equalsIgnoreCase("Fresher");
        }
        return true;
    }

    private ChromeOptions buildChromeOptions() {
        ChromeOptions opts = new ChromeOptions();

        // opts.setBinary("C:\\Users\\abhij\\AppData\\Local\\Thorium\\Application\\thorium.exe");
        // // IMPORTANT

        opts.addArguments("--disable-dev-shm-usage");
        opts.addArguments("--disable-gpu");
        opts.addArguments("--incognito");
        opts.addArguments("--headless=new");

        opts.addArguments("--disable-blink-features=AutomationControlled");
        opts.addArguments("--disable-extensions");
        opts.addArguments("--disable-plugins");
        opts.addArguments("--log-level=3");

        opts.addArguments(
                "--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36");

        opts.setExperimentalOption("excludeSwitches", List.of("enable-automation", "enable-logging"));
        opts.setExperimentalOption("useAutomationExtension", false);

        return opts;
    }
}
