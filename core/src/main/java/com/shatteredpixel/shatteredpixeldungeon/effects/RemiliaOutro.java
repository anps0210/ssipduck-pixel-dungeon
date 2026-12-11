package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.watabou.noosa.Game;

/** Scene-owned stream. Its completion is consumed by the scene at an actor-safe boundary. */
public final class RemiliaOutro {
	private static final float LENGTH = 133.04f;
	private final YogDzewa boss;
	private Music track;
	private volatile boolean complete;
	private float volume = -1;

	public RemiliaOutro(YogDzewa boss) {
		this.boss = boss;
		com.watabou.noosa.audio.Music.INSTANCE.end();
		try {
			track = Gdx.audio.newMusic(Gdx.files.internal(Assets.Music.REMILIA_OUTRO));
			track.setLooping(false);
			track.setOnCompletionListener(m -> complete = true);
			updateVolume();
			track.play();
			if (boss.outroPosition > 0) track.setPosition(Math.min(boss.outroPosition, LENGTH - .1f));
		} catch (RuntimeException ex) {
			Game.reportException(ex);
			close();
		}
	}

	private void updateVolume() {
		int setting = SPDSettings.music() ? SPDSettings.musicVol() : 0;
		float value = setting * setting / 100f;
		if (value != volume) {
			track.setVolume(value);
			volume = value;
		}
	}

	public boolean update(float delta) {
		if (complete) return true;
		if (track == null) {
			// A device without a working decoder must still allow the floor to finish.
			boss.outroPosition += delta;
			return boss.outroPosition >= LENGTH;
		}
		updateVolume();
		boss.outroPosition = Math.max(boss.outroPosition, track.getPosition());
		return complete;
	}

	public void close() {
		if (track != null) {
			track.setOnCompletionListener(null);
			track.dispose();
			track = null;
		}
	}
}
