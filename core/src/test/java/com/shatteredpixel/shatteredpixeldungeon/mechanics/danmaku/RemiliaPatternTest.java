package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import org.junit.Test;
import static org.junit.Assert.*;

public class RemiliaPatternTest {
    private void step(RemiliaPattern p, boolean acting, int frames) {
        for (int i=0; i<frames; i++) {
            p.advance(.01f, acting, 0,0,0,0, 5000,5000,5000,5000, 10000,10000);
        }
    }
    @Test public void simultaneousStreamsKeepIndependentHeadingsAndCadence() {
        RemiliaPattern p = new RemiliaPattern();
        p.idleScale = 1;
        step(p,true,1);
        assertEquals(15,p.field.size());
        assertEquals(0,p.field.get(0).angle,0);
        assertEquals(30,p.field.get(6).angle,0);
        assertEquals(15,p.field.get(12).angle,0);
        step(p,true,25);
        assertEquals(18,p.field.size());
        assertEquals(24,p.field.get(15).angle,0);
        step(p,true,580);
        int count = p.field.size();
        assertEquals(6*6 + 8*6 + 25*3,count);
        float x = p.field.get(0).x;
        step(p,true,70);
        assertEquals(count,p.field.size());
        assertTrue(p.field.get(0).x>x);
        step(p,true,10);
        assertEquals(count+15,p.field.size());
    }
    @Test public void saveRestoresPositionsPatternClocksAndRealTimeImmunity() {
        RemiliaPattern p = new RemiliaPattern();
        step(p,false,100);
        assertEquals(18,p.field.size());
        p.field.immunity=.8f;
        RemiliaPattern restored = new RemiliaPattern(); restored.load(p.save());
        step(p,true,50); step(restored,true,50);
        assertEquals(.3f,p.field.immunity,.001f);
        assertArrayEquals(p.save().getFloatArray("bullets"),restored.save().getFloatArray("bullets"),0);
    }
    @Test public void sweptHitIncludesFilledCenterAndSharesImmunity() {
        BulletField f = new BulletField(new BulletField.Type("test",19,7,0,18));
        f.spawn(0,50,50,0); f.spawn(0,50,50,0);
        f.advance(.01f,.03f,0,50,100,50,2,.8f,100,100);
        assertEquals(18,f.pendingDamage); assertEquals(1,f.size());
        f.pendingDamage=0;
        f.advance(.2f,.79f,50,50,50,50,2,.8f,100,100);
        assertEquals(0,f.pendingDamage);
        f.advance(.01f,.02f,50,50,50,50,2,.8f,100,100);
        assertEquals(18,f.pendingDamage); assertEquals(0,f.size());
    }
}
