package com.gathin.tvhome;

import java.time.LocalDate;

/**
 * home_info's seasonal look: which theme a day gets, its colours and its words. Pure Java, so the JVM tests run it.
 * ponytail: Vietnamese words only, like HomeInfo.
 */
enum Season {
    TET("tet", "Tết", 0xFFFFD35C, 0xFF4A0A06, 0xD14C080C, 0.2f, new int[] {0xFFB3201B, 0xFF6D0C10}, "Chúc mừng năm mới"),
    TRUNG_THU("trung_thu", "Trung thu", 0xFFFFBD59, 0xFF3A1C00, 0xD114123A, 0, new int[] {0xFF141642, 0xFF33275F, 0xFF6B3B5E}, "Đêm hội trăng rằm"),
    QUOC_KHANH("quoc_khanh", "Quốc khánh 2/9", 0xFFFFDF3D, 0xFF5A0705, 0xD1620808, 0.3f, new int[] {0xFFD3221C, 0xFF8D0B0D}, "Mừng Quốc khánh 2/9"),
    DONG("dong", "Mùa đông", 0xFFA9DCFF, 0xFF06223A, 0xCC0A1E32, 0, new int[] {0xFF0D2540, 0xFF2C5679, 0xFF5B88A8}, "Trời lạnh, nhớ mặc ấm"),
    XUAN("xuan", "Mùa xuân", 0xFFC4EE8F, 0xFF17330C, 0xCC0E2E22, 0, new int[] {0xFF24543F, 0xFF4D8A5A, 0xFF79AB68}, "Xuân về, nhà vui"),
    HE("he", "Mùa hè", 0xFFFFE066, 0xFF3B2A00, 0xCC04324A, 0, new int[] {0xFF0B6F9C, 0xFF1B9DB5, 0xFF35B8B4}, "Nắng nóng, uống đủ nước"),
    THU("thu", "Mùa thu", 0xFFFFC56B, 0xFF3A1A00, 0xD1341A0C, 0, new int[] {0xFF4A2A17, 0xFF8A4A1F, 0xFFB8742C}, "Thu sang, gió heo may"),
    THUONG("thuong", "Ngày thường", 0xFFFFD27A, 0xFF241A05, 0xCC121316, 0, new int[] {0xFF23262B, 0xFF101114}, "");

    /** Launcher settings' keys: the theme picked by hand ("auto" or a Season's key), the greeting level, the falling effect. */
    static final String KEY = "season", GREETING_KEY = "season_greeting", FALL_KEY = "season_fall";

    static final String[] CAN = {"Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"};
    static final String[] CHI = {"Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"};

    final String key, label, phrase;
    /** The accent, the ink on it, and the panels' glass. */
    final int accent, on, glass;
    /** 0 paints bg from top to bottom; otherwise it is a glow centred this far down the screen. */
    final float glowY;
    final int[] bg;

    Season(String key, String label, int accent, int on, int glass, float glowY, int[] bg, String phrase) {
        this.key = key;
        this.label = label;
        this.accent = accent;
        this.on = on;
        this.glass = glass;
        this.glowY = glowY;
        this.bg = bg;
        this.phrase = phrase;
    }

    /** The panels' outline: the accent at a third. */
    int line() {
        return 0x55000000 | (accent & 0xFFFFFF);
    }

    /** The season picked by hand, or the day's when chosen is "auto", null or unknown. */
    static Season pick(String chosen, LocalDate day, int utcOffset) {
        for (Season s : values()) if (s.key.equals(chosen)) return s;
        return of(day, utcOffset);
    }

    /** The day's own season: the holidays first, in the order above, then the month. */
    static Season of(LocalDate day, int utcOffset) {
        int[] l = Lunar.fromSolar(day.getDayOfMonth(), day.getMonthValue(), day.getYear(), utcOffset);
        if (l[3] == 0) {
            if ((l[1] == 12 && l[0] >= 23) || (l[1] == 1 && l[0] <= 10)) return TET;
            if (l[1] == 8 && l[0] <= 16) return TRUNG_THU;
        }
        int m = day.getMonthValue(), d = day.getDayOfMonth();
        if ((m == 8 && d >= 30) || (m == 9 && d <= 3)) return QUOC_KHANH;
        if (m == 12 || m == 1) return DONG;
        return m <= 4 ? XUAN : m <= 8 ? HE : THU;
    }

    /** The greeting's two lines: the holiday's wish, or the season's. */
    String[] wish(LocalDate day, int utcOffset) {
        switch (this) {
            case TET: {
                // Before Tết the wish is for the coming year; a hand-picked Tết in the first months keeps this one.
                int[] l = Lunar.fromSolar(day.getDayOfMonth(), day.getMonthValue(), day.getYear(), utcOffset);
                int year = l[1] >= 7 ? l[2] + 1 : l[2];
                return new String[] {"Chúc Mừng Năm Mới", "Xuân " + yearName(year) + " " + year};
            }
            case TRUNG_THU: return new String[] {"Vui Tết Trung Thu", "Rằm tháng Tám"};
            case QUOC_KHANH: return new String[] {"Mừng Quốc Khánh", "2 tháng 9"};
            case DONG: return new String[] {"Mùa Đông Ấm Áp", phrase};
            case XUAN: return new String[] {"Mùa Xuân An Vui", phrase};
            case HE: return new String[] {"Mùa Hè Rực Rỡ", phrase};
            case THU: return new String[] {"Mùa Thu Dịu Dàng", phrase};
            default: return new String[] {"Chào Cả Nhà", "Chúc một ngày vui"};
        }
    }

    boolean holiday() {
        return this == TET || this == TRUNG_THU || this == QUOC_KHANH;
    }

    /** "Bính Ngọ" for 2026. */
    static String yearName(int lunarYear) {
        return CAN[Math.floorMod(lunarYear + 6, 10)] + " " + CHI[Math.floorMod(lunarYear + 8, 12)];
    }

    /** "18 tháng Mười Một âm". */
    static String lunarDay(LocalDate day, int utcOffset) {
        int[] l = Lunar.fromSolar(day.getDayOfMonth(), day.getMonthValue(), day.getYear(), utcOffset);
        return (l[0] <= 10 ? "Mùng " : "") + l[0] + " tháng " + Upcoming.MONTH[l[1]] + (l[3] == 1 ? " nhuận" : "") + " âm";
    }
}
