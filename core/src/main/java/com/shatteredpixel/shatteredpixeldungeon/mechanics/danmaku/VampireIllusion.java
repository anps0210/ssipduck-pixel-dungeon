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
    static final float RING_SPEED = 5*TILE, TRACE_LENGTH = 7*TILE, SPACING = .25f*TILE;
    static final float ROW_OFFSET = 5, ROW_STAGGER = .33f*SPACING;
    static final float HOLD = .12f, RELEASE_STAGGER = .02f;
    static final float START_SPEED = .2f*TILE, MAX_SPEED = 4*TILE, ACCEL_TIME = 1.5f;
    static final float BASE_TURN = 120, EXTRA_TURN = 175, FULL_TURN_TIME = 1.5f, UNWIND_TIME = 1f;
    static final int FIRST_SPIN = 1; // positive is clockwise in screen coordinates
    static final float ACTIVE_LIFE = 6f, FORWARD_WEIGHT = .38f;
    static final float RING_SIZE = 19, RING_RADIUS = 7, SEED_SIZE = 5, SEED_RADIUS = 1.5f;
    static final int RING_DAMAGE = 18, SEED_DAMAGE = 6;
    final BulletField.Type ring = new BulletField.Type("effects/remilia/purple_ring.png",
            RING_SIZE, RING_RADIUS, RING_SPEED, RING_DAMAGE);
    final BulletField.Type seed = new BulletField.Type("effects/remilia/red_small.png",
            SEED_SIZE, SEED_RADIUS, 0, SEED_DAMAGE);
    private float untilFan;
    private int cycle;
    private final int rows;

    VampireIllusion(int rows) {
        if (rows < 1 || rows > 3) throw new IllegalArgumentException("trace rows: "+rows);
        this.rows = rows;
        ring.circularArena = seed.circularArena = true;
        ring.path = this::moveRing;
        ring.life = TRACE_LENGTH/RING_SPEED;
        seed.path = this::moveSeed;
    }

    void emit(BulletField field, float dt, float x, float y, float hx, float hy) {
        if (untilFan <= .00001f) {
            float aim = (float)Math.toDegrees(Math.atan2(hy-y, hx-x));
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
                child.turnRate = (b.cycle%2 == 0 ? FIRST_SPIN : -FIRST_SPIN)*(BASE_TURN+EXTRA_TURN*fraction);
                child.delay = Math.max(0,ring.life+HOLD+RELEASE_STAGGER*fraction-(b.age+dt));
                child.life = child.delay+ACTIVE_LIFE;
            }
        }
    }

    private void moveSeed(BulletField field, Bullet b, float dt) {
        float active = b.age+dt-b.delay;
        if (active <= 0) return;
        dt = Math.min(dt, active);
        float unwind = Math.min(1, Math.max(0, (active-FULL_TURN_TIME)/UNWIND_TIME));
        float smooth = unwind*unwind*(3-2*unwind);
        b.angle += b.turnRate*(1-smooth)*dt;
        b.speed = START_SPEED+(MAX_SPEED-START_SPEED)*Math.min(1,active/ACCEL_TIME);
        // A rotating velocity carried by a forward-moving fan. The curl fades into a
        // diverging forward path, even for seeds whose last tangent points backwards.
        float curl = (1-FORWARD_WEIGHT)*(1-smooth);
        double theta = Math.toRadians(b.angle);
        double forward = Math.toRadians(b.aim+(b.heading-b.aim)*.80f);
        double dx = curl*Math.cos(theta)+(1-curl)*Math.cos(forward);
        double dy = curl*Math.sin(theta)+(1-curl)*Math.sin(forward);
        double stride = b.speed*dt/Math.max(.0001, Math.sqrt(dx*dx+dy*dy));
        b.x += stride*dx;
        b.y += stride*dy;
    }

    void save(Bundle out) {
        out.put("fan_delay", untilFan);
        out.put("fan_cycle", cycle);
    }

    void load(Bundle in) {
        untilFan = in.getFloat("fan_delay");
        cycle = in.getInt("fan_cycle");
    }
}
