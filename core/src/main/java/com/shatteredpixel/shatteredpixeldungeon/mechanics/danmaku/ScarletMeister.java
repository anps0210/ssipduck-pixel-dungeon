package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Bundle;

/** All timings use the encounter's scaled simulation clock. */
final class ScarletMeister {
    static final float FOCUS = .6f, SWEEP = 1.2f, REST = 1f, DEGREES_PER_SECOND = 300f;
    static final int FIRST_DIRECTION = 1;
    static final boolean ALTERNATE = true;
    static final int FIRST_TYPE = 6;

    static final class Stream {
        final BulletField.Type type;
        final float interval, spread, minSpeed, maxSpeed;
        final int count;

        Stream(String sprite, float size, float radius, int damage, float interval, int count,
               float spread, float minTiles, float maxTiles) {
            this.interval = interval;
            this.count = count;
            this.spread = spread;
            minSpeed = minTiles * DungeonTilemap.SIZE;
            maxSpeed = maxTiles * DungeonTilemap.SIZE;
            type = new BulletField.Type("effects/remilia/" + sprite + ".png", size, radius, minSpeed, damage);
            type.circularArena = true;
        }
    }

    static final Stream[] STREAMS = {
        new Stream("red_ring", 23, 7, 18, .08f, 1, 0, 5, 5),
        new Stream("red_large", 11, 3.5f, 10, .08f, 4, 25, 2.5f, 4.5f),
        new Stream("red_small", 6, 1.5f, 6, .04f, 7, 50, 1.2f, 3)
    };

    private final int[] volleys = new int[STREAMS.length];
    private double elapsed;
    private float aim;
    private int direction = FIRST_DIRECTION, random = 0x17ab3821;
    private boolean aimed, moved;

    private float randomUnit() {
        random ^= random << 13;
        random ^= random >>> 17;
        random ^= random << 5;
        return (random >>> 8) * 0x1p-24f;
    }

    boolean takeMoveOpportunity() {
        if (elapsed < FOCUS + SWEEP || moved) return false;
        moved = true;
        return true;
    }

    void advance(BulletField field, float dt, float x, float y, float hx, float hy) {
        if (!aimed) {
            aim = (float)Math.toDegrees(Math.atan2(hy-y,hx-x));
            aimed = true;
        }
        for (int i=0; i<STREAMS.length; i++) {
            Stream stream = STREAMS[i];
            double due = volleys[i] * (double)stream.interval;
            if (due > elapsed + .000001 || due >= FOCUS + SWEEP - .000001) continue;
            float axis = aim + direction * DEGREES_PER_SECOND * (float)Math.max(0, due-FOCUS);
            for (int n=0; n<stream.count; n++) {
                float angle = axis;
                if (stream.spread > 0) angle += (2*randomUnit()-1)*stream.spread;
                BulletField.Bullet b = field.spawn(FIRST_TYPE+i, x, y, angle);
                if (stream.maxSpeed > stream.minSpeed)
                    b.speed = stream.minSpeed + randomUnit()*(stream.maxSpeed-stream.minSpeed);
            }
            volleys[i]++;
        }
        elapsed += dt;
        if (elapsed + .000001 >= FOCUS + SWEEP + REST) {
            elapsed = Math.max(0, elapsed-FOCUS-SWEEP-REST);
            java.util.Arrays.fill(volleys, 0);
            if (ALTERNATE) direction = -direction;
            aimed = moved = false;
        }
    }

    void save(Bundle out) {
        out.put("meister_elapsed",(float)elapsed);
        out.put("meister_volleys",volleys);
        out.put("meister_aim",aim);
        out.put("meister_aimed",aimed);
        out.put("meister_moved",moved);
        out.put("meister_direction",direction);
        out.put("meister_random",random);
    }

    void load(Bundle in) {
        elapsed = in.getFloat("meister_elapsed");
        System.arraycopy(in.getIntArray("meister_volleys"),0,volleys,0,volleys.length);
        aim = in.getFloat("meister_aim");
        aimed = in.getBoolean("meister_aimed");
        moved = in.getBoolean("meister_moved");
        direction = in.getInt("meister_direction");
        random = in.getInt("meister_random");
    }
}
