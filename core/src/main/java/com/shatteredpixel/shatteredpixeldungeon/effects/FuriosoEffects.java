package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

/** Presentation-only v12 layers, sampled on the same absolute clock as Furioso audio.
 * Never advances actors or applies damage. Inversion is a temporary render transform. */
public class FuriosoEffects extends Group {
    public enum Clip {
        PISTOL(0,17,25,54,52,70,90,70),
        LANCE(1,6,26,56,47,35,40,50,60,70,95),
        HAMMER(2,15,17,53,53,70,90,70),
        KATANA(3,9,12,57,51,35,45,50,65,65,75,85,100),
        DAGGER(4,9,24,56,40,20,30,25,25,35,45),
        MACE(5,17,21,53,48,70,90,70),
        HATCHET(6,16,13,54,46,70,90,70),
        GREATSWORD(7,7,13,56,53,30,30,30,40,40,50,50,40,40,40,40,50),
        DUAL_HIT(8,7,22,56,45,35,40,50,60,70,95),
        SHOTGUN(9,16,9,54,42,70,90,70),
        DOWN(10,14,9,55,53,35,40,50,60,70,95),
        UP(11,14,11,55,49,35,40,50,60,70,95),
        FINAL(12,14,16,48,50,30,30,30,40,40,50,50,40,40,40,40,50),
        DAGGER_HIT(13,13,27,56,40,20,30,25,25,35,45),
        DOWN_HIT(14,25,9,45,56,40,40,40,40,50,50),
        UP_HIT(15,21,12,44,56,40,40,40,40,50,50),
        FINAL_HIT(16,11,24,56,45,40,50,50,60,60,70);

        public final int row,left,top,right,bottom;
        private final int[] milliseconds;
        Clip(int row,int left,int top,int right,int bottom,int... milliseconds){
            this.row=row;this.left=left;this.top=top;this.right=right;this.bottom=bottom;
            this.milliseconds=milliseconds;
        }
        public int count(){return milliseconds.length;}
        public float duration(){int total=0;for(int ms:milliseconds)total+=ms;return total/1000f;}
        public int frameAt(float age){
            if(age<0 || age>=duration())return -1;
            int end=0;
            for(int i=0;i<milliseconds.length;i++){
                end+=milliseconds[i];if(age<end/1000f)return i;
            }
            return -1;
        }
        float width(){return right-left;}
        float height(){return bottom-top;}
        boolean arc(){return this==DOWN || this==UP || this==FINAL;}
        boolean nativeLeft(){return this==LANCE || this==DAGGER || this==GREATSWORD || this==FINAL;}
    }
    public static class Cue {
        public final Clip swing,hit;
        public final float start,hitDelay;
        private final float sourceStart,sourceHit;
        public final int direction;
        Cue(Clip swing,Clip hit,float start,float hitDelay,int direction){
            this.swing=swing;this.hit=hit;this.sourceStart=start;this.sourceHit=start+hitDelay;this.start=FuriosoTiming.clock(start);
            this.hitDelay=FuriosoTiming.clock(start+hitDelay)-this.start;this.direction=direction;
        }
        public int swingFrame(float clock){return swing.frameAt(swing==Clip.FINAL?FuriosoTiming.sourceTime(clock)-sourceStart:clock-start);}
        public int hitFrame(float clock){return hit==null?-1:hit.frameAt(swing==Clip.FINAL?FuriosoTiming.sourceTime(clock)-sourceHit:clock-start-hitDelay);}
    }
    // Audio seconds after ENTER. Fixed directions do not flip when Roland passes the target.
    // Strong frame / separate hit lands on the existing audio transient.
    public static Cue[] choreography(){return new Cue[]{
        new Cue(Clip.PISTOL,null,.13f,0,1), new Cue(Clip.PISTOL,null,.64f,0,1),
        new Cue(Clip.LANCE,null,1.265f,0,1), new Cue(Clip.HAMMER,null,1.89f,0,-1),
        new Cue(Clip.KATANA,null,2.55f,0,-1),
        new Cue(Clip.DAGGER,Clip.DAGGER_HIT,3.28f,.02f,-1),
        new Cue(Clip.DAGGER,Clip.DAGGER_HIT,3.66f,.02f,1),
        new Cue(Clip.DAGGER,Clip.DAGGER_HIT,4.15f,.02f,-1),
        new Cue(Clip.MACE,null,4.85f,0,1), new Cue(Clip.HATCHET,null,5.52f,0,1),
        new Cue(Clip.GREATSWORD,null,6.05f,0,1),
        new Cue(Clip.DUAL_HIT,null,7.045f,0,1), new Cue(Clip.SHOTGUN,null,7.77f,0,-1),
        new Cue(Clip.DOWN,Clip.DOWN_HIT,8.745f,.075f,-1),
        new Cue(Clip.UP,Clip.UP_HIT,9.45f,0,-1),
        new Cue(Clip.FINAL,Clip.FINAL_HIT,10.34f,.13f,1)
    };}
    private static class Layer {
        final Cue cue;
        final Image swing,hit;
        float scale;
        Layer(Cue cue){
            this.cue=cue;swing=new Image(Assets.Effects.FURIOSO);swing.visible=false;
            hit=cue.hit==null?null:new Image(Assets.Effects.FURIOSO);
            if(hit!=null)hit.visible=false;
        }
    }
    private final Layer[] layers;
    private final float stageWidth,stageHeight;
    public FuriosoEffects(float width,float height){
        stageWidth=width;stageHeight=height;
        Cue[] cues=choreography();layers=new Layer[cues.length];
        for(int i=0;i<cues.length;i++){
            layers[i]=new Layer(cues[i]);add(layers[i].swing);
            if(layers[i].hit!=null)add(layers[i].hit);
        }
    }
    public void pose(float clock,Image player,Image target,float opacity){
        float px=player.x+player.width*player.scale.x/2;
        float tx=target.x+target.width*target.scale.x/2;
        float ty=target.y+target.height*target.scale.y*.55f;
        float body=player.height*player.scale.y;
        for(Layer layer:layers){
            Cue cue=layer.cue;
            int frame=cue.swingFrame(clock),hitFrame=cue.hitFrame(clock);
            layer.swing.visible=frame>=0;
            if(layer.hit!=null)layer.hit.visible=hitFrame>=0;
            if(frame<0 && hitFrame<0)continue;
            Clip clip=cue.swing;
            if(layer.scale==0){
                float desired=body*1.7f;
                if(clip.arc() || clip==Clip.LANCE || clip==Clip.DAGGER)
                    desired=Math.max(body*1.4f,Math.abs(tx-px));
                boolean large=clip==Clip.GREATSWORD || clip==Clip.FINAL || clip==Clip.DUAL_HIT;
                if(large)desired=Math.max(desired*1.45f,body*3.2f);
                if(clip==Clip.PISTOL || clip==Clip.SHOTGUN)desired=body*.9f;
                layer.scale=Math.min(desired/clip.width(),Math.min(stageWidth*(large?.85f:.65f)/clip.width(),stageHeight*(large?.70f:.5f)/clip.height()))*sizeMultiplier(clip);
            }
            float sx=tx,sy=ty;
            // Place the convex cutting edge on the target, with the arc extending back to Roland.
            if(clip.arc())sx=swingCenterX(clip,cue.direction,px,tx,clip.width()*layer.scale,player.width*player.scale.x);
            if(clip==Clip.UP)sy=player.y+body*.55f;
            if(clip==Clip.LANCE || clip==Clip.DAGGER)sx=tx-cue.direction*clip.width()*layer.scale*.25f;
            if(clip==Clip.GREATSWORD){
                sy=target.y+target.height*target.scale.y-clip.height()*layer.scale*.5f;
                // Keep the enemy stationary: align the same ground-contact spike to its feet.
                sx-=greatswordOffset(body,stageWidth,stageHeight);
            }
            if(frame>=0)place(layer.swing,clip,frame,sx,sy,layer.scale,layer.scale,
                    swingFlipped(clip,cue.direction),opacity);
            if(hitFrame>=0){
                Clip hit=cue.hit;float hx=layer.scale,hy=layer.scale;
                if(hit==Clip.DAGGER_HIT)hx=Math.min(stageWidth*.8f,body*4.5f*sizeMultiplier(clip))/hit.width();
                else if(hit==Clip.FINAL_HIT)hx=Math.min(stageWidth*.8f,clip.height()*layer.scale*2.2f)/hit.width();
                else hy=Math.min(stageHeight*.75f,clip.height()*layer.scale*1.6f)/hit.height();
                place(layer.hit,hit,hitFrame,tx,ty,hx,hy,cue.direction<0,opacity);
            }
        }
    }
    public static float sizeMultiplier(Clip clip){
        return clip==Clip.GREATSWORD || clip==Clip.FINAL || clip==Clip.DUAL_HIT ? 1f : 1.3f;
    }
    public static boolean swingFlipped(Clip clip,int direction){
        boolean flipped=clip.nativeLeft() ? direction>0 : direction<0;
        return clip==Clip.HAMMER || clip==Clip.MACE ? !flipped : flipped;
    }
    public static float swingCenterX(Clip clip,int direction,float playerX,float targetX,float effectWidth,float playerWidth){
        // Rising cut follows through in front of Roland, while its hit stays on the enemy.
        if(clip==Clip.UP)return playerX+direction*(playerWidth*.5f+effectWidth*.5f);
        return targetX-direction*effectWidth*.5f;
    }
    public static float registrationY(Clip clip,int frame){
        if(clip==Clip.DUAL_HIT && frame>=3)return 4f;
        if(clip==Clip.FINAL && frame>=8)return new float[]{6,7,7,8}[frame-8];
        return 0;
    }
    public static float greatswordOffset(float body,float width,float height){
        float scale=Math.min(body*3.2f/Clip.GREATSWORD.width(),Math.min(width*.85f/Clip.GREATSWORD.width(),height*.70f/Clip.GREATSWORD.height()));
        // Mirrored ground-contact spike is x=45; the fixed union center is x=31.5.
        return 13.5f*scale;
    }
    public static void screenTransform(Image image,float centerX,float centerY,float zoom,float shakeX,float shakeY,boolean invert){
        image.x=centerX+(image.x-centerX)*zoom+shakeX;
        image.y=centerY+(image.y-centerY)*zoom+shakeY;
        image.scale.x*=zoom;image.scale.y*=zoom;
        image.rm=image.gm=image.bm=invert?-1:1;
        image.ra=image.ga=image.ba=invert?1:0;
    }
    public void screenTransform(float centerX,float centerY,float zoom,float shakeX,float shakeY,boolean invert){
        for(Layer layer:layers){
            if(layer.swing.visible)screenTransform(layer.swing,centerX,centerY,zoom,shakeX,shakeY,invert);
            if(layer.hit!=null && layer.hit.visible)screenTransform(layer.hit,centerX,centerY,zoom,shakeX,shakeY,invert);
        }
    }
    private void place(Image image,Clip clip,int frame,float cx,float cy,float sx,float sy,boolean flip,float opacity){
        image.flipHorizontal=flip;
        image.flipVertical=clip==Clip.HATCHET;
        image.frame(frame*64,clip.row*64,64,64);
        image.scale.set(sx,sy);image.alpha(opacity);
        // Fixed union bounds, not per-frame cropping: directional erasure must not slide/shrink.
        float left=flip?64-clip.right:clip.left;
        float right=flip?64-clip.left:clip.right;
        cx=Math.max(clip.width()*sx/2+2,Math.min(stageWidth-clip.width()*sx/2-2,cx));
        // Allow the cinematic bars to mask overflow instead of moving a fading effect.
        float top=image.flipVertical?64-clip.bottom:clip.top;
        float bottom=image.flipVertical?64-clip.top:clip.bottom;
        image.x=cx-(left+right)*sx/2;
        image.y=cy-(top+bottom)*sy/2+registrationY(clip,frame)*sy;
    }
}
