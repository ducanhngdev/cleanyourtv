package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.List;

/**
 * This month as a glass panel: solar day big, lunar day under it (the 1st as "1/11"), the accent on hoàng đạo days and
 * behind today, then the next lunar days with their countdown. Computed on the TV, no network. The weeks share
 * whatever height the panel leaves them, so nothing is ever pushed out of it.
 * ponytail: Vietnamese words only, like HomeInfo; strings in resources if this ever goes upstream.
 */
final class MonthCalendar {
    private MonthCalendar() {}

    private static final String[] WEEK = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
    private static final int DIM = 0xB3FFFFFF, SUNDAY = 0xFFFFAAA0;

    /** upcoming is Upcoming.next's rows; a six-week month has room for the first and the last only. */
    static View build(Context ctx, LocalDate today, int utcOffset, Season season, float unit, List<String[]> upcoming) {
        Typeface regular = Typeface.create(ctx.getString(R.string.font_regular), Typeface.NORMAL);
        Typeface medium = Typeface.create(ctx.getString(R.string.font_medium), Typeface.NORMAL);
        LocalDate first = today.withDayOfMonth(1);
        int lead = first.getDayOfWeek().getValue() - 1;   // Monday first
        int weeks = (lead + today.lengthOfMonth() + 6) / 7;

        LinearLayout p = new LinearLayout(ctx);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setBackground(HomeInfo.glass(season, 32 * unit, unit));
        int side = Math.round(30 * unit), top = Math.round(20 * unit);
        p.setPadding(side, top, side, Math.round(14 * unit));

        int[] l = Lunar.fromSolar(today.getDayOfMonth(), today.getMonthValue(), today.getYear(), utcOffset);
        LinearLayout title = new LinearLayout(ctx);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.addView(text(ctx, "Tháng " + today.getMonthValue() + " · " + today.getYear(), 30 * unit, 0xFFFFFFFF, medium), wide());
        title.addView(text(ctx, "Năm " + Season.yearName(l[2]), 25 * unit, season.accent, regular));
        p.addView(title);

        LinearLayout head = new LinearLayout(ctx);
        head.setPadding(0, Math.round(10 * unit), 0, Math.round(4 * unit));
        for (int i = 0; i < 7; i++) {
            TextView h = text(ctx, WEEK[i], 22 * unit, i == 6 ? SUNDAY : DIM, medium);
            h.setGravity(Gravity.CENTER);
            head.addView(h, wide());
        }
        p.addView(head);

        LocalDate d = first.minusDays(lead);
        for (int w = 0; w < weeks; w++) {
            LinearLayout line = new LinearLayout(ctx);
            for (int i = 0; i < 7; i++, d = d.plusDays(1)) {
                LinearLayout cell = new LinearLayout(ctx);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
                lp.leftMargin = lp.rightMargin = Math.round(4 * unit);
                line.addView(cell, lp);
                if (d.getMonthValue() != today.getMonthValue()) continue;   // the days around the month stay empty
                boolean now = d.equals(today);
                int[] ld = Lunar.fromSolar(d.getDayOfMonth(), d.getMonthValue(), d.getYear(), utcOffset);
                boolean good = Lunar.hoangDao(ld[1], Lunar.jdFromDate(d.getDayOfMonth(), d.getMonthValue(), d.getYear()));
                TextView solar = text(ctx, String.valueOf(d.getDayOfMonth()), 28 * unit, now ? season.on : i == 6 ? SUNDAY : 0xFFFFFFFF, now ? medium : regular);
                solar.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.addView(solar);
                TextView lunar = text(ctx, ld[0] == 1 ? "1/" + ld[1] : String.valueOf(ld[0]), 20 * unit,
                        now ? season.on : good ? season.accent : DIM, ld[0] == 1 || good ? medium : regular);
                lunar.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.addView(lunar);
                if (now) {
                    GradientDrawable g = new GradientDrawable();
                    g.setColor(season.accent);
                    g.setCornerRadius(14 * unit);
                    cell.setBackground(g);
                }
            }
            p.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        }

        View hr = new View(ctx);
        hr.setBackgroundColor(0x30FFFFFF);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Math.round(2 * unit)));
        hl.topMargin = hl.bottomMargin = Math.round(8 * unit);
        p.addView(hr, hl);
        for (int i = 0; i < upcoming.size(); i++) {
            if (weeks > 5 && i > 0 && i < upcoming.size() - 1) continue;
            String[] u = upcoming.get(i);
            LinearLayout line = new LinearLayout(ctx);
            line.setPadding(0, Math.round(6 * unit), 0, Math.round(6 * unit));
            line.addView(text(ctx, u[1], 27 * unit, 0xFFFFFFFF, regular), wide());
            line.addView(text(ctx, u[2], 27 * unit, "1".equals(u[3]) ? season.accent : 0xFFFFFFFF, medium));
            p.addView(line);
        }
        return p;
    }

    private static LinearLayout.LayoutParams wide() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
    }

    private static TextView text(Context ctx, String s, float size, int colour, Typeface face) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        t.setTextColor(colour);
        t.setTypeface(face);
        t.setSingleLine(true);
        t.setIncludeFontPadding(false);
        t.setFontFeatureSettings("tnum");
        return t;
    }
}
