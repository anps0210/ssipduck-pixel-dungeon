package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Bundle;

import static com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku.BulletField.Bullet;

/** Aimed fans seed a stationary trace; each fan releases its own trace as one wave. */
public final class VampireIllusion {
    public static final int START_HP = 800;
    static final int RING = 3, SEED = 4;
    static final int FAN_COUNT = 8, ROWS = 1; // 1 = center, 2 = paired, 3 = center + paired
    static final float FAN_DEGREES = 140, PERIOD = 2.15f;
    static final float TILE = DungeonTilemap.SIZE;
    static final float RING_SPEED = 5*TILE, TRACE_LENGTH = 10.5f*TILE, SPACING = .25f*TILE;
    static final float ROW_OFFSET = 5, ROW_STAGGER = .33f*SPACING;
    static final float HOLD = .12f, RELEASE_STAGGER = .02f;
    static final float START_SPEED = .2f*TILE, MAX_SPEED = 4*TILE, ACCEL_TIME = 1.5f;
    static final float BASE_TURN = 120, EXTRA_TURN = 175, FULL_TURN_TIME = 1.5f, UNWIND_TIME = 1f;
    static final int FIRST_SPIN = 1; // positive is clockwise in screen coordinates
    static final float ACTIVE_LIFE = 6f;
    static final float TRACE_PHASE = 137.5f, ORDER_PHASE = 13f;
    static final float FORWARD_WEIGHT = .84f, INITIAL_CURL = 1.12f, EXIT_CURL = .38f;
    static final float LATERAL_STRETCH = 1.45f;
    static final float RING_SIZE = 23, RING_RADIUS = 7, SEED_SIZE = 6, SEED_RADIUS = 1.5f;
    static final int RING_DAMAGE = 18, SEED_DAMAGE = 6;
    final BulletField.Type ring = new BulletField.Type("effects/remilia/purple_ring.png",
            RING_SIZE, RING_RADIUS, RING_SPEED, RING_DAMAGE);
    final BulletField.Type seed = new BulletField.Type("effects/remilia/red_small.png",
            SEED_SIZE, SEED_RADIUS, 0, SEED_DAMAGE);
    private float untilFan;
    private int cycle;
    private float playerBearing, playerX, playerY;
    private int releasedCycle = -1;
    private float releaseBearing, focusX, focusY;
    private final int rows;

    VampireIllusion(int rows) {
        if (rows < 1 || rows > 3) throw new IllegalArgumentException("trace rows: "+rows);
        this.rows = rows;
        ring.circularArena = seed.circularArena = true;
        ring.path = this::moveRing;
        ring.life = TRACE_LENGTH/RING_SPEED;
        seed.path = this::moveSeed;
    }

    void samplePlayer(float x, float y, float hx, float hy) {
        playerX = hx;
        playerY = hy;
        if (hx != x || hy != y) playerBearing = (float)Math.toDegrees(Math.atan2(hy-y, hx-x));
    }

    void emit(BulletField field, float dt, float x, float y, float hx, float hy) {
        samplePlayer(x,y,hx,hy);
        if (untilFan <= .00001f) {
            float aim = playerBearing;
            for (int ray=0; ray<FAN_COUNT; ray++) {
                float angle = aim + FAN_DEGREES*(ray/(float)(FAN_COUNT-1)-.5f);
                Bullet b = field.spawn(RING, x, y, angle);
                b.aim = aim;
                b.trace = ray;
                b.cycle = cycle;
            }
            cycle++;
            untilFan += Math.max(PERIOD, ring.life+HOLD+RELEASE_STAGGER);
        }
        untilFan -= dt;
    }

    private void moveRing(BulletField field, Bullet b, float dt) {
        double rad = Math.toRadians(b.heading);
        float ux = (float)Math.cos(rad), uy = (float)Math.sin(rad);
        // Straight emitter: arc length is exactly the projection of its displacement.
        float distance = Math.min(TRACE_LENGTH, (b.x-b.originX)*ux+(b.y-b.originY)*uy + b.speed*dt);
        if (b.age+dt >= ring.life) distance = TRACE_LENGTH;
        b.x = b.originX+ux*distance;
        b.y = b.originY+uy*distance;
        while ((b.order+1)*SPACING <= distance+.001f) {
            b.order++;
            for (int row=0; row<rows; row++) {
                int side = rows == 1 ? 0 : rows == 2 ? 2*row-1 : row-1;
                float along = b.order*SPACING - (side < 0 ? ROW_STAGGER : side > 0 ? 2*ROW_STAGGER : 0);
                Bullet child = field.spawn(SEED, b.originX+ux*along-uy*side*ROW_OFFSET,
                        b.originY+uy*along+ux*side*ROW_OFFSET, b.heading);
                child.cycle = b.cycle;
                child.trace = b.trace;
                child.order = b.order;
                child.aim = b.aim;
                float fraction = (b.order-1)/Math.max(1f,(float)Math.floor(TRACE_LENGTH/SPACING)-1);
                // Offset neighboring traces' spin rates while retaining the bounds at both ends.
                float traceBias = (float)Math.sin(Math.toRadians(b.trace*TRACE_PHASE));
                float spinFraction = fraction + .65f*traceBias*fraction*(1-fraction);
                child.turnRate = (b.cycle%2 == 0 ? FIRST_SPIN : -FIRST_SPIN)*(BASE_TURN+EXTRA_TURN*spinFraction);
                child.delay = Math.max(0,ring.life+HOLD+RELEASE_STAGGER*fraction-(b.age+dt));
                child.life = child.delay+ACTIVE_LIFE;
            }
        }
    }

    private void moveSeed(BulletField field, Bullet b, float dt) {
        float active = b.age+dt-b.delay;
        if (active <= 0) return;
        if (b.age <= b.delay) {
            // Snapshot once for the entire staggered release, then keep it on each bullet.
            if (releasedCycle != b.cycle) {
                releasedCycle = b.cycle;
                releaseBearing = playerBearing;
                focusX = playerX;
                focusY = playerY;
            }
            b.aim = releaseBearing;
            b.focusX = focusX;
            b.focusY = focusY;
            b.angle = b.aim + b.trace*TRACE_PHASE + (b.order-1)*ORDER_PHASE;
        }
        dt = Math.min(dt, active);
        float curlEnd = FULL_TURN_TIME+UNWIND_TIME;
        if (active >= curlEnd) {
            // Commit to a straight pass through the stored point; never turn back after crossing.
            if (b.age-b.delay < curlEnd) {
                double dx = b.focusX-b.x, dy = b.focusY-b.y;
                if (dx != 0 || dy != 0) b.angle = (float)Math.toDegrees(Math.atan2(dy,dx));
                b.life = Math.max(b.life, b.age+(float)Math.hypot(dx,dy)/MAX_SPEED+.5f);
            }
            b.speed = MAX_SPEED;
            double rad = Math.toRadians(b.angle);
            b.x += Math.cos(rad)*b.speed*dt;
            b.y += Math.sin(rad)*b.speed*dt;
            return;
        }
        float unwind = Math.min(1, Math.max(0, (active-FULL_TURN_TIME)/UNWIND_TIME));
        float smooth = unwind*unwind*(3-2*unwind);
        b.angle += b.turnRate*(1-smooth)*dt;
        b.speed = START_SPEED+(MAX_SPEED-START_SPEED)*Math.min(1,active/ACCEL_TIME);
        // Work in the wave's release frame: all seeds share its forward axis, while
        // their out-of-phase orbits exchange space across the original traces.
        float curl = INITIAL_CURL+(EXIT_CURL-INITIAL_CURL)*smooth;
        double phase = Math.toRadians(b.angle-b.aim);
        double along = FORWARD_WEIGHT+curl*Math.cos(phase);
        double across = LATERAL_STRETCH*curl*Math.sin(phase);
        double bearing = Math.toRadians(b.aim);
        double ux = Math.cos(bearing), uy = Math.sin(bearing);
        double dx = along*ux-across*uy, dy = along*uy+across*ux;
        double distance = Math.hypot(b.focusX-b.x,b.focusY-b.y);
        if (smooth > 0 && distance > .001) {
            dx = dx*(1-smooth)+smooth*(b.focusX-b.x)/distance;
            dy = dy*(1-smooth)+smooth*(b.focusY-b.y)/distance;
        }
        double stride = b.speed*dt/Math.max(.0001,Math.hypot(dx,dy));
        b.x += stride*dx;
        b.y += stride*dy;
    }

    void save(Bundle out) {
        out.put("fan_delay", untilFan);
        out.put("fan_cycle", cycle);
        out.put("released_cycle", releasedCycle);
        out.put("release_bearing", releaseBearing);
        out.put("focus_x",focusX); out.put("focus_y",focusY);
    }

    void load(Bundle in) {
        untilFan = in.getFloat("fan_delay");
        cycle = in.getInt("fan_cycle");
        releasedCycle = in.contains("focus_x") ? in.getInt("released_cycle") : -1;
        releaseBearing = in.getFloat("release_bearing");
        focusX = in.getFloat("focus_x"); focusY = in.getFloat("focus_y");
    }
}
