package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.LifecycleListener;
import com.badlogic.gdx.audio.Music;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.Game;

/** Stream long clips instead of Android SoundPool's limited decoded sample buffer. */
public final class FuriosoAudio implements LifecycleListener {
    private final Music[] tracks=new Music[3];
    private final boolean[] resume=new boolean[3];
    private boolean started,finalStarted,closed;
    public static final float FINAL_VOICE_DURATION=2.901333f;
    public static float envelope(float elapsed,float duration){
        return Math.max(0,Math.min(1,Math.min(elapsed/.8f,(duration-elapsed)/.8f)));
    }
    public static float finalVoiceStart(float duration){return Math.max(0,duration-FINAL_VOICE_DURATION);}
    public FuriosoAudio(){
        String[] names={"gone-angels","pain-aishiteru","final-voice"};
        for(int i=0;i<3;i++)try{
            tracks[i]=Gdx.audio.newMusic(Gdx.files.internal("music/furioso/"+names[i]+".ogg"));
        }catch(RuntimeException e){Game.reportException(e);}
        Gdx.app.addLifecycleListener(this);
    }
    public void update(float elapsed,float duration){
        if(closed)return;
        float music=SPDSettings.music()?SPDSettings.musicVol()*SPDSettings.musicVol()/100f:0;
        float voice=SPDSettings.soundFx()?SPDSettings.SFXVol()*SPDSettings.SFXVol()/100f:0;
        float fade=envelope(elapsed,duration);
        if(!started){
            started=true;
            if(tracks[0]!=null){tracks[0].setVolume(0);tracks[0].play();}
            if(tracks[1]!=null){tracks[1].setVolume(voice);tracks[1].play();}
        }
        if(tracks[0]!=null)tracks[0].setVolume(music*fade*.75f);
        if(tracks[1]!=null)tracks[1].setVolume(voice);
        if(tracks[2]!=null)tracks[2].setVolume(voice);
        // Duck the dungeon music without replacing its playlist or playback position.
        com.watabou.noosa.audio.Music.INSTANCE.volume(music*(1-.9f*fade));
        if(!finalStarted && elapsed>=finalVoiceStart(duration)){
            finalStarted=true;
            if(tracks[2]!=null)tracks[2].play();
        }
    }
    public void close(){
        if(closed)return;
        closed=true;Gdx.app.removeLifecycleListener(this);
        for(Music track:tracks)if(track!=null)try{track.dispose();}catch(RuntimeException e){Game.reportException(e);}
        com.watabou.noosa.audio.Music.INSTANCE.volume(SPDSettings.musicVol()*SPDSettings.musicVol()/100f);
    }
    @Override public void pause(){
        if(closed)return;
        for(int i=0;i<tracks.length;i++)if(tracks[i]!=null){resume[i]=tracks[i].isPlaying();tracks[i].pause();}
    }
    @Override public void resume(){
        if(closed)return;
        for(int i=0;i<tracks.length;i++)if(tracks[i]!=null && resume[i])tracks[i].play();
    }
    @Override public void dispose(){close();}
}
