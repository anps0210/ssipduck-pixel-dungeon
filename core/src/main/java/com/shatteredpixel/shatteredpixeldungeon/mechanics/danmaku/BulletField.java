package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.watabou.utils.Bundle;
import java.util.ArrayList;

/** Pooled simulation in world pixels and pattern seconds. No Actor, camera or rendering dependencies. */
public final class BulletField {
    public interface Motion {
        void advance(Bullet bullet, float dt);
    }

    public interface Path {
        void advance(BulletField field, Bullet bullet, float dt);
    }

    public interface Split {
        void onExpire(BulletField field, Bullet parent);
    }

    public static final class Type {
        public final String sprite;
        public final float size, radius, speed;
        public final int damage;
        public float life = 32, acceleration, turnRate;
        public Motion motion;
        public Split split;
        public Path path;
        public boolean circularArena;

        public Type(String sprite, float size, float radius, float speed, int damage) {
            this.sprite = sprite;
            this.size = size;
            this.radius = radius;
            this.speed = speed;
            this.damage = damage;
        }
    }

    public static final class Bullet {
        public int type, cycle, trace, order;
        public float originX, originY, heading, aim, delay;
        public float x, y, angle, speed, age, life, acceleration, turnRate;
    }

    public final Type[] types;
    private final ArrayList<Bullet> pool = new ArrayList<>();
    private int count;
    public float immunity;
    public int pendingDamage;

    public BulletField(Type... types) { this.types = types; }
    public int size() { return count; }
    public Bullet get(int index) { return pool.get(index); }

    public Bullet spawn(int type, float x, float y, float angle) {
        if (pool.size() == count) pool.add(new Bullet());
        Bullet b = pool.get(count++);
        Type spec = types[type];
        b.type = type;
        b.cycle = b.trace = b.order = 0;
        b.delay = 0;
        b.originX = x;
        b.originY = y;
        b.heading = b.aim = angle;
        b.x = x;
        b.y = y;
        b.age = 0;
        b.angle = angle;
        b.speed = spec.speed;
        b.life = spec.life;
        b.acceleration = spec.acceleration;
        b.turnRate = spec.turnRate;
        return b;
    }

    private void remove(int index) {
        Bullet old = pool.get(index);
        pool.set(index, pool.get(--count));
        pool.set(count, old);
    }

    static boolean contact(float x, float y, float endX, float endY, float radius) {
        float dx = endX-x, dy = endY-y;
        float len = dx*dx + dy*dy;
        float t = len == 0 ? 0 : Math.max(0, Math.min(1, -(x*dx + y*dy)/len));
        x += t*dx;
        y += t*dy;
        return x*x + y*y <= radius*radius;
    }

    public void advance(float dt, float realDt, float hx, float hy, float endX, float endY,
                        float heroRadius, float immunityDuration, float width, float height) {
        immunity = Math.max(0, immunity-realDt);
        for (int i = count-1; i >= 0; i--) {
            Bullet b = pool.get(i);
            Type t = types[b.type];
            float ox = b.x, oy = b.y;
            if (t.path != null) {
                t.path.advance(this, b, dt);
            } else {
                if (t.motion != null) t.motion.advance(b, dt);
                b.speed += b.acceleration*dt;
                b.angle += b.turnRate*dt;
                double radians = Math.toRadians(b.angle);
                b.x += Math.cos(radians)*b.speed*dt;
                b.y += Math.sin(radians)*b.speed*dt;
            }
            b.age += dt;
            float dx = b.x-width/2, dy = b.y-height/2;
            // The round arena has a one-tile outer wall; retain a sprite until its edge clears it.
            float boundary = Math.min(width,height)/2 - com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE + t.size/2;
            if (t.circularArena && dx*dx+dy*dy > boundary*boundary) {
                remove(i);
            } else if (immunity == 0 && pendingDamage == 0 &&
                    contact(ox-hx, oy-hy, b.x-endX, b.y-endY, t.radius+heroRadius)) {
                pendingDamage = t.damage;
                immunity = immunityDuration;
                remove(i);
            } else if (b.age >= b.life) {
                if (t.split != null) t.split.onExpire(this, b);
                remove(i);
            } else if (b.x < -t.size || b.y < -t.size || b.x > width+t.size || b.y > height+t.size) {
                remove(i);
            }
        }
    }

    void save(Bundle out) {
        float[] data = new float[count*17];
        int j = 0;
        for (int i = 0; i < count; i++) {
            Bullet b = get(i);
            data[j++] = b.type; data[j++] = b.x; data[j++] = b.y; data[j++] = b.angle;
            data[j++] = b.speed; data[j++] = b.age; data[j++] = b.life;
            data[j++] = b.acceleration; data[j++] = b.turnRate;
            data[j++] = b.cycle; data[j++] = b.trace; data[j++] = b.order;
            data[j++] = b.originX; data[j++] = b.originY; data[j++] = b.heading;
            data[j++] = b.aim; data[j++] = b.delay;
        }
        out.put("bullet_stride", 17);
        out.put("bullets", data);
        out.put("immunity", immunity);
        out.put("pending", pendingDamage);
    }

    void load(Bundle in) {
        count = 0;
        float[] data = in.getFloatArray("bullets");
        int stride = in.contains("bullet_stride") ? in.getInt("bullet_stride") : 9;
        if (stride != 9 && stride != 17) throw new IllegalArgumentException("Unknown bullet record size");
        for (int j = 0; j+stride <= data.length; j += stride) {
            int type = (int)data[j];
            if (type < 0 || type >= types.length) continue;
            Bullet b = spawn(type, data[j+1], data[j+2], data[j+3]);
            b.speed = data[j+4]; b.age = data[j+5]; b.life = data[j+6];
            b.acceleration = data[j+7]; b.turnRate = data[j+8];
            if (stride == 17) {
                b.cycle = (int)data[j+9]; b.trace = (int)data[j+10]; b.order = (int)data[j+11];
                b.originX = data[j+12]; b.originY = data[j+13]; b.heading = data[j+14];
                b.aim = data[j+15]; b.delay = data[j+16];
            }
        }
        immunity = in.getFloat("immunity");
        pendingDamage = in.getInt("pending");
    }
}
