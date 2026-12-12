package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;

/** All cue positions and flight durations are seconds on the non-looping music stream. */
public final class RemiliaRage {
    public static final int ENTRY_HP = 0;
    public static final String TRACK = Assets.Music.REMILIA_OUTRO;
    public static final float MOON_FADE = 8, RISE = 10, CENTERED = 15;
    public static final float CONVERGE = 21, FLIGHT = 1.25f, EMIT_INTERVAL = .019f;
    public static final float FIRST_ARRIVAL = CONVERGE + FLIGHT, FULL_HP = 30;
    public static final float SPIN = 33, THROW = 33.96f, AIMED = THROW-.18f, IMPACT = THROW+.21f;
    public static final float FEED_RATE = 32, FEED_TRAVEL = .62f, WHITE_SHARE = .29f;
    public static final float BODY_Y = .12f, BODY_RANGE_X = .14f, BODY_RANGE_Y = .08f, FEED_CURVE = .29f;
    public static final float ANCHOR_X = 0, ANCHOR_Y = -.66f, MOON_SHIFT_X = 5;
    public static final float FORM_EXPONENT = .85f, GROW_EXPONENT = 1.15f;
    public static final float FORM_START = FIRST_ARRIVAL+FEED_TRAVEL;
    public static final float INVERT_END = .055f, FLASH_END = .24f;
    public static final float CENTER_X = .5f, CENTER_Y = .5f, MOON_SIZE = .52f;
    public static final float SILHOUETTE_SIZE = .48f, ORB_SIZE = 16;
    public static final float SPEAR_INITIAL = .12f, SPEAR_CHARGED = 1.05f, SPEAR_FINAL = 3;
    public static final float DAMAGE_RATIO = .5f, SHAKE = 5, SHAKE_SECONDS = .5f;

    // Percussive accents measured from remil2.mp3, in playback seconds.
    private static final float[] DRUM_HITS = {
        25.15f, 25.42f, 26.23f, 26.64f, 26.92f, 27.33f, 27.74f,
        28.01f, 28.28f, 28.42f, 28.83f, 29.10f, 29.37f, 29.51f, 29.92f
    };
    public static final float MOON_GROWTH = .33f, DRUM_ZOOM = .085f, DRUM_RED = .15f;

    public static float drumPulse(float t) {
        for (int i=DRUM_HITS.length-1;i>=0;i--) {
            float age = t-DRUM_HITS[i];
            if (age<0) continue;
            if (age>=.13f) return 0;
            return age<.02f ? smooth(age/.02f) : 1-smooth((age-.02f)/.11f);
        }
        return 0;
    }

    public static float progress(float time, float start, float end) {
        return Math.max(0, Math.min(1,(time-start)/(end-start)));
    }

    public static float smooth(float p) { return p*p*(3-2*p); }

    public static int health(float time, int initial, int max) {
        return initial + Math.round((max-initial)*progress(time,FIRST_ARRIVAL,FULL_HP));
    }

    public static int impactDamage(int hp) { return (int)Math.ceil(hp*DAMAGE_RATIO); }

    private RemiliaRage() {}
}
