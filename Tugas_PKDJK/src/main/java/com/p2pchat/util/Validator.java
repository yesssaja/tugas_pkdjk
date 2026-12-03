package com.p2pchat.util;

/**
 * Validasi input teks, alamat host, dan nomor port.
 */
public class Validator {

    public static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    public static int parsePort(String text) {
        if (isBlank(text)) return -1;
        try {
            int port = Integer.parseInt(text.trim());
            return (port >= 1 && port <= 65535) ? port : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static boolean isValidListenPort(int port) {
        return port >= 1024 && port <= 65535;
    }

    public static boolean isSelfTarget(String host, int targetPort, int localPort) {
        if (host == null) return false;
        String h = host.trim();
        return ("localhost".equalsIgnoreCase(h) || "127.0.0.1".equals(h)) && targetPort == localPort;
    }

    public static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
