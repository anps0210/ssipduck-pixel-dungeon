package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VendingMachine;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.EmptyRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.TreasuryRoom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.watabou.utils.Bundle;
import com.watabou.utils.SparseArray;
import org.junit.Test;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import static org.junit.Assert.*;

public class VendingMachineTest {
    static class TestLevel extends SewerLevel {
        Room testRoom = new EmptyRoom();
        TestLevel() {
            setSize(11,11);
            Arrays.fill(map, Terrain.EMPTY);
            Arrays.fill(passable,true);
            transitions = new java.util.ArrayList<>();
            mobs = new HashSet<>(); heaps = new SparseArray<>();
            traps = new SparseArray<>(); plants = new SparseArray<>();
        }
        @Override public Room room(int cell) { return testRoom; }
        @Override public int entrance() { return 0; }
        @Override public int exit() { return length()-1; }
    }
    @Test public void scheduleIsStableAboutHalfOfRunsAndNeverBossFloors() {
        Random seeds = new Random(1234); int count=0;
        for (int i=0;i<10000;i++) {
            long seed=seeds.nextLong(); int depth=VendingMachine.scheduledDepth(seed);
            assertEquals(depth,VendingMachine.scheduledDepth(seed));
            if(depth==-1)continue;
            count++;
            assertTrue(depth>=1 && depth<=24 && depth%5!=0);
        }
        assertTrue(count>4800 && count<5200);
    }
    @Test public void allDoorStairAndChasmVariantsExcludeTheirEntireThreeByThree() {
        TestLevel level=new TestLevel(); int center=60;
        assertTrue(VendingMachine.validCell(level,center));
        int[] forbidden={Terrain.DOOR,Terrain.OPEN_DOOR,Terrain.SECRET_DOOR,Terrain.LOCKED_DOOR,
                Terrain.HERO_LKD_DR,Terrain.CRYSTAL_DOOR,Terrain.CHASM,Terrain.ENTRANCE,
                Terrain.ENTRANCE_SP,Terrain.EXIT,Terrain.LOCKED_EXIT,Terrain.UNLOCKED_EXIT};
        for(int tile:forbidden)for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++) {
            int pos=center+dx+dy*level.width();level.map[pos]=tile;
            assertFalse("tile "+tile+" at "+pos,VendingMachine.validCell(level,center));
            level.map[pos]=Terrain.EMPTY;
        }
        level.map[center+2]=Terrain.DOOR;
        assertTrue(VendingMachine.validCell(level,center));
        level.testRoom=new TreasuryRoom();assertFalse(VendingMachine.validCell(level,center));
        level.testRoom=new EmptyRoom();level.passable[center+1]=false;
        assertFalse(VendingMachine.validCell(level,center));
    }
    @Test public void spawnIsAtMostOneAcrossLevelsAndBranches() {
        long oldSeed=Dungeon.seed;int oldDepth=Dungeon.depth,oldBranch=Dungeon.branch;
        boolean oldSpawned=Dungeon.vendingMachineSpawned;
        try {
            Dungeon.seed=1;
            while(VendingMachine.scheduledDepth(Dungeon.seed)<0)Dungeon.seed++;
            Dungeon.depth=VendingMachine.scheduledDepth(Dungeon.seed);
            Dungeon.vendingMachineSpawned=false;Dungeon.branch=1;
            TestLevel level=new TestLevel();VendingMachine.spawn(level);assertTrue(level.mobs.isEmpty());
            Dungeon.branch=0;VendingMachine.spawn(level);assertEquals(1,level.mobs.size());
            assertTrue(Dungeon.vendingMachineSpawned);
            VendingMachine.spawn(level);assertEquals(1,level.mobs.size());
            TestLevel another=new TestLevel();VendingMachine.spawn(another);assertTrue(another.mobs.isEmpty());
        }finally{Dungeon.seed=oldSeed;Dungeon.depth=oldDepth;Dungeon.branch=oldBranch;Dungeon.vendingMachineSpawned=oldSpawned;}
    }
    @Test public void poolContainsOnlyAuxiliaryItemsAndNeverQuestSeed() {
        assertEquals(30,VendingMachine.rewardTypes().size());
        assertTrue(VendingMachine.rewardTypes().contains(Stylus.class));
        assertFalse(VendingMachine.rewardTypes().contains(Rotberry.Seed.class));
        for(Class<? extends Item> cls:VendingMachine.rewardTypes()) {
            assertFalse(Weapon.class.isAssignableFrom(cls));assertFalse(Armor.class.isAssignableFrom(cls));
            assertFalse(Artifact.class.isAssignableFrom(cls));assertFalse(Potion.class.isAssignableFrom(cls));
            assertFalse(Scroll.class.isAssignableFrom(cls));
        }
    }
    @Test public void exactPriceOneItemAndReloadPreservesRewardSequence() {
        int oldGold=Dungeon.gold;
        try {
            VendingMachine machine=new VendingMachine();
            Dungeon.gold=999;assertNull(machine.purchase());assertEquals(999,Dungeon.gold);
            Dungeon.gold=1000;Item first=machine.purchase();assertNotNull(first);
            assertEquals(1,first.quantity());assertEquals(0,Dungeon.gold);
            Bundle saved=new Bundle();machine.storeInBundle(saved);
            VendingMachine restored=new VendingMachine();restored.restoreFromBundle(saved);
            for(int i=0;i<100;i++) {
                Dungeon.gold=2000;Item a=machine.purchase();Item b=restored.purchase();
                assertNotNull(a);assertEquals(a.getClass(),b.getClass());
                assertEquals(1,b.quantity());assertEquals(0,Dungeon.gold);
            }
        }finally{Dungeon.gold=oldGold;}
    }
    @Test public void animationAtlasHasSixActual32PixelFrames() throws Exception {
        java.awt.image.BufferedImage image=javax.imageio.ImageIO.read(new java.io.File("src/main/assets/sprites/vending-machine.png"));
        assertEquals(192,image.getWidth());assertEquals(32,image.getHeight());
        assertTrue(image.getColorModel().hasAlpha());
    }
}
