package com.gathin.tvhome;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * home_info's screensaver: the season's backdrop and light fall, two family photos pegged to a string, and the clock,
 * dates and weather under them. With more than two photos one of the pair changes for a random other at each
 * wallpaper_rotation_minutes, left and right in turn. Sizes are on SeasonArt's 1920 x 1080 board.
 * ponytail: wallpaper_moods is ignored here; filter photos through WallpaperMood if a theme with home_info uses it.
 */
final class SeasonDream extends FrameLayout {
    private static final long MINUTE_MS = 60_000L;
    private static final int PRINT_W = 800, PRINT_H = 470, EDGE = 18, PEG = 34, TOP = 222;
    private static final float TILT = 2.5f;
    /** Where the clock and dates move about: nothing falls or stands bright behind them. */
    private static final RectF WORDS = new RectF(260, 700, 1660, 950);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE, d 'tháng' M", new Locale("vi"));

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Season season;
    private final float unit;
    private final int lunarOffset, rotationMinutes;
    private final Uri rows;
    private final List<File> photos;
    /** What hangs left and right; only the io thread touches it. */
    private final File[] hung;
    private final FrameLayout[] prints;
    private final FrameLayout line;
    private final LinearLayout words;
    private final TextView day, lunar, weather;
    private final ClockRefresh clockRefresh;
    private final SeasonFx fall;
    private int minutes, turn;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            minutes++;
            write();
            drift();
            if (rotationMinutes > 0 && minutes % rotationMinutes == 0 && photos.size() > prints.length) {
                hang(turn);
                turn = (turn + 1) % prints.length;
            }
            main.postDelayed(this, MINUTE_MS);
        }
    };

    SeasonDream(Context ctx, Config cfg) {
        super(ctx);
        lunarOffset = Lunar.offsetFor(cfg.lunarUtcOffset, Locale.getDefault());
        season = HomeInfo.season(ctx, lunarOffset);
        unit = HomeInfo.unit(ctx);
        rows = Uri.parse("content://" + cfg.homeInfo.trim() + "/rows");
        rotationMinutes = cfg.wallpaperRotationMinutes;
        photos = cfg.clockWallpaper ? new ArrayList<>(cfg.wallpapers) : new ArrayList<>();
        prints = new FrameLayout[Math.min(2, photos.size())];
        hung = new File[prints.length];

        ImageView back = new ImageView(ctx);
        back.setScaleType(ImageView.ScaleType.FIT_XY);
        setBackgroundColor(season.bg[season.bg.length - 1]);
        addView(back, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        int w = ctx.getResources().getDisplayMetrics().widthPixels, h = ctx.getResources().getDisplayMetrics().heightPixels;
        io.execute(() -> {
            Bitmap drawn = SeasonArt.backdrop(season, w, h, WORDS);
            main.post(() -> back.setImageBitmap(drawn));
        });
        fall = ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE).getBoolean(Season.FALL_KEY, true)
                ? new SeasonFx(ctx, season) : null;
        if (fall != null) {
            fall.quiet.set(WORDS);
            addView(fall, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        }

        line = new FrameLayout(ctx);
        line.setClipChildren(false);
        addView(line, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        if (prints.length > 0) line.addView(new Cord(ctx));
        for (int i = 0; i < prints.length; i++) {
            prints[i] = print(ctx);
            LayoutParams lp = new LayoutParams(px(PRINT_W), px(PRINT_H + PEG));
            lp.leftMargin = px(prints.length == 1 ? 560 : i == 0 ? 130 : 990);
            // One alone hangs from the middle, where the string is lowest.
            lp.topMargin = px(TOP - PEG + (prints.length == 1 ? 12 : 0));
            line.addView(prints[i], lp);
            prints[i].setRotation(tilt(i));
        }

        words = new LinearLayout(ctx);
        words.setGravity(Gravity.CENTER_VERTICAL);
        TextClock clock = new TextClock(ctx);
        style(clock, 150, 0xFFFFFFFF, R.string.font_extralight);
        clock.setFormat12Hour("h:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setLetterSpacing(-0.04f);
        words.addView(clock);
        View bar = new View(ctx);
        bar.setBackgroundColor(0x59FFFFFF);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(Math.max(1, px(2)), px(100));
        bl.leftMargin = bl.rightMargin = px(36);
        words.addView(bar, bl);
        LinearLayout side = new LinearLayout(ctx);
        side.setOrientation(LinearLayout.VERTICAL);
        LinearLayout first = new LinearLayout(ctx);
        day = style(new TextView(ctx), 38, 0xFFFFFFFF, R.string.font_regular);
        weather = style(new TextView(ctx), 38, 0xFFFFFFFF, R.string.font_regular);
        first.addView(day);
        first.addView(weather);
        side.addView(first);
        lunar = style(new TextView(ctx), 36, season.accent, R.string.font_regular);
        lunar.setPadding(0, px(8), 0, 0);
        side.addView(lunar);
        words.addView(side);
        LayoutParams wl = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL);
        wl.topMargin = px(prints.length == 0 ? 450 : 754);
        addView(words, wl);
        ClockFormat.apply(words, cfg.clockFormat);
        clockRefresh = new ClockRefresh(words);
        write();
        for (int i = 0; i < prints.length; i++) hang(i);
    }

    void start() {
        main.removeCallbacks(tick);
        main.postDelayed(tick, MINUTE_MS);
        clockRefresh.start();
        if (fall != null) fall.start();
    }

    void stop() {
        main.removeCallbacks(tick);
        clockRefresh.stop();
        if (fall != null) fall.stop();
    }

    void shutdown() {
        stop();
        io.shutdownNow();
        main.removeCallbacksAndMessages(null);
    }

    /** A random one of all that is not in hung; null when every one is. */
    static <T> T other(List<T> all, T[] hung, Random random) {
        List<T> free = new ArrayList<>(all);
        for (T h : hung) free.remove(h);
        return free.isEmpty() ? null : free.get(random.nextInt(free.size()));
    }

    /** Put another photo on this side; the one there stays when no other can be read. */
    private void hang(int side) {
        run(() -> {
            List<File> left = new ArrayList<>(photos);
            for (File next; (next = other(left, hung, random)) != null; left.remove(next)) {
                Bitmap b = ClockScene.decode(next, px(PRINT_W - 2 * EDGE), px(PRINT_H - 2 * EDGE), true);
                if (b == null) continue;
                hung[side] = next;
                Bitmap cut = WallpaperPlayer.cropToFrame(b, PRINT_W - 2 * EDGE, PRINT_H - 2 * EDGE);
                main.post(() -> show(side, cut));
                return;
            }
        });
    }

    private void show(int side, Bitmap photo) {
        FrameLayout p = prints[side];
        p.animate().alpha(0).setDuration(p.getAlpha() == 0 ? 0 : 700).withEndAction(() -> {
            ((ImageView) p.findViewById(android.R.id.icon)).setImageBitmap(photo);
            p.animate().alpha(1).setDuration(900).start();
            // Just pegged: it swings on the string and settles.
            float t = tilt(side);
            ObjectAnimator.ofFloat(p, View.ROTATION, t + 5, t - 3, t + 1.6f, t - 0.7f, t).setDuration(4200).start();
        }).start();
    }

    private static float tilt(int side) {
        return side == 0 ? -TILT : TILT;
    }

    /** The day's words, and every ten minutes the weather. */
    private void write() {
        LocalDate today = LocalDate.now();
        String d = DAY.format(today);
        day.setText(d.substring(0, 1).toUpperCase(Locale.ROOT) + d.substring(1));
        lunar.setText(Season.lunarDay(today, lunarOffset));
        if (minutes % 10 != 0) return;
        run(() -> {
            String now = "";
            try (Cursor c = getContext().getContentResolver().query(rows, null, null, null, null)) {
                while (c != null && c.moveToNext()) if ("weather".equals(c.getString(0))) {
                    now = c.getString(2);
                    break;
                }
            } catch (RuntimeException gone) {
                return;   // the add-on went away: what is shown stays
            }
            String text = now.isEmpty() ? "" : "  ·  " + now.replace("°C", "°").replace(" · ", "  ");
            main.post(() -> weather.setText(text));
        });
    }

    /** A few pixels every minute, so neither the prints' white edges nor the clock burn in. */
    private void drift() {
        line.animate().translationX(px(around(24))).translationY(px(around(14))).setDuration(4000).start();
        words.animate().alpha(0).setDuration(900).withEndAction(() -> {
            words.setTranslationX(px(around(150)));
            words.setTranslationY(px(around(20)));
            words.animate().alpha(1).setDuration(1200).start();
        }).start();
    }

    private float around(float most) {
        return (random.nextFloat() * 2 - 1) * most;
    }

    private void run(Runnable work) {
        try {
            io.execute(work);
        } catch (RejectedExecutionException shutDown) {
            // The dream is over.
        }
    }

    /** A white-edged print under its peg, turning about the peg; unseen until its photo is in. */
    private FrameLayout print(Context ctx) {
        FrameLayout p = new FrameLayout(ctx);
        LinearLayout paper = new LinearLayout(ctx);
        GradientDrawable white = new GradientDrawable();
        white.setColor(0xFFFFFFFF);
        white.setCornerRadius(px(6));
        paper.setBackground(white);
        paper.setPadding(px(EDGE), px(EDGE), px(EDGE), px(EDGE));
        ImageView photo = new ImageView(ctx);
        photo.setId(android.R.id.icon);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        paper.addView(photo, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        LayoutParams pl = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        pl.topMargin = px(PEG);
        // Clear pixels around the paper, in a layer of its own: a turned view's bare edge is drawn jagged.
        pl.leftMargin = pl.rightMargin = pl.bottomMargin = 2;
        p.setLayerType(LAYER_TYPE_HARDWARE, null);
        p.addView(paper, pl);
        View peg = new View(ctx);
        GradientDrawable wood = new GradientDrawable();
        wood.setColor(season.accent);
        wood.setCornerRadius(px(6));
        peg.setBackground(wood);
        p.addView(peg, new LayoutParams(px(28), px(64), Gravity.CENTER_HORIZONTAL));
        p.setPivotX(px(PRINT_W) / 2f);
        p.setPivotY(px(20));
        p.setAlpha(0);
        return p;
    }

    private <T extends TextView> T style(T t, int size, int colour, int font) {
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit);
        t.setTextColor(colour);
        t.setTypeface(Typeface.create(getContext().getString(font), Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        t.setShadowLayer(12 * unit, 0, 2 * unit, 0x99000000);
        return t;
    }

    private int px(float v) {
        return Math.round(v * unit);
    }

    /** The string, past both edges so the drift never shows its ends. */
    private static final class Cord extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        Cord(Context ctx) {
            super(ctx);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4);
            paint.setColor(0xB0FFFFFF);
            path.moveTo(-60, 108);
            path.quadTo(960, 300, 1980, 108);
        }

        @Override
        protected void onDraw(Canvas c) {
            c.scale(getWidth() / SeasonArt.W, getHeight() / SeasonArt.H);
            c.drawPath(path, paint);
        }
    }
}
