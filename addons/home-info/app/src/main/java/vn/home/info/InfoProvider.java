package vn.home.info;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * content://vn.home.info/rows: columns section, label, value. The launcher queries it when Home comes back; a query
 * on a cache older than 30 minutes starts one fetch in the background and notifies the URI when it lands. No alarm,
 * no service: nothing runs while Home is off screen.
 */
public final class InfoProvider extends ContentProvider {
    static final Uri ROWS = Uri.parse("content://vn.home.info/rows");
    private static final String[] COLUMNS = {"section", "label", "value"};
    private static final long STALE_MS = 20 * 60_000L;
    private static final long RETRY_MS = 5 * 60_000L;
    // The place comes from place.properties at build time (not committed), Hà Nội without one.
    // ponytail: fixed at build; a city picker is the upgrade once somebody else uses this.
    private static final String PLACE = BuildConfig.PLACE;
    private static final String WEATHER = "https://api.open-meteo.com/v1/forecast?latitude=" + BuildConfig.LATITUDE + "&longitude=" + BuildConfig.LONGITUDE
            + "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&minutely_15=precipitation&forecast_minutely_15=8"
            + "&forecast_days=6&timezone=Asia%2FBangkok";
    private static final String AIR = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=" + BuildConfig.LATITUDE + "&longitude=" + BuildConfig.LONGITUDE
            + "&current=us_aqi,pm2_5";
    private static final String FUEL = "https://giaxanghomnay.com/";
    private static final String GOLD = "https://edge-api.pnj.io/ecom-frontend/v1/get-gold-price?zone=00";

    private final AtomicBoolean fetching = new AtomicBoolean();

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        SharedPreferences p = prefs();
        long age = System.currentTimeMillis() - p.getLong("at", 0);
        if (age > (p.getBoolean("ok", false) ? STALE_MS : RETRY_MS)) refresh();
        MatrixCursor c = new MatrixCursor(COLUMNS);
        try {
            JSONArray rows = new JSONArray(p.getString("rows", "[]"));
            for (int i = 0; i < rows.length(); i++) {
                JSONArray r = rows.getJSONArray(i);
                c.addRow(new Object[] {r.getString(0), r.getString(1), r.getString(2)});
            }
        } catch (org.json.JSONException ignored) {
            // A cache that does not read is the same as none: the next fetch replaces it.
        }
        c.setNotificationUri(getContext().getContentResolver(), ROWS);
        return c;
    }

    private SharedPreferences prefs() {
        return getContext().getSharedPreferences("cache", 0);
    }

    /** One fetch at a time. Each source fails on its own: a dead fuel page keeps the weather and gold. */
    private void refresh() {
        if (!fetching.compareAndSet(false, true)) return;
        new Thread(() -> {
            List<String[]> rows = new ArrayList<>();
            boolean ok = true;
            try { rows.addAll(Parse.weather(get(WEATHER), PLACE)); } catch (Exception e) { ok = false; }
            try { rows.addAll(Parse.air(get(AIR))); } catch (Exception e) { ok = false; }
            try { rows.addAll(Parse.fuel(get(FUEL))); } catch (Exception e) { ok = false; }
            try { rows.addAll(Parse.gold(get(GOLD))); } catch (Exception e) { ok = false; }
            SharedPreferences.Editor e = prefs().edit().putLong("at", System.currentTimeMillis()).putBoolean("ok", ok);
            if (!rows.isEmpty()) {
                JSONArray a = new JSONArray();
                for (String[] r : rows) a.put(new JSONArray(java.util.Arrays.asList(r)));
                e.putString("rows", a.toString());
            }
            e.apply();
            fetching.set(false);
            getContext().getContentResolver().notifyChange(ROWS, null);
        }, "home-info").start();
    }

    private static String get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10_000);
        c.setReadTimeout(15_000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0");
        try (InputStream in = c.getInputStream()) {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return out.toString(StandardCharsets.UTF_8.name());
        } finally {
            c.disconnect();
        }
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
