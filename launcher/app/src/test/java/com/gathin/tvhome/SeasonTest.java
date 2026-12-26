package com.gathin.tvhome;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.time.LocalDate;

import org.junit.Test;

public class SeasonTest {
    private static void is(Season want, String day) {
        assertEquals(day, want, Season.of(LocalDate.parse(day), 7));
    }

    @Test
    public void tetRunsFrom23ChapTo10Gieng() {
        // Tết Đinh Mùi is 6 February 2027; 23 tháng Chạp is 30 January.
        is(Season.DONG, "2027-01-29");
        is(Season.TET, "2027-01-30");
        is(Season.TET, "2027-02-06");
        is(Season.TET, "2027-02-15");
        is(Season.XUAN, "2027-02-16");
    }

    @Test
    public void midAutumnWinsOverNationalDay() {
        // Rằm tháng Tám: 25 September 2026.
        is(Season.THU, "2026-09-10");
        is(Season.TRUNG_THU, "2026-09-11");
        is(Season.TRUNG_THU, "2026-09-26");
        is(Season.THU, "2026-09-27");
        // 2025 has a leap sixth month and rằm tháng Tám on 6 October; 1933 style overlaps go to the earlier row.
        is(Season.QUOC_KHANH, "2025-09-02");
        // In 2033 rằm tháng Tám is 8 September, so the 2nd is already Trung thu.
        is(Season.TRUNG_THU, "2033-09-02");
    }

    @Test
    public void nationalDayAndMonths() {
        is(Season.HE, "2026-08-29");
        is(Season.QUOC_KHANH, "2026-08-30");
        is(Season.QUOC_KHANH, "2026-09-03");
        is(Season.THU, "2026-09-04");
        is(Season.DONG, "2026-12-01");
        is(Season.XUAN, "2026-04-30");
        is(Season.HE, "2026-05-01");
        is(Season.THU, "2026-11-30");
    }

    @Test
    public void handPickedSeasonWinsAndUnknownFallsBack() {
        LocalDate day = LocalDate.parse("2026-12-26");
        assertEquals(Season.TET, Season.pick("tet", day, 7));
        assertEquals(Season.DONG, Season.pick("auto", day, 7));
        assertEquals(Season.DONG, Season.pick(null, day, 7));
        assertEquals(Season.DONG, Season.pick("gone", day, 7));
    }

    @Test
    public void everySeasonGreetsWithTwoLines() {
        for (Season s : Season.values()) {
            String[] wish = s.wish(LocalDate.parse("2026-12-26"), 7);
            assertEquals(s.key, 2, wish.length);
            for (String line : wish) assertEquals(s.key, false, line.isEmpty());
        }
        assertArrayEquals(new String[] {"Mùa Đông Ấm Áp", "Trời lạnh, nhớ mặc ấm"}, Season.DONG.wish(LocalDate.parse("2026-12-26"), 7));
    }

    @Test
    public void wishNamesTheComingYear() {
        String[] want = {"Chúc Mừng Năm Mới", "Xuân Đinh Mùi 2027"};
        assertArrayEquals(want, Season.TET.wish(LocalDate.parse("2026-12-26"), 7));
        assertArrayEquals(want, Season.TET.wish(LocalDate.parse("2027-02-05"), 7));
        assertArrayEquals(want, Season.TET.wish(LocalDate.parse("2027-02-06"), 7));
        assertEquals("18 tháng Mười Một âm", Season.lunarDay(LocalDate.parse("2026-12-26"), 7));
        assertEquals("Mùng 1 tháng Giêng âm", Season.lunarDay(LocalDate.parse("2027-02-06"), 7));
    }
}
