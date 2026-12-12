package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import org.junit.Test;
import static org.junit.Assert.*;

public class RedFanTransitionTest {
    private static void step(RemiliaPattern p, int ticks, float x, float y, float hx, float hy) {
        for (int i=0; i<ticks; i++)
            p.advance(.005f,false,hx,hy,hx,hy,x,y,x,y,10000,10000);
    }

    @Test public void thresholdPreservesOldBulletsAndAimsEachWholeArcOnce() {
        RemiliaPattern p = new RemiliaPattern();
        p.idleScale = 1;
        p.observeHealth(601);
        step(p,1,5000,5000,8000,5000);
        assertFalse(p.reachedTransition());
        BulletField.Bullet previous = p.field.get(0);
        p.observeHealth(600);
        step(p,1,5000,5000,8000,5000);
        assertSame(previous,p.field.get(0));
        assertEquals(8+15,p.field.size());
        for (int i=0;i<15;i++) {
            BulletField.Bullet b=p.field.get(8+i);
            assertEquals(RedFanTransition.TYPE,b.type);
            assertEquals(5000,b.originX,0);
            assertEquals(5000,b.originY,0);
            assertEquals(-70+10*i,b.heading,.001);
            assertEquals(96,b.speed,0);
        }
        step(p,70,5050,5050,5050,8050);
        assertEquals(-70,p.field.get(8).angle,0);
        boolean nextFan=false;
        for(int i=0;i<p.field.size();i++){
            BulletField.Bullet b=p.field.get(i);
            if(b.type==RedFanTransition.TYPE && b.originX==5050 && Math.abs(b.angle-90)<.001) nextFan=true;
        }
        assertTrue(nextFan);
    }

    @Test public void exactlyFiveFullCyclesAndNoShotsDuringRestOrAfterward() {
        RemiliaPattern p = new RemiliaPattern();
        p.idleScale=1;
        p.observeHealth(599);
        for(int cycle=1;cycle<=5;cycle++) {
            step(p,702,5000,5000,8000,5000);
            assertEquals(150*cycle,p.field.size());
            assertEquals(cycle<5,p.transitionMove());
            assertFalse(p.transitionMove());
            if(cycle==3) {
                RemiliaPattern restored=new RemiliaPattern();
                restored.idleScale=1;
                restored.load(p.save());
                assertFalse(restored.transitionMove());
                p=restored;
            }
            step(p,98,5000,5000,8000,5000);
            assertEquals(150*cycle,p.field.size());
        }
        assertTrue(p.awaitingThirdAttack());
        float x=p.field.get(7).x;
        p.observeHealth(100);
        step(p,100,5000,5000,8000,5000);
        assertEquals(750,p.field.size());
        assertTrue(p.field.get(7).x>x);
    }
}
