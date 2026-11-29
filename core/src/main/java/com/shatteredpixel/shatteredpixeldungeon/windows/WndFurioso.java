package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoEffects;
import com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoTiming;
import com.shatteredpixel.shatteredpixeldungeon.effects.FuriosoAudio;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

/** Presentation only: never moves actors, rolls damage, or advances game time. */
public class WndFurioso extends Window {
    public static final float ZOOM=.45f;
    public static final float ENTER=ZOOM, STRIKES=FuriosoTiming.clock(10.47f), RETURN=.5f;
    public static final float SOUND_DURATION=FuriosoTiming.clock(13.696f);
    // Begin returning on the exact frame the one-second inversion ends.
    public static final float HOLD=1f;
    // Original choreography cues mapped to transients in the supplied audio (seconds).
    private static final float[][] AUDIO_CUES={
        {0,0},{.15f,.14f},{.21f,.20f},{.39f,.65f},{.45f,.71f},{.62f,1.23f},
        {.73f,1.34f},{.85f,1.90f},{.92f,1.96f},{1.02f,2.08f},
        {1.19f,2.55f},{1.33f,2.78f},{1.39f,2.84f},{1.50f,3.20f},
        {1.59f,3.30f},{1.73f,3.58f},{1.82f,3.68f},{1.96f,4.07f},
        {2.05f,4.17f},{2.19f,4.86f},{2.25f,4.92f},{2.35f,5.04f},
        {2.43f,5.59f},{2.54f,5.73f},{2.70f,6.10f},{2.79f,6.22f},{2.94f,6.38f},
        {3.00f,7.04f},{3.08f,7.12f},{3.44f,7.75f},{3.53f,7.84f},{3.73f,8.05f},
        {3.90f,8.70f},{4.00f,8.82f},{4.12f,9.34f},{4.23f,9.45f},{4.39f,9.62f},
        {5.04f,10.10f},{5.38f,10.34f},{5.60f,10.47f}
    };
    public static float audioTime(float cue){
        if(cue<=0)return 0;
        for(int i=1;i<AUDIO_CUES.length;i++)if(cue<=AUDIO_CUES[i][0]){
            float p=(cue-AUDIO_CUES[i-1][0])/(AUDIO_CUES[i][0]-AUDIO_CUES[i-1][0]);
            return FuriosoTiming.clock(AUDIO_CUES[i-1][1]+p*(AUDIO_CUES[i][1]-AUDIO_CUES[i-1][1]));
        }
        return STRIKES;
    }
    public static final float IMPACT=ENTER+STRIKES, DURATION=IMPACT+HOLD+RETURN;
    // time, Roland x/y, target x/y. Coordinates are presentation-only stage units.
    // Repeated positions deliberately hold a pose; short intervals are fast dashes.
    private static final float[][] MOTION={
        // 1. Two ranged hits: Roland stays back, target is knocked away twice.
        {0,-.95f,0,.25f,0}, {.15f,-.95f,0,.25f,0},
        {.21f,-.95f,0,.37f,0}, {.39f,-.95f,0,.37f,0},
        {.45f,-.95f,0,.49f,0}, {.62f,-.95f,0,.49f,0},
        // 2. Dash straight through.
        {.73f,.86f,0,.49f,0}, {.85f,.86f,0,.49f,0},
        // 3. One stationary hit (only target recoils).
        {.92f,.86f,0,.45f,0}, {1.02f,.86f,0,.49f,0},
        // 4. Approach, stop, then attack.
        {1.19f,.69f,0,.49f,0}, {1.33f,.69f,0,.49f,0},
        {1.39f,.69f,0,.46f,0}, {1.50f,.69f,0,.49f,0},
        // 5. Three fast crossings, with readable pauses between them.
        {1.59f,.02f,0,.49f,0}, {1.73f,.02f,0,.49f,0},
        {1.82f,.86f,0,.49f,0}, {1.96f,.86f,0,.49f,0},
        {2.05f,.02f,0,.49f,0}, {2.19f,.02f,0,.49f,0},
        // 6. Two attacks from the same position.
        {2.25f,.02f,0,.53f,0}, {2.35f,.02f,0,.49f,0},
        {2.43f,.02f,0,.54f,0}, {2.54f,.02f,0,.49f,0},
        // 7. Lift and drop for the greatsword impact.
        {2.70f,.13f,-.24f,.49f,0}, {2.79f,.13f,.05f,.49f,.04f},
        {2.94f,.13f,0,.49f,0},
        // 8. One horizontal flash-through, then hold on the opposite side.
        {3.00f,.13f,0,.49f,0}, {3.08f,.90f,0,.49f,0},
        {3.44f,.90f,0,.49f,0},
        // 9. Shotgun: large knockback away from Roland, who stands on the right.
        {3.53f,.90f,0,-.18f,0}, {3.73f,.90f,0,-.18f,0},
        // 10. Chase and strike down.
        {3.90f,.06f,-.20f,-.18f,0}, {4.00f,.06f,.04f,-.18f,.03f},
        {4.12f,.06f,0,-.18f,0},
        // 11. Fast rising cross to the other side.
        {4.23f,-.48f,-.22f,-.18f,0}, {4.39f,-.48f,0,-.18f,0},
        // 12. Pause, wind up, then a large downward movement.
        {5.04f,-.48f,0,-.18f,0}, {5.38f,-.40f,-.32f,-.18f,0},
        {5.60f,-.40f,.06f,-.18f,.04f}
    };
    static {for(float[] frame:MOTION)frame[0]=audioTime(frame[0]);}
    /** component: 0=Roland x, 1=Roland y, 2=target x, 3=target y. */
    public static float motion(float time,int component){return motion(time,component,.55f);}
    public static float motion(float time,int component,float minimumGap){
        if(component<0 || component>3)throw new IllegalArgumentException();
        int column=component+1;
        if(time<=0)return keyframe(0,column,minimumGap);
        for(int i=1;i<MOTION.length;i++)if(time<=MOTION[i][0]){
            float p=smooth((time-MOTION[i-1][0])/(MOTION[i][0]-MOTION[i-1][0]));
            return keyframe(i-1,column,minimumGap)+(keyframe(i,column,minimumGap)-keyframe(i-1,column,minimumGap))*p;
        }
        return keyframe(MOTION.length-1,column,minimumGap);
    }
    private static float keyframe(int index,int column,float minimumGap){
        float[] frame=MOTION[index];
        if(column!=1 || frame[0]<1.34f)return frame[column];
        // Use a stable anchor so target recoil doesn't drag Roland along with it.
        float anchor=frame[0]<=FuriosoTiming.clock(8.05f)?.49f:-.18f;
        float delta=frame[1]-anchor;
        float distance=minimumGap+Math.max(0,Math.abs(delta)-.20f)*.4f;
        if(frame[0]>=FuriosoTiming.clock(4.17f) && frame[0]<=FuriosoTiming.clock(7.04f))distance+=.22f;
        return anchor+Math.copySign(distance,delta);
    }
    public static float attackOffset(float time){return motion(time,0);}
    private static float smooth(float x){return x*x*(3-2*x);}
    private final Hero hero;
    private final Char enemy;
    private final Image player, target;
    private final FuriosoEffects effects;
    private final ColorBlock dim, flash, topBar, bottomBar;
    private final PointF playerStart, targetStart;
    private final float playerScale,targetScale,stageScale,targetStageScale;
    private final boolean playerVisible,targetVisible;
    private final Runnable impact,complete,cancel;
    private float elapsed;
    private boolean applied,finished,soundStarted;
    private long soundId=-1, introSoundId=-1;
    private boolean introStarted,closeQueued;
    private FuriosoAudio audio;

    public WndFurioso(Hero hero,Char enemy,Runnable impact,Runnable complete,Runnable cancel){
        super((int)PixelScene.uiCamera.width,(int)PixelScene.uiCamera.height);
        this.hero=hero;this.enemy=enemy;this.impact=impact;this.complete=complete;this.cancel=cancel;
        chrome.visible=false;shadow.visible=false;
        dim=new ColorBlock(width,height,0xFFFFFFFF);dim.alpha(0);add(dim);
        player=new Image();player.copy(hero.sprite);player.scale=new PointF(1,1);
        target=new Image();target.copy(enemy.sprite);target.scale=new PointF(1,1);
        playerStart=screenPosition(hero.sprite);targetStart=screenPosition(enemy.sprite);
        playerScale=hero.sprite.scale.x*hero.sprite.camera().zoom/camera.zoom;
        targetScale=enemy.sprite.scale.x*enemy.sprite.camera().zoom/camera.zoom;
        stageScale=Math.min(3f,width/90f);
        targetStageScale=Math.min(stageScale,Math.min(width*.28f/target.width,height*.3f/target.height));
        playerVisible=hero.sprite.visible;targetVisible=enemy.sprite.visible;
        hero.sprite.visible=false;enemy.sprite.visible=false;
        // Draw Roland last, including when passing through a large enemy.
        add(target);
        effects=new FuriosoEffects(width,height);add(effects);
        add(player);
        flash=new ColorBlock(width,height,0xFFFFFFFF);flash.alpha(0);add(flash);
        topBar=new ColorBlock(width,0,0xFF000000);add(topBar);
        bottomBar=new ColorBlock(width,0,0xFF000000);add(bottomBar);
        pose(0);
    }
    private PointF screenPosition(Image image){
        Point screen=image.camera().cameraToScreen(image.x,image.y);
        return camera.screenToCamera(screen.x,screen.y);
    }
    private void place(Image image,float x,float y,float scale){
        image.scale.set(scale);image.x=x;image.y=y;
    }
    private void poseBars(float thickness,float angle,boolean visible){
        // Oversized quads rotate around their inner edges; no uncovered screen corners.
        float radians=angle*(float)Math.PI/180f;
        float cos=(float)Math.cos(radians),sin=(float)Math.sin(radians);
        float wide=width+height*.3f+16,depth=height;
        topBar.size(wide,depth);bottomBar.size(wide,depth);
        topBar.angle=bottomBar.angle=angle;
        topBar.x=width*.5f-cos*wide*.5f+sin*depth;
        topBar.y=thickness-sin*wide*.5f-cos*depth;
        bottomBar.x=width*.5f-cos*wide*.5f;
        bottomBar.y=height-thickness-sin*wide*.5f;
        topBar.visible=bottomBar.visible=visible;
    }
    private void pose(float time){
        float enter=smooth(Math.max(0,Math.min(1,time/ZOOM)));
        float back=smooth(Math.max(0,Math.min(1,(time-IMPACT-HOLD)/RETURN)));
        float blend=enter*(1-back);
        dim.alpha(blend);
        float barHeight=height*FuriosoTiming.letterbox(time-ENTER)*blend;
        poseBars(barHeight,FuriosoTiming.barAngle(time-ENTER)*blend,blend>0);
        flash.alpha(FuriosoTiming.flash(time-ENTER)*blend);
        float floor=height*.57f;
        float phase=Math.max(0,Math.min(STRIKES,time-ENTER));
        float span=width*.28f;
        // Keep a visible gap between sprite edges at attack endpoints.
        // Interpolate widened keyframes, rather than clamping mid-dash positions.
        float minimumGap=Math.max(.55f,(player.width*stageScale/2+target.width*targetStageScale/2+6f)/span);
        float playerCenter=width*.5f+motion(phase,0,minimumGap)*span;
        float targetCenter=width*.5f+motion(phase,2)*span;
        float tx=targetCenter-target.width*targetStageScale/2;
        float ty=floor-target.height*targetStageScale+motion(phase,3)*span;
        float px=playerCenter-player.width*stageScale/2;
        float py=floor-player.height*stageScale+motion(phase,1)*span;
        place(player,playerStart.x+(px-playerStart.x)*blend,playerStart.y+(py-playerStart.y)*blend,playerScale+(stageScale-playerScale)*blend);
        place(target,targetStart.x+(tx-targetStart.x)*blend,targetStart.y+(ty-targetStart.y)*blend,targetScale+(targetStageScale-targetScale)*blend);
        player.flipHorizontal=FuriosoTiming.facingAway(phase) || playerCenter>targetCenter;player.frame(player.frame());
        target.flipHorizontal=targetCenter>playerCenter;target.frame(target.frame());
        if(applied && !enemy.isAlive())target.alpha(1-back);
        effects.pose(time-ENTER,player,target,blend);
        float clock=time-ENTER;
        float pulse=FuriosoTiming.impactPulse(clock)*blend;
        float zoom=1+.055f*pulse;
        float shakeX=(float)Math.sin(clock*105)*2.2f*pulse;
        float shakeY=(float)Math.cos(clock*91)*1.2f*pulse;
        boolean inverted=FuriosoTiming.inverted(clock);
        FuriosoEffects.screenTransform(player,width*.5f,height*.5f,zoom,shakeX,shakeY,inverted);
        FuriosoEffects.screenTransform(target,width*.5f,height*.5f,zoom,shakeX,shakeY,inverted);
        effects.screenTransform(width*.5f,height*.5f,zoom,shakeX,shakeY,inverted);
        for(ColorBlock block:new ColorBlock[]{dim,flash,topBar,bottomBar}){
            block.rm=block.gm=block.bm=inverted?-1:1;
            block.ra=block.ga=block.ba=inverted?1:0;
        }
    }
    @Override public void update(){
        if(finished || closeQueued)return;
        super.update();
        if(!introStarted){
            introStarted=true;
            introSoundId=Sample.INSTANCE.play(Assets.Sounds.FURIOSO_START);
            audio=new FuriosoAudio();
        }else elapsed+=Game.elapsed;
        if(!soundStarted && elapsed>=ENTER){
            soundStarted=true;
            // Start animation time zero on the same frame as audio playback.
            elapsed=ENTER;
            soundId=Sample.INSTANCE.play(Assets.Sounds.FURIOSO);
        }
        if(audio!=null)audio.update(elapsed,DURATION);
        pose(elapsed);
        if(!applied && elapsed>=IMPACT){applied=true;impact.run();}
        if(elapsed>=DURATION)hide();
    }
    @Override public void hide(){
        if(closeQueued || finished)return;
        closeQueued=true;active=false;
        // Never delete camera/GL buffers while the scene is traversing its children.
        Game.runOnRenderThread(()->{if(!finished)super.hide();});
    }
    @Override public void onBackPressed(){} // A combat action cannot be skipped by back/tap.
    /** A killed mob may have finished its death animation and cleared sprite before this window closes. */
    public static void restoreVisibility(Char actor,boolean wasVisible){
        if(actor!=null && actor.sprite!=null)actor.sprite.visible=wasVisible && actor.isAlive();
    }
    private void endStep(String stage,Runnable action){
        try{
            com.watabou.utils.FileUtils.getFileHandle("furioso-exit.log").writeString(stage+" begin\n",true,"UTF-8");
        }catch(RuntimeException ignored){}
        try{action.run();}
        catch(RuntimeException error){
            Game.reportException(error);
            try{
                java.io.StringWriter trace=new java.io.StringWriter();
                error.printStackTrace(new java.io.PrintWriter(trace));
                com.watabou.utils.FileUtils.getFileHandle("furioso-exit.log").writeString(stage+"\n"+trace,true,"UTF-8");
            }catch(RuntimeException ignored){}
        }
    }
    @Override public void destroy(){
        if(finished)return;
        finished=true;
        endStep("audio",()->{
            Sample.INSTANCE.stop(Assets.Sounds.FURIOSO,soundId);
            Sample.INSTANCE.stop(Assets.Sounds.FURIOSO_START,introSoundId);
            if(audio!=null)audio.close();
        });
        endStep("sprites",()->{restoreVisibility(hero,playerVisible);restoreVisibility(enemy,targetVisible);});
        endStep("window",()->super.destroy());
        // Resume on a fresh render turn, after removal and resource disposal have completed.
        Game.runOnRenderThread(()->{
            if(com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero!=hero || !(Game.scene() instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene))return;
            endStep("resume",()->{if(applied)complete.run();else cancel.run();});
        });
    }
}
