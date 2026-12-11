package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import org.junit.Test;
import static org.junit.Assert.*;

public class VampireIllusionTest {
    private final RemiliaPattern fight = new RemiliaPattern();

    private static void step(RemiliaPattern p, int ticks) {
        for (int i=0; i<ticks; i++) p.advance(.005f, false, 850,500,850,500,500,500,500,500,1024,1024);
    }
    private static BulletField.Bullet find(BulletField f, int type, int cycle, int ray, int order) {
        for (int i=0; i<f.size(); i++) {
            BulletField.Bullet b = f.get(i);
            if (b.type==type && b.cycle==cycle && b.trace==ray && b.order==order) return b;
        }
        return null;
    }
    @Test public void thresholdKeepsLiveShotsAndAimsOnceAtVolleyTime() {
        fight.idleScale=1;
        fight.observeHealth(801);
        step(fight,1);
        assertEquals(15,fight.field.size());
        fight.observeHealth(800);
        step(fight,1);
        assertEquals(23,fight.field.size());
        BulletField.Bullet first= find(fight.field,VampireIllusion.RING,0,0,0);
        assertNotNull(first);
        assertEquals(-70,first.heading,0);
        fight.advance(.05f,false,500,850,500,850,505,506,505,506,1024,1024);
        assertEquals(-70,first.heading,0);
        assertEquals(500,first.originX,0);
        assertEquals(500,first.originY,0);
    }
    @Test public void distanceSpacingStationaryHoldCurlOverlapAndSave() {
        fight.idleScale=1;
        fight.observeHealth(500);
        step(fight,280); // 1.4 s: deposit complete
        BulletField f=fight.field;
        BulletField.Bullet early=find(f,VampireIllusion.SEED,0,4,1);
        BulletField.Bullet late=find(f,VampireIllusion.SEED,0,4,28);
        assertNotNull(early);
        assertNotNull(late);
        assertEquals(108,Math.hypot(late.x-early.x,late.y-early.y),.005);
        assertEquals(early.originX,early.x,0);
        assertEquals(late.originY,late.y,0);
        assertEquals(120,early.turnRate,.001f);
        assertEquals(295,late.turnRate,.001f);
        RemiliaPattern restored = new RemiliaPattern();
        restored.idleScale=1;
        restored.load(fight.save());
        step(fight,170); step(restored,170);
        assertArrayEquals(fight.save().getFloatArray("bullets"),restored.save().getFloatArray("bullets"),0);
        assertTrue(late.angle-early.angle>80);
        assertNotNull(find(f,VampireIllusion.SEED,1,4,1));
        assertTrue(find(f,VampireIllusion.SEED,1,4,1).turnRate<0);
        step(fight,260);
        assertEquals(64,early.speed,0);
        float x=early.x;
        step(fight,50);
        assertTrue(early.x>x);
    }
    @Test public void tripleRowsAreStaggeredAndFrameIndependent() {
        for (float dt : new float[]{.005f,.025f}) {
            VampireIllusion spell=new VampireIllusion(3);
            BulletField f=new BulletField(spell.ring,spell.seed,spell.seed,spell.ring,spell.seed);
            spell.emit(f,dt,500,500,850,500);
            for(int i=0;i<Math.round(.21f/dt);i++)
                f.advance(dt,dt,850,500,850,500,2,.8f,1024,1024);
            assertEquals(8+4*8*3,f.size());
            int matches=0;
            for(int i=0;i<f.size();i++){
                BulletField.Bullet b=f.get(i);
                if(b.type!=VampireIllusion.SEED || b.trace!=0 || b.order!=2)continue;
                double a=Math.toRadians(b.heading), dx=b.x-500,dy=b.y-500;
                double side=-dx*Math.sin(a)+dy*Math.cos(a);
                double along=dx*Math.cos(a)+dy*Math.sin(a);
                assertEquals(side < -1 ? -5 : side > 1 ? 5 : 0,side,.001);
                assertEquals(8-(side < -1 ? 1 : side > 1 ? 2 : 0)*VampireIllusion.ROW_STAGGER,along,.001);
                matches++;
            }
            assertEquals(3,matches);
        }
    }
}
