package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * A Season in motion, full screen and never focusable: either the light fall behind Home's panels (start, stop) or the
 * five-second greeting over everything (greet, dismiss). Particles are drawn from small bitmaps made once, on the
 * 1920 x 1080 board SeasonArt uses.
 */
final class SeasonFx extends View {
    private static final float GREET_S = 5, FADE_IN_S = 0.4f, FADE_OUT_S = 0.7f;

    /** One kind of particle: how many fall behind Home and in the greeting, and how fast (up when negative). */
    private enum Kind {
        DAO(12, 46, 75, 18), MAI(5, 16, 85, 24), LIXI(0, 11, 150, 44), TUYET(40, 110, 70, 20), MUA(30, 80, 620, 34),
        BAN(12, 44, 70, 24), PHUONG(9, 32, 90, 28), DEN(7, 22, -62, 66), DA(5, 14, 80, 52), BANG(8, 28, 95, 52), VANG(12, 46, 70, 18);

        final int behind, greeting, speed, half;

        Kind(int behind, int greeting, int speed, int half) {
            this.behind = behind;
            this.greeting = greeting;
            this.speed = speed;
            this.half = half;
        }

        /** Rain and sky lanterns go straight; the rest sway and turn. */
        boolean straight() {
            return this == MUA || this == DEN;
        }
    }

    private static final class Bit {
        Kind kind;
        Bitmap look;
        int seed;
        float x, y, scale, angle, spin, pace;
    }

    /** One firework: every spark shares its colour, age and pull, so it is a single drawLines. */
    private static final class Burst {
        float age, life, pull;
        int colour;
        float[] x, y, vx, vy, lines;
    }

    private static final class Rocket {
        float x, y, top;
        int n;
    }

    private final Season season;
    private final Random rnd = new Random();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    /** Faint in here, behind words with no panel under them: Home's clock, date and weather unless set. */
    final RectF quiet = new RectF(-1000, -1000, 1120, 150);
    private final List<Bit> bits = new ArrayList<>();
    private final List<Burst> bursts = new ArrayList<>();
    private final List<Rocket> rockets = new ArrayList<>();
    private final Bitmap[][] looks = new Bitmap[Kind.values().length][];
    private Bitmap kite;
    private String[] wish;
    private Runnable done;
    private boolean running, greeting, dismissed, skip;
    private float time, age, nextRocket;
    private long last;
    /** Every other display frame: about 30 a second is enough for a slow fall and leaves the GPU to the focus moves. */
    private final Runnable halfRate = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            skip = !skip;
            if (!skip) invalidate();
            postOnAnimation(this);
        }
    };

    SeasonFx(Context ctx, Season season) {
        super(ctx);
        this.season = season;
        setFocusable(false);
        setClickable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        paint.setStrokeCap(Paint.Cap.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
    }

    /** The light fall behind Home; keeps its particles where they were across a stop. */
    void start() {
        if (running) return;
        if (bits.isEmpty()) fill(false);
        if (bits.isEmpty()) return;
        running = true;
        last = 0;
        postOnAnimation(halfRate);
    }

    void stop() {
        running = false;
        removeCallbacks(halfRate);
    }

    /** Five seconds over everything, then done. */
    void greet(String[] wish, Runnable done) {
        this.wish = wish;
        this.done = done;
        greeting = running = true;
        fill(true);
        last = 0;
        invalidate();
    }

    /** A key: fade out at once. */
    void dismiss() {
        dismissed = true;
        age = Math.max(age, GREET_S - FADE_OUT_S / 2);
    }

    /** The greeting is up and has not been dismissed: the next key belongs to it. */
    boolean catchesKeys() {
        return greeting && running && !dismissed;
    }

    private Kind[] kinds() {
        switch (season) {
            case TET: return new Kind[] {Kind.DAO, Kind.MAI, Kind.LIXI};
            case TRUNG_THU: return new Kind[] {Kind.DEN, Kind.DA};
            case DONG: return new Kind[] {Kind.MUA, Kind.TUYET};
            case XUAN: return new Kind[] {Kind.MUA, Kind.BAN};
            case HE: return new Kind[] {Kind.PHUONG};
            case THU: return new Kind[] {Kind.VANG, Kind.BANG};
            default: return new Kind[0];
        }
    }

    private void fill(boolean greet) {
        for (Kind k : kinds()) {
            int n = greet ? k.greeting : k.behind;
            for (int i = 0; i < n; i++) {
                Bit b = new Bit();
                b.kind = k;
                Bitmap[] l = looks(k);
                b.look = l[i % l.length];
                b.seed = i;
                b.x = rnd.nextFloat() * SeasonArt.W;
                // The greeting starts partly above (or below) the screen, so it arrives instead of being there.
                b.y = greet ? rnd.nextFloat() * 1300 - (k.speed < 0 ? 0 : 260) : rnd.nextFloat() * SeasonArt.H;
                b.scale = 0.7f + rnd.nextFloat() * 0.7f;
                b.angle = rnd.nextFloat() * 360;
                b.spin = (rnd.nextFloat() - 0.5f) * 115;
                b.pace = 0.6f + rnd.nextFloat() * 0.8f;
                bits.add(b);
            }
        }
    }

    private Bitmap[] looks(Kind k) {
        Bitmap[] made = looks[k.ordinal()];
        if (made != null) return made;
        int n = k == Kind.TUYET ? 5 : k == Kind.BAN ? 4 : k == Kind.PHUONG || k == Kind.BANG || k == Kind.DAO ? 3
                : k == Kind.DA || k == Kind.VANG ? 2 : 1;
        made = new Bitmap[n];
        for (int i = 0; i < n; i++) {
            Bitmap b = Bitmap.createBitmap(k.half * 2, k.half * 2, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.translate(k.half, k.half);
            look(new SeasonArt(c), c, k, i);
            made[i] = b;
        }
        return looks[k.ordinal()] = made;
    }

    private static void look(SeasonArt a, Canvas c, Kind k, int i) {
        switch (k) {
            case DAO:
                a.fill("M0 -13C16 -12 13 12 0 14C-13 12 -16 -12 0 -13Z", i == 0 ? 0xFFFFC4D6 : 0xFFFF9DBB);
                break;
            case MAI:
                a.flower(17, 0xFFFFD23F, 0xFFD9641C);
                break;
            case LIXI:
                a.fill(0xFFE3231C);
                c.drawRoundRect(-24, -34, 24, 34, 6, 6, a.paint());
                a.stroke(0xFFFFD35C, 3);
                c.drawRoundRect(-24, -34, 24, 34, 6, 6, a.paint());
                a.stroke("M-24 -30L0 -10L24 -30", 0xFFFFD35C, 3);
                a.fill(0xFFFFD35C);
                a.oval(0, 10, 11, 11);
                a.fill(0xFFE3231C);
                c.drawRect(-4, 6, 4, 14, a.paint());
                break;
            case TUYET:
                if (i == 0) {
                    a.flake(16, 0.87f);
                } else {
                    a.fill(0xDDFFFFFF);
                    a.oval(0, 0, 5, 5);
                }
                break;
            case MUA:
                a.stroke(0x55FFFFFF, 2);
                c.drawLine(3, -15, -2, 15, a.paint());
                break;
            case BAN:
                if (i == 0) {
                    a.flower(16, 0xFFFFFFFF, 0xFFF08AA9);
                } else {
                    a.fill(0xFFFFF4F8);
                    a.oval(0, 0, 8, 14);
                }
                break;
            case PHUONG:
                if (i == 0) {
                    a.flower(20, 0xFFFF4A2E, 0xFFFFD94A);
                } else {
                    a.fill(0xFFFF4A2E);
                    a.oval(0, 0, 9, 14);
                }
                break;
            case DEN: {
                Paint glow = new Paint();
                glow.setShader(new RadialGradient(0, 0, 64, 0x88FFB34D, 0x00FFB34D, Shader.TileMode.CLAMP));
                c.drawCircle(0, 0, 64, glow);
                a.fill("M-17 20C-34 -16 -24 -44 0 -44C24 -44 34 -16 17 20Z", 0xFFFF9A3D);
                a.fill(0xFFFFF0B0);
                a.oval(0, 12, 12, 12);
                break;
            }
            case DA:
                a.leaf(i == 0 ? 0xFFC89A3C : 0xFF8AA04A);
                break;
            case BANG:
                a.leaf(i == 0 ? 0xFFD8412A : i == 1 ? 0xFFE87A2B : 0xFFB9331F);
                break;
            default:
                a.fill(i == 0 ? 0xFFE8A02F : 0xFFF6C04A);
                a.oval(0, 0, 6, 14);
                break;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        if (!running && greeting) return;
        long now = SystemClock.uptimeMillis();
        // A slow frame moves things on by at most 50 ms: they pause rather than jump.
        float dt = last == 0 || !running ? 0 : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        time += dt;
        age += dt;
        float shown = 1;
        if (greeting) {
            if (age >= GREET_S) {
                running = false;
                Runnable r = done;
                done = null;
                if (r != null) post(r);
                return;
            }
            shown = Math.min(1, Math.min(age / FADE_IN_S, (GREET_S - age) / FADE_OUT_S));
        }
        c.save();
        c.scale(getWidth() / SeasonArt.W, getHeight() / SeasonArt.H);
        if (greeting && wish != null) {
            c.drawColor((Math.round(168 * shown) << 24) | (season == Season.TRUNG_THU ? 0x0C082C : season.holiday() ? 0x280206 : season.glass & 0xFFFFFF));
        }
        if (season == Season.HE) {
            if (greeting) kite(c, 300 + age * 260, 560 - age * 60, 1.7f, shown);
            else kite(c, 1374, 62, 0.42f, 1);
        }
        paint.setAlpha(Math.round(255 * shown));
        for (Bit b : bits) fall(c, b, dt);
        if (greeting && (season == Season.TET || season == Season.QUOC_KHANH)) fireworks(c, dt, shown);
        if (greeting && wish != null) wish(c, shown);
        c.restore();
        if (greeting) postInvalidateOnAnimation();
    }

    private void fall(Canvas c, Bit b, float dt) {
        b.y += b.kind.speed * b.pace * dt;
        if (!b.kind.straight()) {
            b.x += (float) Math.sin(time * b.pace + b.seed) * 32 * dt;
            b.angle += b.spin * dt;
        }
        if (!greeting) {
            if (b.y > 1140) b.y = -60;
            else if (b.y < -90) b.y = 1130;
        }
        if (b.y < -90 || b.y > 1150) return;
        if (!greeting) {
            float clear = Math.max(Math.max(quiet.left - b.x, b.x - quiet.right) / 90, Math.max(quiet.top - b.y, b.y - quiet.bottom) / 50);
            paint.setAlpha(Math.round(255 * Math.max(0.18f, Math.min(1, clear))));
        }
        float h = b.kind.half * b.scale;
        box.set(b.x - h, b.y - h, b.x + h, b.y + h);
        if (b.kind.straight()) {
            c.drawBitmap(b.look, null, box, paint);
            return;
        }
        c.save();
        c.rotate(b.angle, b.x, b.y);
        c.drawBitmap(b.look, null, box, paint);
        c.restore();
    }

    private void fireworks(Canvas c, float dt, float shown) {
        if (age < GREET_S - 1.7f && age >= nextRocket && !dismissed) {
            nextRocket = age + 0.3f;
            Rocket k = new Rocket();
            k.n = Math.round(age * 3.4f);
            k.x = 220 + k.n * 617 % 1480;
            k.y = SeasonArt.H;
            k.top = 170 + k.n * 131 % 260;
            rockets.add(k);
        }
        paint.setStrokeWidth(5);
        paint.setColor(0xFFFFE9A8);
        paint.setAlpha(Math.round(255 * shown));
        for (Iterator<Rocket> it = rockets.iterator(); it.hasNext(); ) {
            Rocket k = it.next();
            k.y -= 1150 * dt;
            c.drawLine(k.x, k.y, k.x, k.y + 46, paint);
            if (k.y > k.top) continue;
            bursts.add(burst(k));
            it.remove();
        }
        float drag = (float) Math.exp(-1.5 * dt);
        for (Iterator<Burst> it = bursts.iterator(); it.hasNext(); ) {
            Burst b = it.next();
            b.age += dt;
            float left = 1 - b.age / b.life;
            if (left <= 0) {
                it.remove();
                continue;
            }
            for (int i = 0; i < b.x.length; i++) {
                b.vx[i] *= drag;
                b.vy[i] = b.vy[i] * drag + b.pull * dt;
                b.x[i] += b.vx[i] * dt;
                b.y[i] += b.vy[i] * dt;
                b.lines[i * 4] = b.x[i];
                b.lines[i * 4 + 1] = b.y[i];
                b.lines[i * 4 + 2] = b.x[i] - b.vx[i] * 0.09f;
                b.lines[i * 4 + 3] = b.y[i] - b.vy[i] * 0.09f;
            }
            paint.setColor(b.colour);
            paint.setAlpha(Math.round(255 * left * shown));
            c.drawLines(b.lines, paint);
        }
    }

    /** Tết: round shells and falling willows. Quốc khánh: every other shell opens as a five-pointed star. */
    private Burst burst(Rocket k) {
        boolean national = season == Season.QUOC_KHANH, star = national && k.n % 2 == 0, willow = !star && k.n % 3 == 0;
        int[] colours = national ? new int[] {0xFFFFDF3D, 0xFFFF5A45}
                : new int[] {0xFFFFD35C, 0xFFFF6F91, 0xFF7FE0B0, 0xFFFF5A3C, 0xFFFFB84D};
        int n = star ? 100 : 90;
        Burst b = new Burst();
        b.colour = willow ? 0xFFFFD35C : colours[k.n % colours.length];
        b.life = star ? 1.9f : willow ? 2.3f : 1.5f;
        b.pull = star ? 35 : willow ? 130 : 80;
        b.x = new float[n];
        b.y = new float[n];
        b.vx = new float[n];
        b.vy = new float[n];
        b.lines = new float[n * 4];
        for (int i = 0; i < n; i++) {
            b.x[i] = k.x;
            b.y[i] = k.top;
            if (star) {
                float u = i * 10f / n, f = u % 1;
                int j = (int) u;
                b.vx[i] = 560 * (point(j, true) * (1 - f) + point(j + 1, true) * f);
                b.vy[i] = 560 * (point(j, false) * (1 - f) + point(j + 1, false) * f);
            } else {
                double a = i * 2 * Math.PI / n;
                float v = willow ? 180 + rnd.nextFloat() * 330 : (i % 3 == 0 ? 240 : 430) + rnd.nextFloat() * 90;
                b.vx[i] = (float) Math.cos(a) * v;
                b.vy[i] = (float) Math.sin(a) * v;
            }
        }
        return b;
    }

    private static float point(int j, boolean x) {
        double a = j * Math.PI / 5 - Math.PI / 2, q = j % 2 == 1 ? 0.42 : 1;
        return (float) (q * (x ? Math.cos(a) : Math.sin(a)));
    }

    private void wish(Canvas c, float shown) {
        text.setTypeface(Typeface.create("serif", Typeface.BOLD_ITALIC));
        text.setTextSize(132);
        text.setColor(season.holiday() ? 0xFFFFE08A : season.accent);
        text.setAlpha(Math.round(255 * shown));
        c.drawText(wish[0], SeasonArt.W / 2, 600, text);
        text.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        text.setTextSize(50);
        text.setColor(0xFFFFFFFF);
        text.setAlpha(Math.round(255 * shown));
        c.drawText(wish[1], SeasonArt.W / 2, 690, text);
    }

    /** Summer's diều sáo and its string, from one bitmap 480 x 520 with the kite's middle at 360, 80. */
    private void kite(Canvas c, float x, float y, float scale, float shown) {
        if (kite == null) {
            kite = Bitmap.createBitmap(480, 520, Bitmap.Config.ARGB_8888);
            Canvas k = new Canvas(kite);
            k.translate(360, 80);
            SeasonArt a = new SeasonArt(k);
            a.stroke("M0 10Q-60 260 -260 420", 0xAAFFFFFF, 2);
            a.fill("M-95 -6Q0 -74 95 -6Q0 30 -95 -6Z", 0xFFFF5A3C);
            a.fill("M-46 -20Q0 -50 46 -20Q0 8 -46 -20Z", 0xFFFFE066);
            a.fill("M-34 22Q0 64 34 22Q0 38 -34 22Z", 0xFFFF5A3C);
        }
        c.save();
        c.translate(x + (float) Math.sin(time * 0.9f) * 26, y + (float) Math.cos(time * 1.3f) * 12);
        c.rotate((float) Math.toDegrees(-0.25 + Math.sin(time) * 0.09));
        c.scale(scale, scale);
        paint.setAlpha(Math.round(255 * shown));
        box.set(-360, -80, 120, 440);
        c.drawBitmap(kite, null, box, paint);
        c.restore();
    }
}
