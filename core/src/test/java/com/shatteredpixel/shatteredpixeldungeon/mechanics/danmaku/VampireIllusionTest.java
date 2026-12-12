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
    @Test public void thresholdClearsLiveShotsAndAimsOnceAtVolleyTime() {
        fight.idleScale=1;
        fight.observeHealth(801);
        step(fight,1);
        assertEquals(15,fight.field.size());
        fight.observeHealth(800);
        int[] flashes={0};
        assertTrue(fight.clearPreviousWave((x,y)->flashes[0]++));
        assertEquals(15,flashes[0]);
        assertFalse(fight.clearPreviousWave(null));
        step(fight,1);
        assertEquals(8,fight.field.size());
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
        fight.observeHealth(700);
        step(fight,420); // 2.1 s: deposit complete
        BulletField f=fight.field;
        BulletField.Bullet early=find(f,VampireIllusion.SEED,0,4,1);
        BulletField.Bullet late=find(f,VampireIllusion.SEED,0,4,42);
        assertNotNull(early);
        assertNotNull(late);
        assertEquals(164,Math.hypot(late.x-early.x,late.y-early.y),.005);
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
    @Test public void releaseUsesOneNewBearingEvenAcrossSaveAndPlayerMovement() {
        fight.idleScale=1;
        fight.observeHealth(800);
        step(fight,420); // rings fired east
        for (int i=0; i<26; i++) {
            fight.advance(.005f,false,500,900,500,900,500,500,500,500,1024,1024);
        }
        BulletField.Bullet first=find(fight.field,VampireIllusion.SEED,0,0,1);
        assertEquals(90,first.aim,.001);
        RemiliaPattern restored=new RemiliaPattern();
        restored.idleScale=1;
        restored.load(fight.save()); // within the 20 ms activation stagger
        for (int i=0; i<80; i++) {
            fight.advance(.005f,false,500,900,500,900,500,500,500,500,1024,1024);
            restored.advance(.005f,false,100,500,100,500,500,500,500,500,1024,1024);
        }
        assertEquals(90,find(restored.field,VampireIllusion.SEED,0,7,42).aim,.001);
        // A later volley aims at the new player position. Compare only the released wave.
        for (int ray=0; ray<8; ray++) for (int order=1; order<=42; order++) {
            BulletField.Bullet a=find(fight.field,VampireIllusion.SEED,0,ray,order);
            BulletField.Bullet b=find(restored.field,VampireIllusion.SEED,0,ray,order);
            assertEquals(a.x,b.x,0);
            assertEquals(a.y,b.y,0);
        }
    }

    @Test public void everySeedPassesThroughTheReleasePositionAfterThePlayerDodges() {
        fight.idleScale=1;
        fight.observeHealth(800);
        step(fight,420);
        for (int i=0; i<30; i++)
            fight.advance(.005f,false,640,660,640,660,500,500,500,500,1024,1024);
        BulletField.Bullet[] wave = new BulletField.Bullet[336];
        boolean[] passed = new boolean[wave.length];
        int size=0;
        for (int i=0; i<fight.field.size(); i++) {
            BulletField.Bullet b=fight.field.get(i);
            if (b.type==VampireIllusion.SEED) wave[size++]=b;
        }
        assertEquals(wave.length,size);
        for (int tick=0; tick<800; tick++) {
            fight.advance(.01f,false,150,450,150,450,500,500,500,500,1024,1024);
            for (int i=0; i<size; i++) {
                BulletField.Bullet b=wave[i];
                if (b.cycle==0 && Math.hypot(b.x-640,b.y-660)<.7) passed[i]=true;
            }
        }
        for (boolean hit : passed) assertTrue(hit);
    }

    @Test public void adjacentTracesExchangeLateralOrderWhileCloudAdvances() {
        fight.idleScale=1;
        fight.observeHealth(800);
        step(fight,840);
        int crossings=0;
        float forward=0;
        for (int n=1; n<=42; n++) {
            for (int ray=0; ray<8; ray++) {
                BulletField.Bullet b=find(fight.field,VampireIllusion.SEED,0,ray,n);
                forward+=b.x-b.originX;
                if (ray==0) continue;
                BulletField.Bullet previous=find(fight.field,VampireIllusion.SEED,0,ray-1,n);
                assertTrue(previous.originY<b.originY);
                if (previous.y>b.y) crossings++;
            }
        }
        assertTrue("crossed neighboring traces: "+crossings,crossings>=30);
        assertTrue("mean forward displacement", forward/(8*42)>16);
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
