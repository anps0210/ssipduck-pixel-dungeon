package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.watabou.noosa.Game;

/** Scene-owned stream. Its completion is consumed by the scene at an actor-safe boundary. */
public final class RemiliaOutro {
	private volatile boolean suspended;
	private final YogDzewa boss;
	private Music track;
	private volatile boolean complete;
	private float volume = -1;
	private long retryAfter;

	public RemiliaOutro(YogDzewa boss) {
		this.boss = boss;
		com.watabou.noosa.audio.Music.INSTANCE.end();
		open();
	}

	private void open() {
		try {
			track = Gdx.audio.newMusic(Gdx.files.internal(RemiliaRage.TRACK));
			track.setLooping(false);
			track.setOnCompletionListener(m -> { if (m == track) complete = true; });
			volume = -1;
			updateVolume();
			track.play();
			if (boss.outroPosition > 0) track.setPosition(boss.outroPosition);
		} catch (RuntimeException ex) {
			Game.reportException(ex);
			close();
			retryAfter = com.badlogic.gdx.utils.TimeUtils.millis()+3000;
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

	public void suspend() {
		if (track == null || complete) return;
		boss.outroPosition = Math.max(boss.outroPosition,track.getPosition());
		suspended = true;
		track.pause();
	}

	public boolean update() {
		if (complete) return true;
		if (track == null && com.badlogic.gdx.utils.TimeUtils.millis() >= retryAfter) open();
		if (track == null) return false;
		if (suspended) {
			suspended = false;
			track.play();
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
