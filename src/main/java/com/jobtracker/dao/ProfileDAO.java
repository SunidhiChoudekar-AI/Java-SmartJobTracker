package com.jobtracker.dao;

import com.jobtracker.model.UserProfile;

import java.sql.*;

public class ProfileDAO {

    public UserProfile findByUserId(int userId) throws SQLException {
        String sql = "SELECT * FROM user_profiles WHERE user_id = ?";
        try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                UserProfile p = new UserProfile();
                p.setId(rs.getInt("id"));
                p.setUserId(rs.getInt("user_id"));
                p.setExperienceLevel(rs.getString("experience_level"));
                p.setSkills(rs.getString("skills"));
                p.setPreferredRoles(rs.getString("preferred_roles"));
                p.setPreferredLocations(rs.getString("preferred_locations"));
                return p;
            }
        }
        return null;
    }

    public UserProfile save(UserProfile profile) throws SQLException {
        UserProfile existing = findByUserId(profile.getUserId());
        if (existing != null) {
            String sql = """
                UPDATE user_profiles SET
                    experience_level = ?, skills = ?,
                    preferred_roles = ?, preferred_locations = ?
                WHERE user_id = ?
            """;
            try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
                ps.setString(1, profile.getExperienceLevel());
                ps.setString(2, profile.getSkills());
                ps.setString(3, profile.getPreferredRoles());
                ps.setString(4, profile.getPreferredLocations());
                ps.setInt(5, profile.getUserId());
                ps.executeUpdate();
            }
        } else {
            String sql = """
                INSERT INTO user_profiles (user_id, experience_level, skills, preferred_roles, preferred_locations)
                VALUES (?, ?, ?, ?, ?)
            """;
            try (PreparedStatement ps = DatabaseManager.getInstance().getConnection().prepareStatement(sql)) {
                ps.setInt(1, profile.getUserId());
                ps.setString(2, profile.getExperienceLevel());
                ps.setString(3, profile.getSkills());
                ps.setString(4, profile.getPreferredRoles());
                ps.setString(5, profile.getPreferredLocations());
                ps.executeUpdate();
            }
        }
        return findByUserId(profile.getUserId());
    }
}
