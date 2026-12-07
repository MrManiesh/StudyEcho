package com.antigem.rajexamtracker.logic;

import java.util.Calendar;
import java.util.Locale;

/**
 * Pure Java ISO date ("YYYY-MM-DD") utilities safe for Android API 24+ (no java.time).
 */
public final class DateUtil {

    private static final String[] SHORT_MONTHS = {
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private static final String[] SHORT_DAYS = {
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    };

    private DateUtil() {}

    public static String todayIso() {
        Calendar cal = Calendar.getInstance();
        return formatIso(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH));
    }

    public static String formatIso(int year, int month, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day);
    }

    public static int[] parseIso(String isoDate) {
        if (isoDate == null || isoDate.length() != 10
                || isoDate.charAt(4) != '-' || isoDate.charAt(7) != '-') {
            throw new IllegalArgumentException("Invalid ISO date: " + isoDate);
        }
        int y = Integer.parseInt(isoDate.substring(0, 4));
        int m = Integer.parseInt(isoDate.substring(5, 7));
        int d = Integer.parseInt(isoDate.substring(8, 10));
        if (m < 1 || m > 12 || d < 1 || d > 31) {
            throw new IllegalArgumentException("Out-of-range date: " + isoDate);
        }
        return new int[] {y, m, d};
    }

    public static long toEpochDay(int year, int month, int day) {
        long y = year;
        long m = month;
        long d = day;
        y -= (m <= 2) ? 1 : 0;
        long era = (y >= 0 ? y : y - 399) / 400;
        long yoe = y - era * 400;
        long doy = (153 * (m + (m > 2 ? -3 : 9)) + 2) / 5 + d - 1;
        long doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097L + doe - 719468L;
    }

    public static long toEpochDay(String isoDate) {
        int[] p = parseIso(isoDate);
        return toEpochDay(p[0], p[1], p[2]);
    }

    public static String fromEpochDay(long epochDay) {
        long z = epochDay + 719468L;
        long era = (z >= 0 ? z : z - 146096L) / 146097L;
        long doe = z - era * 146097L;
        long yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
        long y = yoe + era * 400;
        long doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
        long mp = (5 * doy + 2) / 153;
        int d = (int) (doy - (153 * mp + 2) / 5 + 1);
        int m = (int) (mp + (mp < 10 ? 3 : -9));
        y += (m <= 2) ? 1 : 0;
        return formatIso((int) y, m, d);
    }

    public static String addDays(String isoDate, int deltaDays) {
        return fromEpochDay(toEpochDay(isoDate) + deltaDays);
    }

    public static int daysBetween(String fromIso, String toIso) {
        return (int) (toEpochDay(toIso) - toEpochDay(fromIso));
    }

    /** Returns 0=Sun, 1=Mon, ..., 6=Sat. */
    public static int getDayOfWeekIndex(String isoDate) {
        long epoch = toEpochDay(isoDate);
        return (int) (((epoch + 4L) % 7L + 7L) % 7L);
    }

    public static String getDayOfWeekShort(String isoDate) {
        return SHORT_DAYS[getDayOfWeekIndex(isoDate)];
    }

    /** Formats e.g. "Dec 7" */
    public static String formatShortDate(String isoDate) {
        int[] p = parseIso(isoDate);
        return SHORT_MONTHS[p[1] - 1] + " " + p[2];
    }

    /** Formats e.g. "Today • Dec 7", "Yesterday • Dec 6", or "Mon, Dec 7" */
    public static String formatFriendlyDate(String isoDate, String todayIso) {
        int diff = daysBetween(todayIso, isoDate);
        String shortDate = formatShortDate(isoDate);
        if (diff == 0) {
            return "Today • " + shortDate;
        }
        if (diff == -1) {
            return "Yesterday • " + shortDate;
        }
        if (diff == 1) {
            return "Tomorrow • " + shortDate;
        }
        return getDayOfWeekShort(isoDate) + ", " + shortDate;
    }
}
