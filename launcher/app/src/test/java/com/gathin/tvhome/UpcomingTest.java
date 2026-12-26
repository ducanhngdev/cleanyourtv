package com.gathin.tvhome;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class UpcomingTest {

    @Test
    public void nextMungMotRamThenNamedDaysAndTet() {
        // 5/12/2026 is 27/10 âm. Mùng 1 tháng Mười Một 9/12, rằm 23/12, Ông Táo 23/12 âm, Tết Đinh Mùi 6/2/2027.
        List<String[]> rows = Upcoming.next(LocalDate.of(2026, 12, 5), 7, Collections.emptyList(), 4);
        assertEquals(4, rows.size());
        assertArrayEquals(new String[] {"Thứ Tư 9/12", "Mùng 1 tháng Mười Một", "còn 4 ngày", ""}, rows.get(0));
        assertArrayEquals(new String[] {"Thứ Tư 23/12", "Rằm tháng Mười Một", "còn 18 ngày", ""}, rows.get(1));
        assertEquals("Ông Công Ông Táo", rows.get(2)[1]);
        assertArrayEquals(new String[] {"Thứ Bảy 6/2/2027 · 1/1 âm", "Tết Nguyên Đán", "còn 63 ngày", "1"}, rows.get(3));
    }

    @Test
    public void familyDaysCountAsNamedDays() {
        List<String[]> family = Arrays.asList(new String[][] {{"Giỗ ông nội", "12", "12"}});
        List<String[]> rows = Upcoming.next(LocalDate.of(2026, 12, 5), 7, family, 4);
        assertEquals("Giỗ ông nội", rows.get(2)[1]);   // 12/12 âm comes before Ông Táo on 23/12
        assertEquals("Tết Nguyên Đán", rows.get(3)[1]);
    }

    @Test
    public void todayAndTomorrow() {
        List<String[]> rows = Upcoming.next(LocalDate.of(2026, 12, 9), 7, Collections.emptyList(), 4);
        assertEquals("hôm nay", rows.get(0)[2]);
        assertEquals("ngày mai", Upcoming.next(LocalDate.of(2026, 12, 8), 7, Collections.emptyList(), 4).get(0)[2]);
    }
}
