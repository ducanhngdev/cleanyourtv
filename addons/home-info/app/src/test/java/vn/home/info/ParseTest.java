package vn.home.info;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

public class ParseTest {
    @Test
    public void weatherNowAndFollowingDays() throws Exception {
        String json = "{\"current\":{\"temperature_2m\":27.6,\"weather_code\":3},"
                + "\"daily\":{\"time\":[\"2026-12-05\",\"2026-12-06\",\"2026-12-07\"],"
                + "\"temperature_2m_max\":[29.1,30.4,29.5],\"temperature_2m_min\":[23.2,23.4,24.0]}}";
        List<String[]> rows = Parse.weather(json, "Hà Nội");
        assertArrayEquals(new String[] {"weather", "Hà Nội", "28°C · Nhiều mây"}, rows.get(0));
        assertArrayEquals(new String[] {"forecast", "CN", "30° / 23°"}, rows.get(1));
        assertArrayEquals(new String[] {"forecast", "T2", "30° / 24°"}, rows.get(2));
        assertEquals(3, rows.size());
    }

    @Test
    public void rainSoonAndAir() throws Exception {
        String json = "{\"current\":{\"temperature_2m\":24,\"weather_code\":61},\"daily\":{\"time\":[\"2026-12-05\"],"
                + "\"temperature_2m_max\":[25],\"temperature_2m_min\":[21]},\"minutely_15\":{\"time\":[\"2026-12-05T21:00\","
                + "\"2026-12-05T21:15\",\"2026-12-05T21:30\"],\"precipitation\":[0,0.1,0.6]}}";
        List<String[]> rows = Parse.weather(json, "Hà Nội");
        assertArrayEquals(new String[] {"rain", "", "Mưa lúc 21:30"}, rows.get(rows.size() - 1));
        assertArrayEquals(new String[] {"air", "AQI 65", "Trung bình · PM2.5 14"},
                Parse.air("{\"current\":{\"us_aqi\":65,\"pm2_5\":14.1}}").get(0));
    }

    @Test
    public void fuelTakesNewPriceFromBothRowShapes() {
        String html = "<tr><td class=\"a\">Xăng E5 RON 92 Mức 2</td><td class=\"b\">18,390</td><td class=\"c\">17,840</td></tr>"
                + "<tr><td>Xăng E10 RON 95 Mức 3</td> <td>19,050</td> <td>18,580</td></tr>"
                + "<tr><td><a href=\"#x\">DO 0,05S Mức 2</a></td><td> 0 </td><td>-180</td></tr>"
                + "<tr><td>DO 0,05S Mức 2</td><td>24,960</td><td>24,780</td></tr>";
        List<String[]> rows = Parse.fuel(html);
        assertArrayEquals(new String[] {"fuel", "RON 95-III", "18.580 đ/l"}, rows.get(0));
        assertArrayEquals(new String[] {"fuel", "E5 RON 92", "17.840 đ/l"}, rows.get(1));
        assertArrayEquals(new String[] {"fuel", "Dầu DO 0,05S", "24.780 đ/l"}, rows.get(2));
        assertArrayEquals(new String[] {"fuel_change", "RON 95-III", "-470"}, rows.get(3));
    }

    @Test
    public void goldPerLuongInMillions() throws Exception {
        String json = "{\"data\":[{\"masp\":\"SJC\",\"giaban\":13800,\"giamua\":13400},"
                + "{\"masp\":\"N24K\",\"giaban\":13500,\"giamua\":12945}]}";
        List<String[]> rows = Parse.gold(json);
        assertArrayEquals(new String[] {"gold", "Vàng SJC", "134 – 138 tr"}, rows.get(0));
        assertArrayEquals(new String[] {"gold", "Nhẫn 9999", "129,5 – 135 tr"}, rows.get(1));
    }
}
