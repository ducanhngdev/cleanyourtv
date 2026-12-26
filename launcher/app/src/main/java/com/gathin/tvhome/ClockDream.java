package com.gathin.tvhome;

import android.service.dreams.DreamService;

/**
 * Screensaver: the launcher's thin clock and date on black, over a slow ambient glow (ClockScene).
 * No network, no images: cheap enough for a 1 GB TV.
 */
public class ClockDream extends DreamService {

    private ClockScene scene;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the theme's locale, as ClockActivity
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);   // any key wakes the TV back to where it was
        setFullscreen(true);
        setScreenBright(false);
        setContentView(R.layout.dream_clock);
        ClockFormat.apply(getWindow().getDecorView(), Config.load(this).clockFormat);
        scene = new ClockScene(getWindow().getDecorView());
        scene.useHomeWallpaper(this);
        addLunarDate();
    }

    /**
     * With home_info on, the lunar date in the season's accent takes the date's place, and the smaller clock keeps
     * to the lower half: faces in family photos sit high. Written once per dream.
     */
    private void addLunarDate() {
        Config cfg = Config.load(this);
        if (!HomeInfo.available(this, cfg.homeInfo)) return;
        int offset = Lunar.offsetFor(cfg.lunarUtcOffset, java.util.Locale.getDefault());
        android.view.ViewGroup content = getWindow().getDecorView().findViewById(R.id.dreamContent);
        // Over a bright photo the thin clock and date need a shadow.
        content.setPivotX(0);
        content.setPivotY(0);
        content.setScaleX(0.8f);
        content.setScaleY(0.8f);
        shadow(content);
        content.getChildAt(content.getChildCount() - 1).setVisibility(android.view.View.GONE);
        android.widget.TextView lunar = new android.widget.TextView(this);
        lunar.setText(Season.lunarDay(java.time.LocalDate.now(), offset));
        lunar.setTextSize(24);
        lunar.setPadding(Math.round(6 * getResources().getDisplayMetrics().density), 0, 0, 0);
        shadow(lunar);
        lunar.setTextColor(HomeInfo.season(this, offset).accent);
        content.addView(lunar);
        scene.lowerHalf = true;
    }

    private static void shadow(android.view.View v) {
        if (v instanceof android.widget.TextView) {
            ((android.widget.TextView) v).setShadowLayer(12, 0, 3, 0xB3000000);
            ((android.widget.TextView) v).setTextColor(0xFFFFFFFF);
        } else if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) shadow(g.getChildAt(i));
        }
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        scene.start();
    }

    @Override
    public void onDreamingStopped() {
        scene.stop();
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow() {
        if (scene != null) scene.stop();
        super.onDetachedFromWindow();
    }
}
