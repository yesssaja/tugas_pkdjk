package com.p2pchat.util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Helper pemformatan waktu untuk pesan chat dan log koneksi.
 */
public class TimeFormatter {
    private static final DateTimeFormatter CHAT_FMT = DateTimeFormatter.ofPattern("HH.mm");
    private static final DateTimeFormatter FULL_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static String nowChat() {
        return LocalTime.now().format(CHAT_FMT);
    }

    public static String formatFull(LocalTime time) {
        return time == null ? "-" : time.format(FULL_FMT);
    }
}
