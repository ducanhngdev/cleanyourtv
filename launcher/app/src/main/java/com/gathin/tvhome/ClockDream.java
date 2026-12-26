package com.gathin.tvhome;

import android.service.dreams.DreamService;

/**
 * Screensaver: the launcher's thin clock and date on black, over a slow ambient glow (ClockScene).
 * No network, no images: cheap enough for a 1 GB TV. With home_info on it is SeasonDream instead.
 */
public class ClockDream extends DreamService {

    private ClockScene scene;
    private SeasonDream season;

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
        Config cfg = Config.load(this);
        if (HomeInfo.available(this, cfg.homeInfo)) {
            season = new SeasonDream(this, cfg);
            setContentView(season);
            return;
        }
        setContentView(R.layout.dream_clock);
        ClockFormat.apply(getWindow().getDecorView(), cfg.clockFormat);
        scene = new ClockScene(getWindow().getDecorView());
        scene.useHomeWallpaper(this);
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        if (season != null) season.start();
        else scene.start();
    }

    @Override
    public void onDreamingStopped() {
        if (season != null) season.stop();
        else scene.stop();
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow() {
        if (scene != null) scene.stop();
        if (season != null) season.shutdown();
        super.onDetachedFromWindow();
    }
}
