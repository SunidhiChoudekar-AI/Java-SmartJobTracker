package com.jobtracker.dao;

import com.jobtracker.model.ScrapedJob;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ScrapedJobDAO {

    private ScrapedJob mapRow(ResultSet rs) throws SQLException {
        ScrapedJob j = new ScrapedJob();
        j.setId(rs.getInt("id"));
        j.setUserId(rs.getInt("user_id"));
        j.setTitle(rs.getString("title"));
        j.setCompany(rs.getString("company"));
        j.setLocation(rs.getString("location"));
        j.setDescription(rs.getString("description"));
        j.setJobUrl(rs.getString("job_url"));
        j.setSource(rs.getString("source"));
        j.setSalary(rs.getString("salary"));
        j.setScrapedAt(rs.getString("scraped_at"));
        return j;
    }

    public List<ScrapedJob> findByUser(int userId) throws SQLException {
        List<ScrapedJob> list = new ArrayList<>();
        String sql = "SELECT * FROM scraped_jobs WHERE user_id = ? ORDER BY scraped_at DESC LIMIT 50";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public void save(ScrapedJob job) throws SQLException {
        // Avoid duplicate URLs for same user
        String check = "SELECT COUNT(*) FROM scraped_jobs WHERE user_id = ? AND job_url = ?";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(check)) {
            ps.setInt(1, job.getUserId());
            ps.setString(2, job.getJobUrl());
            ResultSet rs = ps.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) return;
        }

        String sql = """
            INSERT INTO scraped_jobs (user_id, title, company, location, description, job_url, source, salary)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, job.getUserId());
            ps.setString(2, job.getTitle());
            ps.setString(3, job.getCompany());
            ps.setString(4, job.getLocation());
            ps.setString(5, job.getDescription());
            ps.setString(6, job.getJobUrl());
            ps.setString(7, job.getSource());
            ps.setString(8, job.getSalary());
            ps.executeUpdate();
        }
    }

    public void deleteForUser(int userId) throws SQLException {
        String sql = "DELETE FROM scraped_jobs WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
}
