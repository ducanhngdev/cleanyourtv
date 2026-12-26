package com.gathin.tvhome;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import androidx.core.graphics.PathParser;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Draws a Season's still backdrop in code, once, into one bitmap. Everything is laid out on a 1920 x 1080 board. */
final class SeasonArt {
    static final float W = 1920, H = 1080;
    private static final int GOLD = 0xFFFFD35C;

    private final Canvas c;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random r = new Random(77);
    private final Map<String, Path> paths = new HashMap<>();
    /** Opacity of whatever is drawn next. */
    private float alpha = 1;
    private RectF quiet;

    SeasonArt(Canvas c) {
        this.c = c;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    static Bitmap backdrop(Season s, int width, int height) {
        return backdrop(s, width, height, null);
    }

    /** quiet (board pixels) gets none of winter's still flakes: words go there. */
    static Bitmap backdrop(Season s, int width, int height, RectF quiet) {
        Bitmap b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(width / W, height / H);
        SeasonArt art = new SeasonArt(c);
        art.quiet = quiet;
        art.scene(s);
        Bitmap gpu = b.copy(Bitmap.Config.HARDWARE, false);   // one copy in GPU memory, as WallpaperPlayer's
        if (gpu == null) return b;
        b.recycle();
        return gpu;
    }

    private void scene(Season s) {
        p.setShader(s.glowY > 0
                ? new RadialGradient(W / 2, H * s.glowY, 1100, s.bg, null, Shader.TileMode.CLAMP)
                : new LinearGradient(0, 0, W * 0.15f, H, s.bg, null, Shader.TileMode.CLAMP));
        p.setDither(true);
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);
        switch (s) {
            case TET: tet(); break;
            case TRUNG_THU: midAutumn(); break;
            case QUOC_KHANH: nationalDay(); break;
            case DONG: winter(); break;
            case XUAN: spring(); break;
            case HE: summer(); break;
            case THU: autumn(); break;
            default: break;
        }
    }

    private void tet() {
        drum(960, 560, 2.6f, 0.13f);
        branch(0xFFFF9DBB, 0xFFFFE28A, 0, false);
        branch(0xFFFFD23F, 0xFFD9641C, 0xFF5B8F3A, true);
        lantern(1150, 0, 0.9f);
        lantern(1275, 34, 1);
        lantern(52, 600, 0.8f);
        lantern(1868, 630, 0.8f);
    }

    private void nationalDay() {
        drum(960, 560, 2.6f, 0.16f);
        star(1240, 84, 66, 0xFFFFDF3D);
        for (int i = 0; i < 24; i++) {
            float x = 20 + i * 82, y = (float) Math.abs(Math.sin(i * Math.PI / 6)) * 16;
            if (x >= 1140 && x <= 1330) continue;
            fill(0xFFE8231D);
            c.drawRect(x, y, x + 48, y + 32, p);
            stroke(0xFFFFDF3D, 1.5f);
            c.drawRect(x, y, x + 48, y + 32, p);
            star(x + 24, y + 16, 11, 0xFFFFDF3D);
        }
    }

    private void autumn() {
        int[] col = {0xFFD8412A, 0xFFE87A2B, 0xFFF0B13C, 0xFFB9331F};
        stroke("M1930 10Q1760 26 1520 4M1925 0Q1850 240 1905 600M-10 10Q160 26 400 4M-5 0Q70 240 15 600", 0xFF4A2412, 11);
        for (int i = 0; i < 9; i++) {
            leaf(1540 + i * 44, 8 + (i % 3) * 8, 0.75f, col[i % 4], i * 31 - 90);
            leaf(390 - i * 44, 8 + (i % 3) * 8, 0.75f, col[(i + 2) % 4], 90 - i * 31);
        }
        for (int i = 0; i < 8; i++) {
            leaf(1880 + (i % 2) * 22, 120 + i * 66, 1, col[(i + 1) % 4], i * 37 - 60);
            leaf(18 + (i % 2) * 24, 120 + i * 66, 1, col[i % 4], 60 - i * 37);
        }
    }

    private void winter() {
        for (int i = 0; i < 34; i++) {
            c.save();
            int x = r.nextInt(1920), y = r.nextInt(1040);
            // None behind the clock, date and weather, which have no panel under them.
            c.translate(x, y + (x < 1130 && y < 175 ? 175 : 0));
            float size = 10 + r.nextInt(24), shade = 0.35f + r.nextFloat() * 0.5f;
            if (quiet == null || !quiet.contains(x, y)) flake(size, shade);
            c.restore();
        }
        alpha = 0.55f;
        fill("M0 1000Q400 900 900 985T1920 940V1080H0Z", 0xFFDCECF7);
        alpha = 0.85f;
        fill("M0 1050Q600 975 1200 1045T1920 1020V1080H0Z", 0xFFFFFFFF);
        alpha = 1;
        float[][] trees = {{40, 960, 1}, {1868, 930, 1.2f}, {1795, 975, 0.7f}};
        for (float[] t : trees) {
            at(t[0], t[1], t[2]);
            fill("M0 -130L44 -60H-44ZM0 -90L56 -10H-56ZM0 -40L68 50H-68Z", 0xFF1F4C4D);
            fill("M0 -130L20 -98Q0 -88 -20 -98Z", 0xFFFFFFFF);
            c.restore();
        }
    }

    private void spring() {
        branch(0xFFFFFFFF, 0xFFF5A9C0, 0xFFA9DC6C, false);
        branch(0xFFFFE3EC, 0xFFF08AA9, 0xFFA9DC6C, true);
        float[][] swallows = {{1170, 70, 1}, {1270, 118, 0.7f}, {1335, 56, 0.55f}};
        for (float[] s : swallows) {
            at(s[0], s[1], s[2]);
            fill("M-60 -18Q-24 -26 0 4Q24 -26 60 -18Q26 -6 12 16L22 40L0 24L-22 40L-12 16Q-26 -6 -60 -18Z", 0xFF12302A);
            c.restore();
        }
        stroke(0xFFB7E07A, 5);
        Path grass = new Path();
        for (int i = 0; i < 40; i++) {
            float x = i * 49 + r.nextInt(20);
            grass.moveTo(x, 1080);
            grass.quadTo(x + 6, 1050, x + 14 - r.nextInt(28), 1030 - r.nextInt(26));
        }
        c.drawPath(grass, p);
    }

    private void summer() {
        at(1235, 78, 1);
        fill(0xFFFFD94A);
        c.drawCircle(0, 0, 54, p);
        stroke(0xFFFFD94A, 8);
        for (int i = 0; i < 12; i++) {
            c.drawLine(0, -68, 0, -92, p);
            c.rotate(30);
        }
        c.restore();
        branch(0xFFFF5A3C, 0xFFFFD94A, 0xFF3F9B4B, false);
        alpha = 0.85f;
        fill("M60 330a34 34 0 0 1 -50 -20a30 30 0 0 1 24 -46a40 40 0 0 1 60 22a24 24 0 0 1 -6 44Z", 0xFFFFFFFF);
        alpha = 1;
        wave(1010, 34, 0xFF0F7FA6);
        alpha = 0.85f;
        wave(1050, 26, 0xFFE9FBFF);
        alpha = 1;
    }

    private void midAutumn() {
        for (int i = 0; i < 46; i++) {
            alpha = 0.4f + r.nextFloat() * 0.6f;
            fill(0xFFFFF6D8);
            c.drawCircle(r.nextInt(1920), r.nextInt(1000), 1.5f + r.nextFloat() * 3, p);
        }
        alpha = 0.18f;
        fill(0xFFFFE9A8);
        c.drawCircle(1240, 96, 104, p);
        alpha = 1;
        fill(0xFFFFE9A8);
        c.drawCircle(1240, 96, 78, p);
        fill(0xFFF0CF80);
        c.drawCircle(1215, 78, 13, p);
        c.drawCircle(1264, 112, 18, p);
        c.drawCircle(1258, 62, 8, p);
        float[][] lamps = {{50, 300, 1}, {1870, 250, 1.1f}, {1868, 690, 0.8f}};
        for (float[] l : lamps) {
            at(l[0], l[1], l[2]);
            stroke(0xFFFFBD59, 3);
            c.drawLine(0, -l[1] / l[2], 0, -58, p);
            stroke(0xFFFFBD59, 5);
            c.drawCircle(0, 0, 58, p);
            star(0, 0, 56, 0xFFE8392F);
            stroke(0xFFFFD98A, 4);
            c.drawPath(starPath(56), p);
            star(0, 0, 24, 0xFFFFD24A);
            stroke("M-8 58v44M8 58v44", 0xFFFF7B54, 5);
            c.restore();
        }
        alpha = 0.55f;
        fill("M-20 1080q20 -90 120 -70q40 -60 130 -20q90 -10 100 90ZM1560 1080q10 -80 110 -70q60 -60 140 -10q90 -10 130 80Z", 0xFF8D6B9C);
        alpha = 1;
    }

    // ---- shapes, shared with SeasonFx ----

    /** A five-petal flower around the origin: đào, mai, ban or phượng by its colours. */
    void flower(float size, int petal, int heart) {
        fill(petal);
        c.save();
        for (int i = 0; i < 5; i++) {
            oval(0, -size * 0.6f, size * 0.42f, size * 0.55f);
            c.rotate(72);
        }
        c.restore();
        fill(heart);
        c.drawCircle(0, 0, size * 0.24f, p);
    }

    /** A lá bàng or lá đa around the origin, about 80 tall. */
    void leaf(int colour) {
        fill("M0 -34C30 -34 34 0 0 40C-34 0 -30 -34 0 -34Z", colour);
        stroke("M0 -30V48M0 -10L14 -20M0 -10L-14 -20M0 8L14 -4M0 8L-14 -4", 0xFF5A2410, 3);
    }

    void flake(float size, float opacity) {
        alpha = opacity;
        stroke(0xFFFFFFFF, Math.max(1.5f, size / 11));
        c.save();
        for (int i = 0; i < 6; i++) {
            c.drawLine(0, 0, 0, -size, p);
            c.drawLine(0, -size * 0.55f, -size * 0.25f, -size * 0.8f, p);
            c.drawLine(0, -size * 0.55f, size * 0.25f, -size * 0.8f, p);
            c.rotate(60);
        }
        c.restore();
        alpha = 1;
    }

    void oval(float x, float y, float rx, float ry) {
        c.drawOval(x - rx, y - ry, x + rx, y + ry, p);
    }

    void fill(int colour) {
        p.setStyle(Paint.Style.FILL);
        colour(colour);
    }

    void stroke(int colour, float width) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        colour(colour);
    }

    void fill(String svg, int colour) {
        fill(colour);
        c.drawPath(path(svg), p);
    }

    void stroke(String svg, int colour, float width) {
        stroke(colour, width);
        c.drawPath(path(svg), p);
    }

    Paint paint() {
        return p;
    }

    private void colour(int colour) {
        p.setColor(colour);
        p.setAlpha(Math.round((colour >>> 24) * alpha));
    }

    // PathParser is androidx.core's own (already in the APK through RecyclerView), marked internal to AndroidX.
    @SuppressLint("RestrictedApi")
    private Path path(String svg) {
        Path made = paths.get(svg);
        if (made == null) paths.put(svg, made = PathParser.createPathFromPathData(svg));
        return made;
    }

    private void at(float x, float y, float scale) {
        c.save();
        c.translate(x, y);
        c.scale(scale, scale);
    }

    private void leaf(float x, float y, float scale, int colour, float angle) {
        at(x, y, scale);
        c.rotate(angle);
        leaf(colour);
        c.restore();
    }

    private void star(float x, float y, float size, int colour) {
        at(x, y, 1);
        fill(colour);
        c.drawPath(starPath(size), p);
        c.restore();
    }

    private static Path starPath(float size) {
        Path s = new Path();
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 - Math.PI / 2;
            float q = i % 2 == 1 ? size * 0.42f : size;
            if (i == 0) s.moveTo((float) (q * Math.cos(a)), (float) (q * Math.sin(a)));
            else s.lineTo((float) (q * Math.cos(a)), (float) (q * Math.sin(a)));
        }
        s.close();
        return s;
    }

    private void wave(float y, float up, int colour) {
        Path w = new Path();
        w.moveTo(0, y);
        for (int x = 0; x < 1920; x += 240) {
            w.quadTo(x + 60, y - up, x + 120, y);
            w.quadTo(x + 180, y + up, x + 240, y);
        }
        w.lineTo(1920, 1080);
        w.lineTo(0, 1080);
        w.close();
        fill(colour);
        c.drawPath(w, p);
    }

    /** A flowering branch in the top right corner, or mirrored into the top left one. */
    private void branch(int petal, int heart, int leaf, boolean mirrored) {
        float[][] pts = {{1905, 50, 34}, {1846, 14, 28}, {1770, 8, 30}, {1690, 10, 24}, {1610, 4, 28}, {1884, 150, 36},
                {1862, 236, 28}, {1896, 330, 34}, {1868, 420, 24}, {1540, 6, 20}, {1900, 520, 26}};
        c.save();
        if (mirrored) c.scale(-1, 1, W / 2, 0);
        stroke("M1930 10Q1760 22 1520 0M1925 0Q1850 220 1905 560M1780 12Q1720 30 1660 24", 0xFF5A3422, 10);
        for (int i = 0; i < pts.length; i++) {
            float x = pts[i][0], y = pts[i][1];
            if (leaf != 0) {
                c.save();
                c.rotate(i * 37 % 90, x + 20, y + 22);
                fill(leaf);
                oval(x + 20, y + 22, 24, 10);
                c.restore();
            }
            at(x, y, 1);
            flower(pts[i][2], petal, heart);
            c.restore();
        }
        c.restore();
    }

    private void lantern(float x, float drop, float scale) {
        c.save();
        c.translate(x, 0);
        stroke(GOLD, 3);
        c.drawLine(0, 0, 0, drop, p);
        c.translate(0, drop);
        c.scale(scale, scale);
        fill(GOLD);
        c.drawRoundRect(-20, 0, 20, 10, 3, 3, p);
        fill(0xFFE5322B);
        oval(0, 44, 48, 37);
        stroke("M0 7V81M-24 12Q-46 44 -24 76M24 12Q46 44 24 76", 0xFFFF8A5C, 3);
        fill(GOLD);
        c.drawRoundRect(-20, 78, 20, 88, 3, 3, p);
        stroke("M-9 88v34M0 88v42M9 88v34", GOLD, 4);
        c.restore();
    }

    /** The face of a trống đồng Đông Sơn. */
    private void drum(float x, float y, float scale, float opacity) {
        at(x, y, scale);
        alpha = opacity;
        stroke(GOLD, 4);
        for (int q : new int[] {60, 120, 132, 190, 202, 260, 300}) c.drawCircle(0, 0, q, p);
        for (int i = 0; i < 48; i++) {
            c.drawLine(0, -138, 0, -184, p);
            c.drawLine(-6, -208, 6, -254, p);
            c.rotate(7.5f);
        }
        Path sun = new Path();
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI / 14;
            int q = i % 2 == 1 ? 24 : 58;
            if (i == 0) sun.moveTo(0, -58);
            else sun.lineTo((float) (q * Math.sin(a)), (float) (-q * Math.cos(a)));
        }
        sun.close();
        fill(GOLD);
        c.drawPath(sun, p);
        alpha = 1;
        c.restore();
    }
}
