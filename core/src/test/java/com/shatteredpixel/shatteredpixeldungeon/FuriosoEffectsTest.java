package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoEffects;
import com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoTiming;
import com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoEffects.Clip;
import com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoEffects.Cue;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndFurioso;
import org.junit.Test;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import static org.junit.Assert.*;

public class FuriosoEffectsTest {
    @Test public void layersFollowTwelveStageOrderWithRepeatedShotsAndDaggers(){
        Cue[] cues=FuriosoEffects.choreography();
        Clip[] order={Clip.PISTOL,Clip.PISTOL,Clip.LANCE,Clip.HAMMER,Clip.KATANA,
            Clip.DAGGER,Clip.DAGGER,Clip.DAGGER,Clip.MACE,Clip.HATCHET,Clip.GREATSWORD,
            Clip.DUAL_HIT,Clip.SHOTGUN,Clip.DOWN,Clip.UP,Clip.FINAL};
        assertEquals(order.length,cues.length);
        for(int i=0;i<cues.length;i++){
            assertEquals(order[i],cues[i].swing);
            assertEquals(-1,cues[i].swingFrame(-.01f));
            assertEquals(-1,cues[i].swingFrame(WndFurioso.SOUND_DURATION));
            assertEquals(-1,cues[i].hitFrame(WndFurioso.SOUND_DURATION));
        }
        assertNull(cues[4].hit); // katana: only spatial cuts
        assertNull(cues[9].hit); // hatchet: no extra hit layer
        assertNull(cues[11].hit); // X itself is the impact, no extra swing
        assertEquals(-1,cues[5].direction);
        assertEquals(1,cues[6].direction);
        assertEquals(-1,cues[7].direction);
    }
    @Test public void separateHitsLandOnExistingAudioCuesAndFinalDamageTime(){
        Cue[] cues=FuriosoEffects.choreography();
        int[] indices={5,6,7,13,14,15};
        float[] audio={3.30f,3.49f,3.735f,8.385f,9.015f,WndFurioso.STRIKES};
        for(int i=0;i<indices.length;i++){
            Cue cue=cues[indices[i]];
            assertEquals(audio[i],cue.start+cue.hitDelay,.00001f);
            assertEquals(-1,cue.hitFrame(audio[i]-.001f));
            assertEquals(0,cue.hitFrame(audio[i]+.001f));
            assertTrue(cue.swingFrame(audio[i]+.0001f)>=0);
            assertTrue(cue.start+cue.hitDelay+cue.hit.duration()<WndFurioso.SOUND_DURATION-WndFurioso.RETURN);
        }
    }
    @Test public void absoluteClockSkipsToCorrectFrameAndDoesNotReplayAfterHitch(){
        assertEquals(0,Clip.DOWN.frameAt(0));
        assertEquals(1,Clip.DOWN.frameAt(.036f));
        assertEquals(4,Clip.DOWN.frameAt(.20f));
        assertEquals(-1,Clip.DOWN.frameAt(.351f));
        for(Clip clip:Clip.values()){
            assertEquals(-1,clip.frameAt(-.001f));
            assertEquals(clip.count()-1,clip.frameAt(clip.duration()-.001f));
            assertEquals(-1,clip.frameAt(clip.duration()));
        }
        assertEquals(12,Clip.FINAL.count());
        assertEquals(12,Clip.GREATSWORD.count());
    }
    @Test public void daggerIntervalsHalveWithoutDesynchronizingMovement(){
        Cue[] cues=FuriosoEffects.choreography();
        float first=cues[5].start+cues[5].hitDelay;
        float second=cues[6].start+cues[6].hitDelay;
        float third=cues[7].start+cues[7].hitDelay;
        assertEquals(.19f,second-first,.0001f);
        assertEquals(.245f,third-second,.0001f);
        assertEquals(first,WndFurioso.audioTime(1.59f),.0001f);
        assertEquals(second,WndFurioso.audioTime(1.82f),.0001f);
        assertEquals(third,WndFurioso.audioTime(2.05f),.0001f);
        assertEquals(WndFurioso.ZOOM,WndFurioso.ENTER,0); // no startup-sound waiting period
    }
    @Test public void risingFollowThroughFacesAwayThenTurnsForFinalSlash(){
        assertFalse(FuriosoTiming.facingAway(FuriosoTiming.clock(8.82f)));
        assertTrue(FuriosoTiming.facingAway(FuriosoTiming.clock(9.45f)));
        assertTrue(FuriosoTiming.facingAway(FuriosoTiming.clock(10f)));
        assertFalse(FuriosoTiming.facingAway(FuriosoTiming.clock(10.10f)));
        assertTrue(FuriosoEffects.swingCenterX(Clip.UP,-1,60,120,40,20)<60);
        assertTrue(FuriosoEffects.swingCenterX(Clip.FINAL,1,60,120,40,20)>60);
        assertTrue(FuriosoEffects.swingFlipped(Clip.UP,-1));
        assertTrue(FuriosoEffects.swingFlipped(Clip.FINAL,1));
        assertTrue(FuriosoEffects.swingFlipped(Clip.LANCE,1));
        assertFalse(FuriosoEffects.swingFlipped(Clip.LANCE,-1));
    }
    @Test public void largeSizesStayUnchangedAndFlashesAreBrief(){
        for(Clip clip:new Clip[]{Clip.GREATSWORD,Clip.FINAL,Clip.DUAL_HIT})
            assertEquals(1f,FuriosoEffects.sizeMultiplier(clip),0);
        for(Clip clip:new Clip[]{Clip.PISTOL,Clip.LANCE,Clip.HAMMER,Clip.KATANA,Clip.DAGGER,Clip.MACE,Clip.HATCHET,Clip.SHOTGUN,Clip.DOWN,Clip.UP})
            assertEquals(1.3f,FuriosoEffects.sizeMultiplier(clip),0);
        for(float cue:new float[]{1.34f,2.78f,6.22f,7.12f,7.84f,10.47f}){
            float time=FuriosoTiming.clock(cue);
            assertEquals(0,FuriosoTiming.flash(time-.001f),0);
            assertTrue(FuriosoTiming.flash(time+.015f)>0);
            assertEquals(0,FuriosoTiming.flash(time+.13f),0);
        }
    }
    @Test public void finishingInvertLastsOneSecondAndImpactMotionSettles(){
        float end=WndFurioso.STRIKES;
        assertFalse(FuriosoTiming.inverted(end-.001f));
        assertTrue(FuriosoTiming.inverted(end));
        assertTrue(FuriosoTiming.inverted(end+.999f));
        assertFalse(FuriosoTiming.inverted(end+1f));
        assertTrue(FuriosoTiming.impactPulse(end)>0);
        assertEquals(0,FuriosoTiming.impactPulse(end+.19f),0);
        assertTrue(FuriosoEffects.greatswordOffset(30,180,320)>0);
        assertFalse(FuriosoEffects.swingFlipped(Clip.HAMMER,-1));
        assertTrue(FuriosoEffects.swingFlipped(Clip.MACE,1));
    }
    @Test public void fadingFramesStayRegisteredWithoutEditingTheAtlas() throws Exception {
        BufferedImage atlas=ImageIO.read(new File("src/main/assets/"+Assets.Effects.FURIOSO));
        for(Clip clip:new Clip[]{Clip.DUAL_HIT,Clip.FINAL}){
            float previous=-1;
            for(int f=clip==Clip.DUAL_HIT?2:7;f<clip.count();f++){
                int top=64,bottom=0;
                for(int y=0;y<64;y++)for(int x=0;x<64;x++)if((atlas.getRGB(f*64+x,clip.row*64+y)>>>24)!=0){
                    top=Math.min(top,y);bottom=Math.max(bottom,y+1);
                }
                float anchor=(clip==Clip.FINAL?bottom:(top+bottom)/2f)+FuriosoEffects.registrationY(clip,f);
                if(previous>=0)assertEquals(previous,anchor,1.01f);
                previous=anchor;
            }
        }
    }
    @Test public void finalTempoAndLetterboxShareTheActualImpactClock(){
        float start=FuriosoTiming.clock(10.10f),hit=FuriosoTiming.clock(10.47f);
        assertEquals(.37f*1.3f,hit-start,.0001f);
        assertTrue(FuriosoTiming.letterbox(start)>FuriosoTiming.LETTERBOX);
        assertTrue(FuriosoTiming.letterbox(start+.2f)>FuriosoTiming.letterbox(start+.1f));
        assertTrue(FuriosoTiming.letterbox(hit-.001f)>.24f);
        assertEquals(FuriosoTiming.LETTERBOX,FuriosoTiming.letterbox(hit+.081f),0);
        for(float source=0;source<14;source+=.013f)
            assertEquals(source,FuriosoTiming.sourceTime(FuriosoTiming.clock(source)),.0001f);
        Cue finalCut=FuriosoEffects.choreography()[15];
        assertEquals(2,finalCut.swingFrame(FuriosoTiming.clock(10.34f+.075f)));
        for(float source:new float[]{3.30f,3.68f,4.17f,10.47f}){
            float time=FuriosoTiming.clock(source);
            assertTrue(Math.abs(FuriosoTiming.barAngle(time+.08f))>1);
            assertTrue(Math.abs(FuriosoTiming.barAngle(time+.23f))<=3.5f); // next dagger hit may already begin
        }
    }
    @Test public void thirdDaggerLandsFartherAwayWithoutMovingTheGreatswordTarget(){
        float first=WndFurioso.motion(WndFurioso.audioTime(1.59f),0);
        float third=WndFurioso.motion(WndFurioso.audioTime(2.05f),0);
        assertTrue(third<first-.2f);
        for(float cue:new float[]{2.05f,2.19f,2.54f,2.70f,2.79f,2.94f})
            assertEquals(.49f,WndFurioso.motion(WndFurioso.audioTime(cue),2),.0001f);
    }
    @Test public void eachHitClosesBarsAndKeepsItsTiltUntilNextAction(){
        for(float source:new float[]{.20f,.71f,1.34f,1.96f,2.78f,4.92f,5.59f,6.22f,7.12f,7.84f,8.82f,9.45f}){
            float hit=FuriosoTiming.clock(source);
            assertTrue(FuriosoTiming.letterbox(hit-.03f)>FuriosoTiming.letterbox(hit-.18f));
            assertEquals(FuriosoTiming.LETTERBOX,FuriosoTiming.letterbox(hit),.0001f);
            assertEquals(FuriosoTiming.barAngle(hit+.08f),FuriosoTiming.barAngle(hit+.25f),.0001f);
            assertTrue(Math.abs(FuriosoTiming.barAngle(hit+.25f))>1);
        }
    }
    @Test public void returnBeginsWhenInversionEndsAndDeadSpriteCleanupIsSafe(){
        assertEquals(1,WndFurioso.HOLD,0);
        assertFalse(FuriosoTiming.inverted(WndFurioso.STRIKES+WndFurioso.HOLD));
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob dead=new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat();
        dead.HP=0;dead.sprite=null;
        WndFurioso.restoreVisibility(dead,true); // Previously dereferenced the removed sprite at exit.
        WndFurioso.restoreVisibility(new com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero(),true);
        WndFurioso.restoreVisibility(null,true);
    }
    @Test public void barsGrowThroughoutEachIntervalAndResetExactlyOnHit(){
        float previous=0;
        for(float source:new float[]{.20f,.71f,1.34f,1.96f,2.78f,3.30f,3.68f,4.17f,4.92f,5.59f,6.22f,7.12f,7.84f,8.82f,9.45f,10.47f}){
            float hit=FuriosoTiming.clock(source),gap=hit-previous;
            assertTrue(FuriosoTiming.letterbox(previous+gap*.2f)>FuriosoTiming.LETTERBOX);
            assertTrue(FuriosoTiming.letterbox(previous+gap*.6f)>FuriosoTiming.letterbox(previous+gap*.2f));
            assertEquals(FuriosoTiming.LETTERBOX,FuriosoTiming.letterbox(hit),.0001f);
            previous=hit;
        }
    }
    @Test public void musicFadesAtBothEndsAndFinalVoiceFinishesWithWindow(){
        float duration=WndFurioso.DURATION;
        assertEquals(0,com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoAudio.envelope(0,duration),0);
        assertEquals(.5f,com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoAudio.envelope(.4f,duration),.0001f);
        assertEquals(1,com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoAudio.envelope(2,duration),0);
        assertEquals(0,com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoAudio.envelope(duration,duration),0);
        assertEquals(duration,com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoAudio.finalVoiceStart(duration)
            +com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoAudio.FINAL_VOICE_DURATION,.0001f);
    }
    @Test public void shippedAtlasHasEveryReferencedCellAndFixedBounds() throws Exception {
        BufferedImage atlas=ImageIO.read(new File("src/main/assets/"+Assets.Effects.FURIOSO));
        assertEquals(768,atlas.getWidth());assertEquals(1088,atlas.getHeight());
        for(Clip clip:Clip.values()){
            assertTrue(clip.left>0 && clip.top>0 && clip.right<64 && clip.bottom<64);
            for(int f=0;f<clip.count();f++){
                int occupied=0;
                for(int y=0;y<64;y++)for(int x=0;x<64;x++){
                    int a=atlas.getRGB(f*64+x,clip.row*64+y)>>>24;
                    assertTrue(a==0 || a==255);
                    if(a!=0){occupied++;assertTrue(x>=clip.left && x<clip.right && y>=clip.top && y<clip.bottom);}
                }
                if(f<3)assertTrue(occupied>0);
            }
        }
    }
}
