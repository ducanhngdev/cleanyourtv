package com.gathin.tvhome;

import android.content.Context;
import android.content.pm.ProviderInfo;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * home_info (a theme): Home by season. The header gains the lunar date and the weather; under it the family photos in
 * a frame and this month's lunar calendar (MonthCalendar) with the next lunar days; then one strip with fuel and gold
 * prices, today's good hours and the season's words. Weather, air and prices come from an add-on's provider at
 * content://&lt;package&gt;/rows (section, label, value). The launcher only reads; the add-on fetches. Like GameDay it
 * reads when Home comes back and watches only while Home is on screen.
 * Sizes are the design's 1920 x 1080 board, scaled to the screen.
 * ponytail: local build for one TV, not upstream (the size gate and the no-network-features rule); keep it on a branch.
 */
final class HomeInfo {
    /** The photo frame's size on the board. */
    static final int PHOTO_W = 1040, PHOTO_H = 585;
    private static final int DIM = 0xC4FFFFFF;

    private final Context ctx;
    private final Uri uri;
    private final Handler main;
    private final Season season;
    private final int lunarOffset;
    private final List<String[]> family;
    private final float unit;
    private final Typeface light, regular, medium;
    private final FrameLayout calendar;
    private final LinearLayout strip, weather;
    private final TextView lunarDate;
    private List<String[]> rows = new ArrayList<>();
    private LocalDate shownDay;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ContentObserver observer;
    private boolean watching;

    /** The key names an installed add-on that holds a provider of its own under its package name. */
    static boolean available(Context ctx, String pkg) {
        if (pkg == null || pkg.trim().isEmpty()) return false;
        ProviderInfo p = ctx.getPackageManager().resolveContentProvider(pkg.trim(), 0);
        return p != null && pkg.trim().equals(p.packageName);
    }

    /** The season to show: the one picked in Launcher settings, or the day's. */
    static Season season(Context ctx, int lunarOffset) {
        return Season.pick(ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE)
                .getString(Season.KEY, null), LocalDate.now(), lunarOffset);
    }

    /** Board pixels to screen pixels. */
    static float unit(Context ctx) {
        return ctx.getResources().getDisplayMetrics().widthPixels / SeasonArt.W;
    }

    /** The photo's frame, for WallpaperPlayer to fill: rounded, with the season's accent around it. */
    static FrameLayout frame(Context ctx, Season season) {
        float u = unit(ctx);
        FrameLayout f = new FrameLayout(ctx);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xFF000000 | season.glass);
        shape.setCornerRadius(32 * u);
        f.setBackground(shape);
        f.setClipToOutline(true);
        GradientDrawable border = new GradientDrawable();
        border.setStroke(Math.round(6 * u), season.accent);
        border.setCornerRadius(32 * u);
        f.setForeground(border);
        return f;
    }

    /** header is Home's top row (clock, date, pills) and the first child of column; the grid's holder is its last. */
    HomeInfo(Context ctx, String pkg, Handler main, ViewGroup column, ViewGroup header, View photo, Season season,
             int lunarOffset, List<String[]> family) {
        this.ctx = ctx;
        this.main = main;
        this.season = season;
        this.lunarOffset = lunarOffset;
        this.family = family;
        uri = Uri.parse("content://" + pkg.trim() + "/rows");
        unit = unit(ctx);
        light = Typeface.create(ctx.getString(R.string.font_light), Typeface.NORMAL);
        regular = Typeface.create(ctx.getString(R.string.font_regular), Typeface.NORMAL);
        medium = Typeface.create(ctx.getString(R.string.font_medium), Typeface.NORMAL);
        observer = new ContentObserver(main) {
            @Override
            public void onChange(boolean selfChange) {
                read();
            }
        };

        column.setPadding(px(96), px(36), px(96), 0);
        header.getLayoutParams().height = px(120);
        LinearLayout left = header.findViewById(R.id.leftBlock);
        left.getLayoutParams().height = ViewGroup.LayoutParams.MATCH_PARENT;
        left.setGravity(Gravity.CENTER_VERTICAL);
        RelativeLayout.LayoutParams bp = (RelativeLayout.LayoutParams) header.findViewById(R.id.topButtons).getLayoutParams();
        bp.removeRule(RelativeLayout.ALIGN_BOTTOM);
        bp.addRule(RelativeLayout.CENTER_VERTICAL);
        bp.bottomMargin = 0;
        TextView date = header.findViewById(R.id.date);
        LinearLayout dates = (LinearLayout) date.getParent();
        LinearLayout.LayoutParams dl = (LinearLayout.LayoutParams) dates.getLayoutParams();
        dl.width = ViewGroup.LayoutParams.WRAP_CONTENT;
        dl.weight = 0;
        dl.gravity = Gravity.CENTER_VERTICAL;
        dl.bottomMargin = 0;
        ((LinearLayout) dates.getParent()).setBaselineAligned(false);
        date.getLayoutParams().width = ViewGroup.LayoutParams.WRAP_CONTENT;
        date.setAllCaps(false);
        date.setLetterSpacing(0);
        date.setTextSize(TypedValue.COMPLEX_UNIT_PX, 32 * unit);
        lunarDate = text("", 28, season.accent, regular);
        dates.addView(lunarDate);
        weather = new LinearLayout(ctx);
        weather.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wl.gravity = Gravity.CENTER_VERTICAL;
        ((LinearLayout) dates.getParent()).addView(weather, wl);

        int at = column.indexOfChild(header) + 1;
        LinearLayout band = new LinearLayout(ctx);
        band.addView(photo, new LinearLayout.LayoutParams(px(PHOTO_W), ViewGroup.LayoutParams.MATCH_PARENT));
        calendar = new FrameLayout(ctx);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        cl.leftMargin = px(32);
        band.addView(calendar, cl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(PHOTO_H));
        bl.topMargin = px(24);
        column.addView(band, at, bl);
        strip = new LinearLayout(ctx);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setBackground(glass(season, 24 * unit, unit));
        strip.setPadding(px(30), 0, px(30), 0);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(68));
        sl.topMargin = px(17);
        column.addView(strip, at + 1, sl);
        ((ViewGroup.MarginLayoutParams) column.getChildAt(column.getChildCount() - 1).getLayoutParams()).topMargin = 0;
    }

    /** The season's panel: dark glass with a thin line in the accent. */
    static GradientDrawable glass(Season season, float radius, float unit) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(season.glass);
        g.setStroke(Math.max(1, Math.round(2 * unit)), season.line());
        g.setCornerRadius(radius);
        return g;
    }

    void start() {
        shownDay = null;
        tick();
        if (!watching) {
            try {
                ctx.getContentResolver().registerContentObserver(uri, false, observer);
                watching = true;
            } catch (SecurityException ignored) {
                // The add-on went away; the panels keep what they had.
            }
        }
        read();
    }

    /** Once a minute: a new day redraws the calendar, the lunar date and the good hours. */
    void tick() {
        LocalDate today = LocalDate.now();
        if (today.equals(shownDay)) return;
        shownDay = today;
        lunarDate.setText(Season.lunarDay(today, lunarOffset));
        calendar.removeAllViews();
        calendar.addView(MonthCalendar.build(ctx, today, lunarOffset, season, unit, Upcoming.next(today, lunarOffset, family, 3)),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        render();
    }

    void stop() {
        if (watching) ctx.getContentResolver().unregisterContentObserver(observer);
        watching = false;
    }

    void shutdown() {
        stop();
        io.shutdownNow();
    }

    void read() {
        try {
            io.execute(() -> {
                List<String[]> got = new ArrayList<>();
                try (Cursor c = ctx.getContentResolver().query(uri, null, null, null, null)) {
                    while (c != null && c.moveToNext()) got.add(new String[] {c.getString(0), c.getString(1), c.getString(2)});
                } catch (RuntimeException gone) {
                    return;
                }
                main.post(() -> {
                    rows = got;
                    render();
                });
            });
        } catch (RejectedExecutionException shutDown) {
            // Home is being destroyed.
        }
    }

    /** The first row of a section, with this text in its label; null when there is none. */
    private String[] row(String section, String label) {
        for (String[] r : rows) if (section.equals(r[0]) && r[1].contains(label)) return r;
        return null;
    }

    private void render() {
        renderWeather(row("weather", ""), row("forecast", ""), row("air", ""));
        strip.removeAllViews();
        String[] fuel = row("fuel", "RON 95"), change = row("fuel_change", "RON 95"), sjc = row("gold", "SJC"), ring = row("gold", "Nhẫn");
        if (fuel != null) {
            LinearLayout f = item("RON 95", fuel[2].replace(" đ/l", ""));
            int by = 0;
            try {
                if (change != null) by = Integer.parseInt(change[2]);
            } catch (NumberFormatException notANumber) {
                // Shown without the change.
            }
            if (by != 0) f.addView(text((by > 0 ? "  ▲" : "  ▼") + Math.abs(by), 22, by > 0 ? 0xFFFFA08F : 0xFF8BE3A0, medium));
            strip.addView(f);
        }
        if (sjc != null) strip.addView(item("Vàng SJC", sjc[2]));
        if (ring != null) strip.addView(item("Nhẫn 9999", ring[2]));
        StringBuilder hours = new StringBuilder();
        for (int h : Lunar.goodHours(shownDay.toEpochDay() + 2440588)) hours.append(hours.length() == 0 ? "" : " ").append(Season.CHI[h]);
        strip.addView(item("Giờ tốt", hours.toString()));
        for (int i = strip.getChildCount() - 1; i > 0; i--) strip.addView(line(36, 14), i);
        // Rain within two hours takes the season's place, so the washing comes in.
        String[] rain = row("rain", "");
        TextView words = text(rain != null ? rain[2] : season.phrase, 26, rain != null ? 0xFFFFB454 : season.accent, rain != null ? medium : regular);
        words.setGravity(Gravity.END);
        words.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        wl.leftMargin = px(20);
        strip.addView(words, wl);
    }

    /** "15°", then "Ít mây" over "Mai 9–17° · AQI 65" with the air's colour before the number. */
    private void renderWeather(String[] now, String[] tomorrow, String[] air) {
        weather.removeAllViews();
        if (now == null) return;
        String[] parts = now[2].split(" · ", 2);
        weather.addView(line(72, 30));
        weather.addView(text(parts[0].replace("C", ""), 60, 0xFFFFFFFF, light));
        LinearLayout side = new LinearLayout(ctx);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(px(18), 0, 0, 0);
        side.addView(text(parts.length > 1 ? parts[1] : now[1], 28, 0xFFFFFFFF, regular));
        LinearLayout more = new LinearLayout(ctx);
        more.setGravity(Gravity.CENTER_VERTICAL);
        if (tomorrow != null) {
            String[] hiLo = tomorrow[2].replace("°", "").split(" / ");
            if (hiLo.length == 2) more.addView(text("Mai " + hiLo[1] + "–" + hiLo[0] + "°", 24, DIM, regular));
        }
        if (air != null) {
            int aqi = 0;
            try {
                aqi = Integer.parseInt(air[1].replaceAll("\\D", ""));
            } catch (NumberFormatException notANumber) {
                // The text still says what the add-on sent.
            }
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(aqi <= 50 ? 0xFF7BD88F : aqi <= 100 ? 0xFFFFD54F : aqi <= 150 ? 0xFFFFA24D : aqi <= 200 ? 0xFFFF6B6B : 0xFFB57BFF);
            View dot = new View(ctx);
            dot.setBackground(g);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(px(14), px(14));
            dl.leftMargin = more.getChildCount() == 0 ? 0 : px(18);
            dl.rightMargin = px(8);
            more.addView(dot, dl);
            more.addView(text(air[1], 24, DIM, regular));
        }
        side.addView(more);
        weather.addView(side);
    }

    private LinearLayout item(String label, String value) {
        LinearLayout l = new LinearLayout(ctx);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.addView(text(label + "  ", 26, DIM, regular));
        TextView v = text(value, 26, 0xFFFFFFFF, medium);
        v.setFontFeatureSettings("tnum");
        l.addView(v);
        return l;
    }

    private View line(int height, int margin) {
        View v = new View(ctx);
        v.setBackgroundColor(0x38FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.max(1, px(2)), px(height));
        lp.leftMargin = lp.rightMargin = px(margin);
        lp.gravity = Gravity.CENTER_VERTICAL;
        v.setLayoutParams(lp);
        return v;
    }

    private TextView text(String s, int size, int colour, Typeface face) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit);
        t.setTextColor(colour);
        t.setTypeface(face);
        t.setSingleLine(true);
        t.setIncludeFontPadding(false);
        t.setPadding(0, px(3), 0, px(3));
        return t;
    }

    private int px(float v) {
        return Math.round(v * unit);
    }
}
