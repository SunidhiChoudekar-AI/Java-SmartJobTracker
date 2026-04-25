package com.jobtracker.util;

import com.jobtracker.model.Application;

import java.util.List;

public class CsvUtil {

    public static String generateCSV(List<Application> applications) {
        StringBuilder sb = new StringBuilder();
        sb.append("Company,Role,Status,Applied Date,Deadline,Location\n");

        for (Application app : applications) {
            sb.append(escape(app.getCompany())).append(",");
            sb.append(escape(app.getRole())).append(",");
            sb.append(escape(app.getStatus())).append(",");
            sb.append(escape(app.getAppliedDate())).append(",");
            sb.append(escape(app.getDeadline())).append(",");
            sb.append(escape(app.getLocation())).append("\n");
        }

        return sb.toString();
    }

    private static String escape(String value) {
        if (value == null) return "";
        String clean = value.replace("\"", "\"\"");
        if (clean.contains(",") || clean.contains("\"") || clean.contains("\n") || clean.contains("\r")) {
            return "\"" + clean + "\"";
        }
        return clean;
    }
}
