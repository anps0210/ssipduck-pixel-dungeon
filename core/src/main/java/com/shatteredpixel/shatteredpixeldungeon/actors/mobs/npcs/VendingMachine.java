package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.ImpShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.entrance.EntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.exit.ExitRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.VendingMachineSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import java.util.Random;

/** A rare, stationary dispenser. Never participates in combat or level item decks. */
public class VendingMachine extends NPC {
    public static final int PRICE = 1000;
    private long rewardSeed;
    private int purchases;
    {
        spriteClass = VendingMachineSprite.class;
        properties.add(Property.IMMOVABLE);
    }
    @Override public void damage(int amount, Object source) {}
    @Override public boolean add(Buff buff) { return false; }
    @Override public boolean reset() { return true; }
    @Override public int defenseSkill(Char enemy) { return INFINITE_EVASION; }

    /** Separate RNG: stable across reloads, does not alter dungeon generation. 50% of runs. */
    public static int scheduledDepth(long seed) {
        Random rng = new Random(seed ^ 0x56454E44494E474CL);
        if (!rng.nextBoolean()) return -1;
        int floor = rng.nextInt(20);
        return (floor / 4) * 5 + floor % 4 + 1;
    }

    public static void spawn(Level level) {
        if (Dungeon.vendingMachineSpawned || Dungeon.branch != 0
                || Dungeon.depth != scheduledDepth(Dungeon.seed) || !(level instanceof RegularLevel)) return;
        ArrayList<Integer> cells = new ArrayList<>();
        for (int cell = 0; cell < level.length(); cell++)
            if (validCell((RegularLevel) level, cell)) cells.add(cell);
        if (cells.isEmpty()) return; // Never relax safety constraints to force a spawn.
        Random rng = new Random(Dungeon.seed ^ 0x4D414348494E45L);
        VendingMachine machine = new VendingMachine();
        machine.pos = cells.get(rng.nextInt(cells.size()));
        machine.rewardSeed = rng.nextLong();
        level.mobs.add(machine);
        Dungeon.vendingMachineSpawned = true;
    }

    public static boolean restrictedTerrain(int tile) {
        switch (tile) {
            case Terrain.CHASM: case Terrain.DOOR: case Terrain.OPEN_DOOR:
            case Terrain.LOCKED_DOOR: case Terrain.HERO_LKD_DR: case Terrain.CRYSTAL_DOOR:
            case Terrain.SECRET_DOOR: case Terrain.ENTRANCE: case Terrain.ENTRANCE_SP:
            case Terrain.EXIT: case Terrain.LOCKED_EXIT: case Terrain.UNLOCKED_EXIT: return true;
            default: return false;
        }
    }

    public static boolean validCell(RegularLevel level, int cell) {
        int x = cell % level.width(), y = cell / level.width();
        if (x < 1 || y < 1 || x >= level.width()-1 || y >= level.height()-1) return false;
        Room room = level.room(cell);
        if (!(room instanceof StandardRoom) || room instanceof EntranceRoom
                || room instanceof ExitRoom || room instanceof ImpShopRoom) return false;
        int tile = level.map[cell];
        if (tile != Terrain.EMPTY && tile != Terrain.EMPTY_DECO && tile != Terrain.GRASS) return false;
        if (level.heaps.get(cell) != null || level.traps.get(cell) != null || level.plants.get(cell) != null) return false;
        for (Mob mob : level.mobs) if (mob.pos == cell) return false;
        // Clear 3x3 floor space also prevents the immovable NPC from sealing a corridor.
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            int near = cell + dx + dy * level.width();
            if (restrictedTerrain(level.map[near]) || !level.passable[near]
                    || level.room(near) != room || near == level.entrance() || near == level.exit()) return false;
        }
        return true;
    }

    /** Explicit auxiliary-item allowlist. No equipment, potions, scrolls, quests or debug items. */
    public static ArrayList<Class<? extends Item>> rewardTypes() {
        ArrayList<Class<? extends Item>> result = new ArrayList<>();
        for (Class<?> cls : Generator.Category.SEED.classes) {
            // Rotberry is a quest reward, even though it appears in the generator's seed list.
            if (cls != com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry.Seed.class)
                result.add(cls.asSubclass(Item.class));
        }
        for (Class<?> cls : Generator.Category.STONE.classes) result.add(cls.asSubclass(Item.class));
        java.util.Collections.addAll(result, Stylus.class, Bomb.class, Honeypot.class,
                Ankh.class, Torch.class, ArcaneResin.class, LiquidMetal.class);
        result.removeIf(cls -> Challenges.isItemBlocked(Reflection.newInstance(cls)));
        return result;
    }

    /** Transaction core kept independent of UI; failed purchases do not advance the reward sequence. */
    public Item purchase() {
        if (Dungeon.gold < PRICE) return null;
        ArrayList<Class<? extends Item>> types = rewardTypes();
        if (types.isEmpty()) return null;
        Random rng = new Random(rewardSeed);
        for (int i = 0; i < purchases; i++) rng.nextLong();
        Item item = Reflection.newInstance(types.get(new Random(rng.nextLong()).nextInt(types.size())));
        if (item == null) return null;
        item.quantity(1);
        Dungeon.gold -= PRICE;
        purchases++;
        return item;
    }

    @Override public boolean interact(Char c) {
        if (c != Dungeon.hero) return true;
        Game.runOnRenderThread(() -> GameScene.show(new WndOptions(sprite(), name(),
                Messages.get(this, "offer", PRICE, Dungeon.gold), Messages.get(this, "buy"), Messages.get(this, "cancel")) {
            @Override protected void onSelect(int index) {
                if (index != 0 || !Dungeon.level.mobs.contains(VendingMachine.this)
                        || !Dungeon.level.adjacent(Dungeon.hero.pos, pos)) return;
                Item item = purchase();
                if (item == null) { GLog.w(Messages.get(VendingMachine.this, "no_gold", PRICE)); return; }
                if (item.collect(Dungeon.hero.belongings.backpack)) {
                    GLog.p(Messages.get(VendingMachine.this, "received", item.name()));
                } else {
                    Dungeon.level.drop(item, Dungeon.hero.pos).sprite.drop(pos);
                    GLog.i(Messages.get(VendingMachine.this, "dropped", item.name()));
                }
                Item.updateQuickslot();
                Dungeon.hero.spendAndNext(1f);
            }
        }));
        return true;
    }

    @Override public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put("vending_seed", rewardSeed);
        bundle.put("vending_purchases", purchases);
    }
    @Override public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        rewardSeed = bundle.getLong("vending_seed");
        purchases = Math.max(0, bundle.getInt("vending_purchases"));
    }
}
