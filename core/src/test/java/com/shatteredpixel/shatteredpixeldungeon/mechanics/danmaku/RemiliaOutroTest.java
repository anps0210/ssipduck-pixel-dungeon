package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;
import org.junit.Test;
import static org.junit.Assert.*;

public class RemiliaOutroTest {
    @Test public void emptyBarAndOutroPositionSurviveReloadAndFurtherHits() {
        YogDzewa boss = new YogDzewa();
        boss.die(this);
        assertEquals(0, boss.HP);
        assertTrue(boss.isAlive());
        assertTrue(boss.playingOutro());
        boss.outroPosition = 61.5f;
        boss.damage(99, this);
        boss.die(this);
        Bundle data = new Bundle();
        boss.storeInBundle(data);
        YogDzewa restored = new YogDzewa();
        try {
            restored.restoreFromBundle(data);
            assertEquals(0, restored.HP);
            assertTrue(restored.isAlive());
            assertTrue(restored.isInvulnerable(getClass()));
            assertTrue(restored.playingOutro());
            assertEquals(61.5f, restored.outroPosition, 0);
        } finally {
            BossHealthBar.assignBoss(null);
        }
    }
}
