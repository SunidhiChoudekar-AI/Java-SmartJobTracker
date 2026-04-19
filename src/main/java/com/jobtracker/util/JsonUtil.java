package com.jobtracker.util;

import java.util.*;

/**
 * Minimal JSON builder/parser - no external dependencies needed.
 */
public class JsonUtil {

    /** Escape a string for JSON */
    public static String escape(String s) {
        if (s == null) return "null";
        return "\"" + s
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
            + "\"";
    }

    public static String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (!first) sb.append(",");
            sb.append(escape(e.getKey())).append(":").append(valueToJson(e.getValue()));
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }

    public static String toJsonArray(List<Map<String, Object>> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(toJson(list.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }

    private static String valueToJson(Object v) {
        if (v == null) return "null";
        if (v instanceof String)  return escape((String) v);
        if (v instanceof Boolean) return v.toString();
        if (v instanceof Number)  return v.toString();
        if (v instanceof List)    {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> lst = (List<Map<String, Object>>) v;
            return toJsonArray(lst);
        }
        if (v instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) v;
            return toJson(m);
        }
        return escape(v.toString());
    }

    /** Parse a simple flat JSON object. Not full parser — handles string/number values only. */
    public static Map<String, String> parseSimple(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        if (json == null) return result;
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}"))   json = json.substring(0, json.length() - 1);

        // Tokenize key-value pairs
        int i = 0;
        while (i < json.length()) {
            // skip whitespace
            while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
            if (i >= json.length()) break;
            if (json.charAt(i) == ',') { i++; continue; }

            // parse key
            if (json.charAt(i) == '"') {
                int keyStart = i + 1;
                i = keyStart;
                while (i < json.length() && json.charAt(i) != '"') {
                    if (json.charAt(i) == '\\') i++;
                    i++;
                }
                String key = json.substring(keyStart, i);
                i++; // closing "

                // skip : and whitespace
                while (i < json.length() && (json.charAt(i) == ':' || Character.isWhitespace(json.charAt(i)))) i++;

                // parse value
                String value;
                if (i >= json.length()) break;
                if (json.charAt(i) == '"') {
                    // string value
                    int valStart = i + 1;
                    i = valStart;
                    StringBuilder valSb = new StringBuilder();
                    while (i < json.length() && json.charAt(i) != '"') {
                        if (json.charAt(i) == '\\' && i + 1 < json.length()) {
                            i++;
                            char next = json.charAt(i);
                            switch (next) {
                                case 'n': valSb.append('\n'); break;
                                case 't': valSb.append('\t'); break;
                                case 'r': valSb.append('\r'); break;
                                default:  valSb.append(next);
                            }
                        } else {
                            valSb.append(json.charAt(i));
                        }
                        i++;
                    }
                    value = valSb.toString();
                    i++; // closing "
                } else {
                    // number, boolean, null
                    int valStart = i;
                    while (i < json.length() && json.charAt(i) != ',' && json.charAt(i) != '}') i++;
                    value = json.substring(valStart, i).trim();
                }
                result.put(key, value);
            } else {
                i++;
            }
        }
        return result;
    }

    public static String success(String message) {
        return "{\"success\":true,\"message\":" + escape(message) + "}";
    }

    public static String error(String message) {
        return "{\"success\":false,\"error\":" + escape(message) + "}";
    }
}
