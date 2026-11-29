package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoEffects;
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
        float[] audio={3.30f,3.68f,4.17f,8.82f,9.45f,WndFurioso.STRIKES};
        for(int i=0;i<indices.length;i++){
            Cue cue=cues[indices[i]];
            assertEquals(audio[i],cue.start+cue.hitDelay,.00001f);
            assertEquals(-1,cue.hitFrame(audio[i]-.001f));
            assertEquals(0,cue.hitFrame(audio[i]+.001f));
            assertTrue(cue.swingFrame(audio[i])>=0);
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
