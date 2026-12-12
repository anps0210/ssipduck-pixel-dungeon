package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;

/** All cue positions and flight durations are seconds on the non-looping music stream. */
public final class RemiliaRage {
    public static final int ENTRY_HP = 0;
    public static final String TRACK = Assets.Music.REMILIA_OUTRO;
    public static final float MOON_FADE = 8, RISE = 10, CENTERED = 15;
    public static final float CONVERGE = 21, FLIGHT = 1.25f, EMIT_INTERVAL = .019f;
    public static final float FIRST_ARRIVAL = CONVERGE + FLIGHT, FULL_HP = 30;
    public static final float SPIN = 33, AIMED = 33.68f, THROW = 33.77f, IMPACT = 34;
    public static final float CENTER_X = .5f, CENTER_Y = .5f, MOON_SIZE = .52f;
    public static final float SILHOUETTE_SIZE = .48f, RING_SIZE = 16;
    public static final float SPEAR_INITIAL = .12f, SPEAR_CHARGED = 1.05f, SPEAR_FINAL = 3;
    public static final float DAMAGE_RATIO = .5f, SHAKE = 5, SHAKE_SECONDS = .55f;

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
