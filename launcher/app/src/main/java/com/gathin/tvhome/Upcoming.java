package com.gathin.tvhome;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * The next lunar days worth knowing: the coming mùng 1 and rằm, the fixed festivals, the family's own days from the
 * theme ("lunar_events": [{"name": "Giỗ ông nội", "day": 12, "month": 12}]) and Tết. Pure Java, so the JVM tests run it.
 * ponytail: a family day on the 30th of a 29-day month is skipped that year; add "last day of the month" if one is.
 */
final class Upcoming {
    private Upcoming() {}

    static final String[] MONTH = {"", "Giêng", "Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy", "Tám", "Chín", "Mười", "Mười Một", "Chạp"};
    private static final String[] WEEKDAY = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"};
    // Lunar day, month, name. Tết first: it is the one always kept.
    private static final Object[][] FESTIVALS = {
            {1, 1, "Tết Nguyên Đán"}, {15, 1, "Rằm tháng Giêng"}, {3, 3, "Tết Hàn thực"}, {10, 3, "Giỗ Tổ Hùng Vương"},
            {15, 4, "Lễ Phật đản"}, {5, 5, "Tết Đoan ngọ"}, {15, 7, "Lễ Vu Lan"}, {15, 8, "Tết Trung thu"},
            {23, 12, "Ông Công Ông Táo"},
    };
    private static final int DAYS = 400;

    /**
     * Up to max rows of {date line, name, countdown, "1" when the row is a named day}: the next two mùng 1 or rằm,
     * then the named days by date, with Tết in the last place when it is within the year and not shown yet.
     * family rows are {name, lunar day, lunar month}.
     */
    static List<String[]> next(LocalDate today, int utcOffset, List<String[]> family, int max) {
        List<String[]> plain = new ArrayList<>(), named = new ArrayList<>();
        String[] tet = null;
        for (int i = 0; i < DAYS && (plain.size() < 2 || tet == null); i++) {
            LocalDate d = today.plusDays(i);
            int[] l = Lunar.fromSolar(d.getDayOfMonth(), d.getMonthValue(), d.getYear(), utcOffset);
            List<String> names = new ArrayList<>();
            if (l[3] == 0) {
                for (Object[] f : FESTIVALS) if ((int) f[0] == l[0] && (int) f[1] == l[1]) names.add((String) f[2]);
                for (String[] f : family) if (parse(f[1]) == l[0] && parse(f[2]) == l[1]) names.add(f[0]);
            }
            for (String n : names) {
                String[] row = row(today, d, i, l, n, true);
                named.add(row);
                if (tet == null && l[0] == 1 && l[1] == 1) tet = row;
            }
            if (names.isEmpty() && plain.size() < 2 && (l[0] == 1 || l[0] == 15)) {
                String month = MONTH[l[1]] + (l[3] == 1 ? " nhuận" : "");
                plain.add(row(today, d, i, l, (l[0] == 1 ? "Mùng 1 tháng " : "Rằm tháng ") + month, false));
            }
        }
        List<String[]> out = new ArrayList<>(plain);
        for (String[] n : named) {
            if (out.size() >= max) break;
            out.add(n);
        }
        out.sort((a, b) -> Integer.compare(Integer.parseInt(a[4]), Integer.parseInt(b[4])));
        if (tet != null && !out.contains(tet)) {
            if (out.size() >= max) out.remove(out.size() - 1);
            out.add(tet);
        }
        List<String[]> rows = new ArrayList<>();
        for (String[] r : out) rows.add(new String[] {r[0], r[1], r[2], r[3]});
        return rows;
    }

    private static String[] row(LocalDate today, LocalDate d, int inDays, int[] l, String name, boolean named) {
        String date = WEEKDAY[d.getDayOfWeek().getValue() - 1] + " " + d.getDayOfMonth() + "/" + d.getMonthValue()
                + (d.getYear() != today.getYear() ? "/" + d.getYear() : "") + (named ? " · " + l[0] + "/" + l[1] + " âm" : "");
        String left = inDays == 0 ? "hôm nay" : inDays == 1 ? "ngày mai" : "còn " + inDays + " ngày";
        return new String[] {date, name, left, named ? "1" : "", String.valueOf(ChronoUnit.DAYS.between(today, d))};
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (RuntimeException e) {
            return -1;
        }
    }
}
