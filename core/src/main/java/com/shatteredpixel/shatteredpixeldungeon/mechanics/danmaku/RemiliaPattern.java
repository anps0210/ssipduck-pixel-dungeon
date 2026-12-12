package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;

/** Normal 1 tuning. Angles are degrees clockwise; times are seconds. */
public final class RemiliaPattern {
    public static final float FIRE = 6f, REST = .8f, HERO_RADIUS = 2f, HIT_GRACE = .8f;
    public static final float RAMP_UP = .1f, RAMP_DOWN = .2f, INPUT_GRACE = .045f;
    public static final int MOVE_TURNS = 5;
    public float idleScale = .30f;
    private static final int TILE = DungeonTilemap.SIZE;

    private static final class Stream {
        final int count;
        final float interval, rotation, offset;
        final BulletField.Type type;
        Stream(int count, float interval, float rotation, float offset, String sprite,
               float size, float radius, float tilesPerSecond, int damage) {
            this.count = count;
            this.interval = interval;
            this.rotation = rotation;
            this.offset = offset;
            type = new BulletField.Type("effects/remilia/"+sprite+".png", size, radius, tilesPerSecond*TILE, damage);
        }
    }
    private static final Stream[] STREAMS = {
        new Stream(6, 1.10f, 12, 0, "red_ring", 23, 7, 1.5f, 18),
        new Stream(6, .80f, -15, 30, "blue_large", 11, 3.5f, 2.5f, 10),
        new Stream(3, .24f, 9, 15, "red_small", 6, 1.5f, 3.5f, 6)
    };
    private final VampireIllusion spell = new VampireIllusion(VampireIllusion.ROWS);
    private final RedFanTransition transition = new RedFanTransition();
    private final ScarletMeister third = new ScarletMeister();
    private float thirdDelay;
    private boolean thirdActive;
    private volatile boolean reachedTransition;
    public final BulletField field = new BulletField(STREAMS[0].type, STREAMS[1].type, STREAMS[2].type,
            spell.ring, spell.seed, transition.ring, ScarletMeister.STREAMS[0].type,
            ScarletMeister.STREAMS[1].type, ScarletMeister.STREAMS[2].type);
    private volatile boolean spellActive;

    private boolean clearPending;

    public boolean inSpell() { return spellActive; }


    public boolean reachedTransition() { return reachedTransition; }
    public synchronized boolean transitionMove() { return thirdActive ? third.takeMoveOpportunity() : transition.takeMoveOpportunity(); }
    public synchronized boolean awaitingThirdAttack() { return reachedTransition && transition.finished() && !thirdActive; }

    synchronized boolean startThirdIfReady() {
        if (thirdActive || thirdDelay < RedFanTransition.THIRD_DELAY) return false;
        thirdActive = clearPending = true;
        return true;
    }

    public synchronized boolean observeHealth(int hp) {
        if (hp <= 0 || hp > VampireIllusion.START_HP) return false;
        if (hp <= RedFanTransition.START_HP) reachedTransition = true;
        if (spellActive) return false;
        spellActive = clearPending = true;
        return true;
    }

    // The scene drains this on the rendering thread before sampling the teleported boss.
    public synchronized boolean clearPreviousWave(BulletField.ClearEffect effect) {
        if (!clearPending) return false;
        field.clear(effect);
        clearPending = false;
        return true;
    }
    private final float[] next = new float[STREAMS.length], angles = new float[STREAMS.length];
    private float clock, scale = idleScale, actionGrace;

    public RemiliaPattern() {
        for (int i=0; i<angles.length; i++) angles[i] = STREAMS[i].offset;
    }

    // Subdivide both moving centers as well as bullets, including frames spanning a volley.
    public synchronized void advance(float elapsed, boolean acting, float hx, float hy, float endX, float endY,
                                     float bx, float by, float bossEndX, float bossEndY, int width, int height) {
        if (elapsed <= 0) return;
        clearPreviousWave(null);
        int steps = (int)Math.ceil(elapsed*120);
        float real = elapsed/steps;
        for (int s=0; s<steps; s++) {
            float f = (float)s/steps, g = (float)(s+1)/steps;
            actionGrace = acting ? INPUT_GRACE : Math.max(0, actionGrace-real);
            float target = actionGrace > 0 ? 1f : idleScale;
            float ramp = target > scale ? RAMP_UP : RAMP_DOWN;
            float change = idleScale == 1f ? 1f : real*(1-idleScale)/ramp;
            scale += Math.max(-change, Math.min(change, target-scale));
            float dt = real*scale;
            if (reachedTransition) {
                float x = bx+(bossEndX-bx)*f, y = by+(bossEndY-by)*f;
                float px = hx+(endX-hx)*f, py = hy+(endY-hy)*f;
                spell.samplePlayer(x,y,px,py);
                if (thirdActive) third.advance(field,dt,x,y,px,py);
                else if (transition.finished()) thirdDelay = Math.min(RedFanTransition.THIRD_DELAY, thirdDelay+dt);
                else transition.advance(field,dt,x,y,px,py);
            } else if (spellActive) {
                spell.emit(field, dt, bx+(bossEndX-bx)*f, by+(bossEndY-by)*f,
                        hx+(endX-hx)*f, hy+(endY-hy)*f);
            } else if (clock < FIRE) {
                for (int i=0; i<STREAMS.length; i++) {
                    if (clock + .00001f < next[i] || next[i] >= FIRE-.00001f) continue;
                    Stream e = STREAMS[i];
                    for (int n=0; n<e.count; n++) {
                        field.spawn(i, bx+(bossEndX-bx)*f, by+(bossEndY-by)*f, angles[i]+360f*n/e.count);
                    }
                    angles[i] = (angles[i]+e.rotation)%360;
                    next[i] += e.interval;
                }
            }
            field.advance(dt, real, hx+(endX-hx)*f, hy+(endY-hy)*f,
                    hx+(endX-hx)*g, hy+(endY-hy)*g, HERO_RADIUS, HIT_GRACE, width, height);
            clock += dt;
            if (clock >= FIRE+REST) {
                clock -= FIRE+REST;
                java.util.Arrays.fill(next, 0);
            }
        }
    }
    // Add phase-four emitters here. Inventory does not pause this simulation.
    public synchronized void advanceRagePattern(float musicPosition, float dt, float hx, float hy,
            float endX, float endY, float bossX, float bossY, int width, int height) {
        field.advance(dt,dt,hx,hy,endX,endY,HERO_RADIUS,HIT_GRACE,width,height);
    }

    public synchronized void discard() {
        field.clear(null);
        field.immunity = 0;
        clearPending = false;
    }

    public synchronized Bundle save() {
        Bundle out = new Bundle();
        field.save(out);
        out.put("vampire_illusion",spellActive);
        out.put("wave_clear",clearPending);
        spell.save(out);
        out.put("red_fan_started",reachedTransition);
        if (reachedTransition) transition.save(out);
        out.put("third_delay",thirdDelay);
        out.put("third_active",thirdActive);
        if (thirdActive) third.save(out);
        out.put("clock", clock); out.put("scale", scale); out.put("grace", actionGrace);
        out.put("next", next); out.put("angles", angles);
        return out;
    }
    public synchronized void load(Bundle in) {
        field.load(in);
        spellActive = in.getBoolean("vampire_illusion");
        clearPending = in.getBoolean("wave_clear");
        if (spellActive) spell.load(in);
        reachedTransition = in.getBoolean("red_fan_started");
        if (reachedTransition) transition.load(in);
        thirdDelay = in.getFloat("third_delay");
        thirdActive = in.getBoolean("third_active");
        if (thirdActive) third.load(in);
        clock = in.getFloat("clock"); scale = in.getFloat("scale"); actionGrace = in.getFloat("grace");
        System.arraycopy(in.getFloatArray("next"), 0, next, 0, next.length);
        System.arraycopy(in.getFloatArray("angles"), 0, angles, 0, angles.length);
    }
}
