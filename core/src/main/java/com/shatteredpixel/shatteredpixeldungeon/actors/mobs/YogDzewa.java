/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.effects.RemiliaRage;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku.RemiliaPattern;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.watabou.noosa.Game;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku.VampireIllusion;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.LarvaSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.YogSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;


public class YogDzewa extends Mob {

	{
		spriteClass = YogSprite.class;

		HP = HT = 1000;

		EXP = 50;

		//so that allies can attack it. States are never actually used.
		state = HUNTING;

		viewDistance = 12;

		properties.add(Property.BOSS);
		properties.add(Property.IMMOVABLE);
		properties.add(Property.DEMONIC);
		properties.add(Property.STATIC);
	}

	private static final int WAITING = 0, FIGHTING = 1, OUTRO = 2, DEAD = 3;
	private volatile int phase = WAITING;
	public volatile float outroPosition;
	public boolean restoredLegacyFight;
	private Object finalCause;

	public boolean encounterStarted() {
		return phase != WAITING;
	}

	public boolean playingOutro() {
		return phase == OUTRO;
	}
	public final RemiliaPattern normalPattern = new RemiliaPattern();
	private int moveTurns;
	private boolean returningHome;
	private volatile boolean rageSurvival;
	public boolean introPlaced, rageMusicEnded;
	private int rageInitialHP;
	public boolean inSurvival() { return playingOutro() && rageSurvival; }
	public boolean inRageIntro() { return playingOutro() && !rageSurvival; }

	public void advanceRage(float position) {
		if (!playingOutro()) return;
		HP = RemiliaRage.health(position,rageInitialHP,HT);

	}


	public boolean beginSurvival() {
		if (!inRageIntro()) return false;
		HP = HT;
		rageSurvival = true;
		return true;
	}

	public boolean normalPatternActive() {
		return phase == FIGHTING && Dungeon.level instanceof HallsBossLevel;
	}

	private void normalPatternTurn() {
		boolean moveNow = normalPattern.reachedTransition() ? !rooted && normalPattern.transitionMove()
				: ++moveTurns >= RemiliaPattern.MOVE_TURNS;
		if (moveNow && !rooted) {
			moveTurns = 0;
			int offset = Random.Int(8);
			for (int i = 0; i < 8; i++) {
				int next = pos + PathFinder.NEIGHBOURS8[(offset+i)%8];
				if (Dungeon.level.passable[next] && Actor.findChar(next) == null) {
					int from = pos;
					move(next);
					moveSprite(from, pos);
					break;
				}
			}
		}
		spend(TICK);
	}

	@Override
	protected boolean act() {
		if (phase == WAITING && Dungeon.level.heroFOV[pos]) notice();
		if (phase == FIGHTING) normalPatternTurn();
		else spend(TICK);
		return true;
	}

	@Override
	public boolean isAlive() {
		return phase != DEAD;
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return phase != FIGHTING || super.isInvulnerable(effect);
	}

	@Override
	public void damage(int dmg, Object src) {
		if (phase != FIGHTING) return;
		int before = HP;
		super.damage(dmg, src);
		if (HP > 0 && HP <= VampireIllusion.START_HP && Dungeon.level instanceof HallsBossLevel
				&& !normalPattern.inSpell() && !returningHome) {
			returnToArenaCenter();
		}
		normalPattern.observeHealth(HP);
		int taken = before - HP;
		if (taken > 0) {
			LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
			if (lock != null) lock.addTime(taken / (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) ? 3f : 2f));
		}
		if (HP <= RemiliaRage.ENTRY_HP) die(src);
	}

	public void returnToArenaCenter() {
		returningHome = true;
		try {
			int spawn = ((HallsBossLevel)Dungeon.level).bossSpawnCell();
			if (pos != spawn) {
				Char occupant = Actor.findChar(spawn);
				if (occupant != null) {
					int vacant = pos;
					for (int offset : PathFinder.NEIGHBOURS8) {
						int cell = spawn + offset;
						if (Dungeon.level.passable[cell] && Actor.findChar(cell) == null
								&& (!Char.hasProp(occupant, Property.LARGE) || Dungeon.level.openSpace[cell])) {
							vacant = cell;
							break;
						}
					}
					ScrollOfTeleportation.appear(occupant, vacant);
				}
				ScrollOfTeleportation.appear(this, spawn);
			}
			moveTurns = 0;
		} finally {
			returningHome = false;
		}
	}

	public void updateVisibility( Level level ){
		int viewDistance = 4;
		if (Dungeon.isChallenged(Challenges.DARKNESS)) {
			viewDistance = Math.min(viewDistance, 2);
		}
		level.viewDistance = viewDistance;
		if (Dungeon.hero != null) {
			if (Dungeon.hero.buff(Light.class) == null) {
				Dungeon.hero.viewDistance = level.viewDistance;
			}
			Dungeon.observe();
		}
	}

	@Override
	public void beckon( int cell ) {
	}

	@Override
	public void clearEnemy() {
		//do nothing
	}

	@Override
	public void die(Object cause) {
		if (phase == OUTRO || phase == DEAD) return;
		rageInitialHP = HP = Math.max(0, Math.min(HP,RemiliaRage.ENTRY_HP));
		finalCause = cause;
		phase = OUTRO;
		normalPattern.discard();
		if (Dungeon.hero != null) Badges.validateTakingTheMick(cause);
	}

	public void finishOutro() {
		if (phase != OUTRO) return;
		phase = DEAD;
		HP = 0;
		updateVisibility(Dungeon.level);

		GameScene.bossSlain();

		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && Statistics.spawnersAlive == 4){
			Badges.validateBossChallengeCompleted();
		} else {
			Statistics.qualifiedForBossChallengeBadge = false;
		}
		Statistics.bossScores[4] += 5000 + 1250*Statistics.spawnersAlive;

		Dungeon.level.unseal();
		super.die(finalCause);

		yell( Messages.get(this, "defeated") );
	}

	@Override
	public void notice() {
		if (phase == WAITING) {
			phase = FIGHTING;
			if (Dungeon.level instanceof HallsBossLevel) {
				HallsBossLevel arena = (HallsBossLevel)Dungeon.level;
				arena.revealArena();
				Game.runOnRenderThread(() -> {
					if (Dungeon.level == arena && normalPatternActive()) arena.playLevelMusic();
				});
			}
			BossHealthBar.assignBoss(this);
			yell(Messages.get(this, "notice"));
			for (Char ch : Actor.chars()){
				if (ch instanceof DriedRose.GhostHero){
					((DriedRose.GhostHero) ch).sayBoss();
				}
			}
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("phase", phase);
		bundle.put("remilia_outro", playingOutro());
		if (playingOutro()) {
			bundle.put("outro_position", outroPosition);
			bundle.put("rage_placed",introPlaced);
			bundle.put("rage_initial",rageInitialHP);
			bundle.put("rage_survival",rageSurvival);
			bundle.put("rage_song_ended",rageMusicEnded);
			bundle.put("hero_final_hit", finalCause == Dungeon.hero);
		} else if (phase == FIGHTING) {
			bundle.put("normal_pattern", normalPattern.save());
			bundle.put("normal_move_turns", moveTurns);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		// Old Yog saves used phases 1 through 5 for the active fight.
		restoredLegacyFight = bundle.contains("fist_summons");
		phase = bundle.getInt("phase") == 0 ? WAITING : FIGHTING;
		if (bundle.getBoolean("remilia_outro")) {
			phase = OUTRO;
			introPlaced = bundle.getBoolean("rage_placed");
			rageInitialHP = bundle.getInt("rage_initial");
			rageSurvival = bundle.getBoolean("rage_survival");
			rageMusicEnded = bundle.getBoolean("rage_song_ended");
			if (rageSurvival) HP = HT;
			outroPosition = bundle.getFloat("outro_position");
			if (bundle.getBoolean("hero_final_hit")) finalCause = Dungeon.hero;
		} else if (bundle.contains("normal_pattern")) {
			normalPattern.load(bundle.getBundle("normal_pattern"));
			moveTurns = bundle.getInt("normal_move_turns");
		}
		if (phase == FIGHTING) normalPattern.observeHealth(HP);
		if (phase != WAITING) BossHealthBar.assignBoss(this);
	}

	public static class Larva extends Mob {

		{
			spriteClass = LarvaSprite.class;

			HP = HT = 20;
			defenseSkill = 12;
			viewDistance = Light.DISTANCE;

			EXP = 5;
			maxLvl = -2;

			properties.add(Property.DEMONIC);
			properties.add(Property.BOSS_MINION);
		}

		@Override
		public int attackSkill( Char target ) {
			return 30;
		}

		@Override
		public int damageRoll() {
			return Random.NormalIntRange( 15, 25 );
		}

		@Override
		public int drRoll() {
			return super.drRoll() + Random.NormalIntRange(0, 4);
		}

	}

	//used so death to yog's ripper demons have their own rankings description
	public static class YogRipper extends RipperDemon {
		{
			maxLvl = -2;
			properties.add(Property.BOSS_MINION);
		}
	}
	public static class YogEye extends Eye {
		{
			maxLvl = -2;
			properties.add(Property.BOSS_MINION);
		}
	}
	public static class YogScorpio extends Scorpio {
		{
			maxLvl = -2;
			properties.add(Property.BOSS_MINION);
		}
	}
}
