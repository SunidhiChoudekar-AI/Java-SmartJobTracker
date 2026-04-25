package com.jobtracker.dao;

import com.jobtracker.model.Application;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ApplicationDAO {

    private Application mapRow(ResultSet rs) throws SQLException {
        Application a = new Application();
        a.setId(rs.getInt("id"));
        a.setUserId(rs.getInt("user_id"));
        a.setCompany(rs.getString("company"));
        a.setRole(rs.getString("role"));
        a.setType(rs.getString("type"));
        a.setStatus(rs.getString("status"));
        a.setAppliedDate(rs.getString("applied_date"));
        a.setDeadline(rs.getString("deadline"));
        a.setNotes(rs.getString("notes"));
        a.setJobUrl(rs.getString("job_url"));
        a.setLocation(rs.getString("location"));
        a.setCreatedAt(rs.getString("created_at"));
        a.setUpdatedAt(rs.getString("updated_at"));
        return a;
    }

    public List<Application> findByUser(int userId) throws SQLException {
        List<Application> list = new ArrayList<>();
        String sql = "SELECT * FROM applications WHERE user_id = ? ORDER BY created_at DESC";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Application> getAllApplications(int userId) throws SQLException {
        return findByUser(userId);
    }

    public Application findById(int id, int userId) throws SQLException {
        String sql = "SELECT * FROM applications WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    public Application getApplicationById(int id) throws SQLException {
        String sql = "SELECT * FROM applications WHERE id = ?";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    public Application create(Application app) throws SQLException {
        String sql = """
            INSERT INTO applications (user_id, company, role, type, status, applied_date, deadline, notes, job_url, location)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, app.getUserId());
            ps.setString(2, app.getCompany());
            ps.setString(3, app.getRole());
            ps.setString(4, app.getType() != null ? app.getType() : "Internship");
            ps.setString(5, app.getStatus() != null ? app.getStatus() : "Applied");
            ps.setString(6, app.getAppliedDate());
            ps.setString(7, app.getDeadline());
            ps.setString(8, app.getNotes());
            ps.setString(9, app.getJobUrl());
            ps.setString(10, app.getLocation());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return findById(keys.getInt(1), app.getUserId());
        }
        return null;
    }

    public Application update(Application app) throws SQLException {
        String sql = """
            UPDATE applications SET
                company = ?, role = ?, type = ?, status = ?,
                applied_date = ?, deadline = ?, notes = ?, job_url = ?, location = ?,
                updated_at = datetime('now')
            WHERE id = ? AND user_id = ?
        """;
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, app.getCompany());
            ps.setString(2, app.getRole());
            ps.setString(3, app.getType());
            ps.setString(4, app.getStatus());
            ps.setString(5, app.getAppliedDate());
            ps.setString(6, app.getDeadline());
            ps.setString(7, app.getNotes());
            ps.setString(8, app.getJobUrl());
            ps.setString(9, app.getLocation());
            ps.setInt(10, app.getId());
            ps.setInt(11, app.getUserId());
            int rows = ps.executeUpdate();
            if (rows > 0) return findById(app.getId(), app.getUserId());
        }
        return null;
    }

    public boolean delete(int id, int userId) throws SQLException {
        String sql = "DELETE FROM applications WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(int id, int userId, String status) throws SQLException {
        String sql = "UPDATE applications SET status = ?, updated_at = datetime('now') WHERE id = ? AND user_id = ?";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public List<Application> getApplicationsWithUpcomingDeadlines(int userId, int days) throws SQLException {
        List<Application> list = new ArrayList<>();
        String sql = """
            SELECT *
            FROM applications
            WHERE user_id = ?
              AND deadline IS NOT NULL
              AND deadline != ''
              AND date(deadline) BETWEEN date('now') AND date('now', '+' || ? || ' days')
            ORDER BY date(deadline) ASC
        """;
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, days);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }
}
