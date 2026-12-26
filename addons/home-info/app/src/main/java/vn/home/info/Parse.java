package vn.home.info;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns the three sources into rows of {section, label, value}. Pure Java, so the JVM tests can run it. */
final class Parse {
    private Parse() {}

    static final String[] DAYS = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

    /** Open-Meteo: one "now" row, then one row per following day ("T2", "30° / 23°"). */
    static List<String[]> weather(String json, String place) throws JSONException {
        JSONObject o = new JSONObject(json);
        JSONObject cur = o.getJSONObject("current");
        List<String[]> out = new ArrayList<>();
        out.add(new String[] {"weather", place,
                Math.round(cur.getDouble("temperature_2m")) + "°C · " + sky(cur.getInt("weather_code"))});
        JSONObject d = o.getJSONObject("daily");
        JSONArray time = d.getJSONArray("time"), hi = d.getJSONArray("temperature_2m_max"), lo = d.getJSONArray("temperature_2m_min");
        for (int i = 1; i < time.length(); i++) {
            String day = DAYS[LocalDate.parse(time.getString(i)).getDayOfWeek().getValue() - 1];
            out.add(new String[] {"forecast", day, Math.round(hi.getDouble(i)) + "° / " + Math.round(lo.getDouble(i)) + "°"});
        }
        String rain = rain(o);
        if (rain != null) out.add(new String[] {"rain", "", rain});
        return out;
    }

    /** "Mưa lúc 21:30" when a 15-minute slot in the next two hours has 0.2 mm or more; null when dry or not sent. */
    static String rain(JSONObject o) throws JSONException {
        JSONObject m = o.optJSONObject("minutely_15");
        if (m == null) return null;
        JSONArray time = m.getJSONArray("time"), mm = m.getJSONArray("precipitation");
        for (int i = 0; i < time.length() && i < 8; i++) {
            if (!mm.isNull(i) && mm.getDouble(i) >= 0.2) {
                return i == 0 ? "Đang mưa" : "Mưa lúc " + time.getString(i).substring(11, 16);
            }
        }
        return null;
    }

    /** Open-Meteo air quality: {"air", "AQI 65", "Trung bình · PM2.5 14"}, US AQI bands in Vietnamese. */
    static List<String[]> air(String json) throws JSONException {
        JSONObject cur = new JSONObject(json).getJSONObject("current");
        int aqi = (int) Math.round(cur.getDouble("us_aqi"));
        String band = aqi <= 50 ? "Tốt" : aqi <= 100 ? "Trung bình" : aqi <= 150 ? "Kém" : aqi <= 200 ? "Xấu" : "Rất xấu";
        List<String[]> out = new ArrayList<>();
        out.add(new String[] {"air", "AQI " + aqi, band + " · PM2.5 " + Math.round(cur.getDouble("pm2_5"))});
        return out;
    }

    /** WMO weather code in a few Vietnamese words. */
    static String sky(int code) {
        if (code == 0) return "Trời quang";
        if (code <= 2) return "Ít mây";
        if (code == 3) return "Nhiều mây";
        if (code <= 48) return "Sương mù";
        if (code <= 57) return "Mưa phùn";
        if (code <= 67 || (code >= 80 && code <= 82)) return "Mưa rào";
        if (code <= 77 || code == 85 || code == 86) return "Tuyết";
        return "Dông";
    }

    /** Products shown, in order: the table's name, then the short label on Home. */
    static final String[][] FUELS = {
            {"Xăng E10 RON 95 Mức 3", "RON 95-III"},
            {"Xăng E5 RON 92 Mức 2", "E5 RON 92"},
            {"DO 0,05S Mức 2", "Dầu DO 0,05S"},
    };

    /** giaxanghomnay.com: the first table row of each product, its "Giá mới" (third) cell; then the change in đồng since the price before it. */
    static List<String[]> fuel(String html) {
        List<String[]> out = new ArrayList<>(), changes = new ArrayList<>();
        for (String[] f : FUELS) {
            Matcher m = Pattern.compile(Pattern.quote(f[0]) + "\\s*(?:</a>)?\\s*</td>\\s*<td[^>]*>\\s*([0-9.,]+)\\s*</td>\\s*<td[^>]*>\\s*([0-9.,]+)\\s*</td>").matcher(html);
            if (!m.find()) continue;
            out.add(new String[] {"fuel", f[1], m.group(2).replace(',', '.') + " đ/l"});
            // The second cell is the price before the last adjustment.
            int change = dong(m.group(2)) - dong(m.group(1));
            if (dong(m.group(1)) > 0 && change != 0) changes.add(new String[] {"fuel_change", f[1], String.valueOf(change)});
        }
        out.addAll(changes);
        return out;
    }

    private static int dong(String price) {
        return Integer.parseInt(price.replaceAll("\\D", ""));
    }

    /** PNJ: buy and sell per lượng in millions, from prices per chỉ in thousands ("134 – 138 tr"). */
    static List<String[]> gold(String json) throws JSONException {
        JSONArray data = new JSONObject(json).getJSONArray("data");
        List<String[]> out = new ArrayList<>();
        String[][] wanted = {{"SJC", "Vàng SJC"}, {"N24K", "Nhẫn 9999"}};
        for (String[] w : wanted) {
            for (int i = 0; i < data.length(); i++) {
                JSONObject g = data.getJSONObject(i);
                if (w[0].equals(g.optString("masp"))) {
                    out.add(new String[] {"gold", w[1], tr(g.getInt("giamua")) + " – " + tr(g.getInt("giaban")) + " tr"});
                    break;
                }
            }
        }
        return out;
    }

    /** 13450 (thousand đồng per chỉ) is 134,5 million per lượng; whole millions drop the decimal. */
    static String tr(int perChiThousands) {
        int tenths = Math.round(perChiThousands / 10f);
        return tenths % 10 == 0 ? String.valueOf(tenths / 10) : (tenths / 10) + "," + (tenths % 10);
    }
}
