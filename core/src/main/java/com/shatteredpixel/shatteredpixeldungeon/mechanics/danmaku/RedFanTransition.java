package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Bundle;

/** Bridge to the third attack. All timing here is in scaled bullet seconds. */
final class RedFanTransition {
    static final int START_HP = 600, SHOTS = 15, CYCLES = 5;
    static final float SPREAD = 140, INTERVAL = .35f, FIRE = 3.5f, REST = .5f;
    static final float THIRD_DELAY = 3, TILES_PER_SECOND = 6, SIZE = 23, RADIUS = 7;
    static final int DAMAGE = 18, TYPE = 5;

    final BulletField.Type ring = new BulletField.Type("effects/remilia/red_ring.png", SIZE,
            RADIUS, TILES_PER_SECOND*DungeonTilemap.SIZE, DAMAGE);
    private int cycle, volley;
    private double elapsed;
    private boolean moved;

    RedFanTransition() { ring.circularArena = true; }

    boolean finished() { return cycle >= CYCLES; }

    boolean takeMoveOpportunity() {
        if (finished() || moved || elapsed < FIRE || cycle == CYCLES-1) return false;
        moved = true;
        return true;
    }

    void advance(BulletField field, float dt, float x, float y, float hx, float hy) {
        if (finished()) return;
        double due = volley*(double)INTERVAL;
        if (due < FIRE-.00001 && elapsed+.00001 >= due) {
            float aim = (float)Math.toDegrees(Math.atan2(hy-y,hx-x));
            for (int i=0; i<SHOTS; i++) {
                float offset = SHOTS == 1 ? 0 : SPREAD*(i/(float)(SHOTS-1)-.5f);
                field.spawn(TYPE,x,y,aim+offset);
            }
            volley++;
        }
        elapsed += dt;
        if (elapsed+.000001 >= FIRE+REST) {
            elapsed = Math.max(0,elapsed-FIRE-REST);
            cycle++;
            volley = 0;
            moved = false;
        }
    }

    void save(Bundle out) {
        out.put("red_fan_cycle",cycle);
        out.put("red_fan_volley",volley);
        out.put("red_fan_elapsed",(float)elapsed);
        out.put("red_fan_moved",moved);
    }

    void load(Bundle in) {
        cycle = in.getInt("red_fan_cycle");
        volley = in.getInt("red_fan_volley");
        elapsed = in.getFloat("red_fan_elapsed");
        moved = in.getBoolean("red_fan_moved");
    }
}
