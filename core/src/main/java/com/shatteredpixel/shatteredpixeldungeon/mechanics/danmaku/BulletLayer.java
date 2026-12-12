package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.particles.Emitter;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.watabou.noosa.Image;
import java.util.ArrayList;
import java.util.Arrays;

/** World-space visuals are owned by the scene; simulation state belongs to the encounter. */
public final class BulletLayer extends Group {
    private final YogDzewa boss;
    private final RemiliaPattern pattern;
    private final ArrayList<ArrayList<Image>> pools = new ArrayList<>();
    private final int[] used;
    private final ColorBlock dot = new ColorBlock(1.5f, 1.5f, 0xFFFFFFFF);
    private float hx, hy, bx, by;
    private boolean sampled;

    public BulletLayer(YogDzewa boss) {
        this.boss = boss;
        pattern = boss.normalPattern;
        used = new int[pattern.field.types.length+2];
        for (int i=0; i<used.length; i++) pools.add(new ArrayList<Image>());
        add(new BulletBatch(pattern.field,VampireIllusion.SEED));
        for (int i=ScarletMeister.STREAMS.length-1; i>=0; i--)
            add(new BulletBatch(pattern.field,ScarletMeister.FIRST_TYPE+i));
        add(dot);
        visible = false;
    }

    public boolean inCombat() {
        return (boss.normalPatternActive() || boss.inSurvival()) && Dungeon.level.locked && Dungeon.hero.isAlive();
    }

    public void resetSamples() { sampled = false; }

    private static void gooBurst(float x, float y) {
        Emitter e = GameScene.emitter();
        e.pos(x,y);
        e.burst(ElmoParticle.FACTORY, 3);
    }

    public void tick(float elapsed, boolean paused) {
        Hero hero = Dungeon.hero;
        if (!inCombat()) {
            visible = sampled = false;
            return;
        }
        CharSprite h = hero.sprite, b = boss.sprite;
        float x = h.x+h.width()/2, y = h.y+h.height()/2;
        float ex = b.x+b.width()/2, ey = b.y+b.height()/2;
        synchronized (pattern) {
            if (!inCombat()) { visible = sampled = false; return; }
            if (pattern.clearPreviousWave(BulletLayer::gooBurst)) sampled = false;
            if (!paused && sampled) {
                boolean acting = h.isMoving || !hero.ready || hero.curAction != null || hero.resting;
                if (boss.inSurvival()) {
                    pattern.advanceRagePattern(boss.outroPosition,elapsed,hx,hy,x,y,ex,ey,
                            Dungeon.level.width()*DungeonTilemap.SIZE,Dungeon.level.height()*DungeonTilemap.SIZE);
                } else pattern.advance(elapsed, acting, hx, hy, x, y, bx, by, ex, ey,
                        Dungeon.level.width()*DungeonTilemap.SIZE, Dungeon.level.height()*DungeonTilemap.SIZE);
            }
        }
        sampled = !paused;
        visible = true;
        hx = x; hy = y; bx = ex; by = ey;
        dot.x = x-dot.width()/2; dot.y = y-dot.height()/2;
        Arrays.fill(used, 0);
        BulletField field = pattern.field;
        for (int i=0; i<field.size(); i++) {
            BulletField.Bullet bullet = field.get(i);
            BulletField.Type type = field.types[bullet.type];
            if (bullet.type == VampireIllusion.SEED || bullet.type >= ScarletMeister.FIRST_TYPE) continue;
            if (bullet.type == VampireIllusion.RING) {
                // The ring travels straight. Reconstruct its previous positions; ghosts are visuals only.
                for (int echo=1; echo<=2; echo++) {
                    float lag = echo*.055f;
                    if (bullet.age < lag) continue;
                    float f = lag/bullet.age;
                    place(field.types.length+echo-1, type, bullet.x+(bullet.originX-bullet.x)*f,
                            bullet.y+(bullet.originY-bullet.y)*f, 1f/(2+echo));
                }
            }
            place(bullet.type, type, bullet.x, bullet.y, 1);
        }
        for (int i=0; i<used.length; i++) {
            ArrayList<Image> images = pools.get(i);
            for (int j=used[i]; j<images.size() && images.get(j).visible; j++) images.get(j).visible = false;
        }
    }

    private void place(int pool, BulletField.Type type, float x, float y, float alpha) {
        ArrayList<Image> images = pools.get(pool);
        int index = used[pool]++;
        if (index == images.size()) {
            Image image = new Image(type.sprite);
            image.scale.set(type.size/image.width);
            image.alpha(alpha);
            image.active = false;
            images.add(image);
            addToBack(image);
        }
        Image image = images.get(index);
        image.visible = true;
        image.x = x-type.size/2;
        image.y = y-type.size/2;
    }

    public void resolveCombatEvents() {
        applyPendingHit();
        if (boss.normalPatternActive() && inCombat() && pattern.startThirdIfReady()) {
            boss.returnToArenaCenter();
            pattern.clearPreviousWave(BulletLayer::gooBurst);
            sampled = false;
            // Hide pooled images from the old field before the next render.
            tick(0, true);
        }
    }

    private void applyPendingHit() {
        int damage = pattern.field.pendingDamage;
        if (damage <= 0 || !inCombat()) return;
        pattern.field.pendingDamage = 0;
        Hero hero = Dungeon.hero;
        hero.damage(damage, boss);
        if (!hero.isAlive()) Dungeon.fail(boss);
        else hero.sprite.flash();
    }
}
