package com.jobtracker;

import com.jobtracker.scraper.JobScraper;
import java.util.List;
import com.jobtracker.model.ScrapedJob;

public class ScraperTest {
    public static void main(String[] args) {
        try {
            System.out.println("Starting Scraper Test for UserID 1...");
            JobScraper scraper = new JobScraper(1);
            List<ScrapedJob> results = scraper.scrape();
            System.out.println("Test Completed. Found " + results.size() + " jobs.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
