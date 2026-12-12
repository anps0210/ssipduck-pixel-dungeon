package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScarletMeisterTest {
    private static void step(RemiliaPattern p, int ticks) {
        for (int i=0; i<ticks; i++)
            p.advance(.005f,false,8000,5000,8000,5000,5000,5000,5000,5000,10000,10000);
    }

    @Test public void thirdStartsOnceAfterDelayAndClearsEachSurvivingBullet() {
        RemiliaPattern p = new RemiliaPattern();
        p.idleScale = 1;
        p.observeHealth(600);
        step(p, 4000+580);
        assertFalse(p.startThirdIfReady());
        RemiliaPattern restored = new RemiliaPattern();
        restored.idleScale = 1;
        restored.load(p.save());
        step(restored,21);
        assertTrue(restored.startThirdIfReady());
        assertFalse(restored.startThirdIfReady());
        int previous = restored.field.size();
        int[] bursts = {0};
        assertTrue(restored.clearPreviousWave((x,y) -> bursts[0]++));
        assertEquals(750,previous);
        assertEquals(previous,bursts[0]);
        step(restored,1);
        assertEquals(12,restored.field.size());
    }

    @Test public void focusedStreamSweepsWithoutTurningExistingShotsAndResumesFromSave() {
        RemiliaPattern p = new RemiliaPattern();
        p.idleScale=1;
        p.observeHealth(600);
        step(p,4602);
        assertTrue(p.startThirdIfReady());
        step(p,120);
        for (int i=0;i<p.field.size();i++) {
            BulletField.Bullet b=p.field.get(i);
            if (b.type==6) assertEquals(0,b.angle,0);
            if (b.type==7) assertTrue(Math.abs(b.angle)<=25 && b.speed>=40 && b.speed<=72);
            if (b.type==8) assertTrue(Math.abs(b.angle)<=50 && b.speed>=19.2f && b.speed<=48);
        }
        RemiliaPattern restored = new RemiliaPattern();
        restored.idleScale=1;
        restored.load(p.save());
        step(p,242);
        step(restored,242);
        assertTrue(p.transitionMove());
        assertFalse(p.transitionMove());
        assertEquals(23*5+45*7,p.field.size());
        assertEquals(p.field.size(),restored.field.size());
        float lastRing=0;
        for (int i=0;i<p.field.size();i++) {
            BulletField.Bullet b=p.field.get(i);
            if (b.type==6) lastRing=b.angle;
            assertEquals(b.angle,restored.field.get(i).angle,.001);
            assertEquals(b.x,restored.field.get(i).x,.01);
        }
        assertEquals(348,lastRing,.01);
        int count=p.field.size();
        step(p,198);
        assertEquals(count,p.field.size());
        p.advance(.005f,false,5000,8000,5000,8000,5000,5000,5000,5000,10000,10000);
        assertEquals(90,p.field.get(count).angle,.001);
    }
}
