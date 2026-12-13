package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.effects.RemiliaRage;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;
import org.junit.Test;
import static org.junit.Assert.*;

public class RemiliaRageTest {
    @Test public void absorptionUsesTheFirstArrivalAndFinishesAtThirty() {
        assertEquals(0,RemiliaRage.health(21,0,1000));
        assertEquals(0,RemiliaRage.health(RemiliaRage.FIRST_ARRIVAL,0,1000));
        assertEquals(500,RemiliaRage.health((RemiliaRage.FIRST_ARRIVAL+30)/2,0,1000));
        assertEquals(1000,RemiliaRage.health(30,0,1000));
        assertEquals(1000,RemiliaRage.health(39,0,1000));
        assertEquals(1,RemiliaRage.impactDamage(1));
        assertEquals(4,RemiliaRage.impactDamage(7));
        assertEquals(4,RemiliaRage.impactDamage(8));
    }

    @Test public void weaponStillFormsAfterHealingAndFinishesBeforeRotation() {
        assertEquals(0,RemiliaRage.formation(RemiliaRage.FORM_START),0);
        float atHeal=RemiliaRage.formation(RemiliaRage.FULL_HP);
        assertTrue(atHeal>0 && atHeal<1);
        assertTrue(RemiliaRage.formation(32)>atHeal);
        assertTrue(RemiliaRage.weaponSize(32)>RemiliaRage.weaponSize(30));
        assertEquals(1,RemiliaRage.formation(RemiliaRage.SPIN),0);
        assertEquals(.21f,RemiliaRage.IMPACT-RemiliaRage.THROW,.0001f);
    }

    @Test public void impactStateIsConsumedOnceAcrossSavesAndBossRemainsInvincible() {
        YogDzewa boss = new YogDzewa();
        boss.die(this);
        boss.advanceRage(29);
        assertTrue(boss.inRageIntro());
        assertTrue(boss.HP>0 && boss.HP<boss.HT);
        boss.advanceRage(36);
        assertTrue(boss.beginSurvival());
        boss.outroPosition=36;
        Bundle b = new Bundle();
        boss.storeInBundle(b);
        YogDzewa loaded=new YogDzewa();
        try {
            loaded.restoreFromBundle(b);
            assertTrue(loaded.inSurvival());
            assertFalse(loaded.beginSurvival());
            loaded.damage(10000,this);
            loaded.die(this);
            assertEquals(loaded.HT,loaded.HP);
            assertFalse(loaded.rageMusicEnded);
        } finally { BossHealthBar.assignBoss(null); }
    }

    @Test public void survivalRestoresContactWithoutResumingTheOldEmitter() {
        RemiliaPattern p=new RemiliaPattern();
        p.field.spawn(0,100,100,0);
        p.discard();
        p.advanceRagePattern(35,1,100,100,100,100,50,50,500,500);
        assertEquals(0,p.field.size());
        assertEquals(0,p.field.pendingDamage);
        p.field.spawn(0,100,100,0);
        p.advanceRagePattern(36,.01f,100,100,100,100,50,50,500,500);
        assertTrue(p.field.pendingDamage>0);
    }
}
