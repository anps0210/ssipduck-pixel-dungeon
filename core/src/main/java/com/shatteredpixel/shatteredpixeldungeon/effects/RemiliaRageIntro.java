package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import static com.shatteredpixel.shatteredpixeldungeon.effects.RemiliaRage.*;

/** Modal input capture. The pooled orbs are screen-space visuals, outside the collision field. */
public final class RemiliaRageIntro extends Window {
    private final Group stage = new Group();
    private final BossHealthBar bar;
    private final Image moon = new Image("effects/remilia/blood_moon.png");
    private final ColorBlock drumWash;
    private final Image silhouette = new Image(Assets.Sprites.REMILIA,0,0,24,32);
    private final Image[] orbs = new Image[(int)Math.ceil(FLIGHT/EMIT_INTERVAL)+1];
    private FormingGungnir spear;
    private final RemiliaChargeFlow feed = new RemiliaChargeFlow();
    private final com.watabou.noosa.Halo halo = new com.watabou.noosa.Halo(1,0xff1738,0);
    private final Image seal = Effects.get(Effects.Type.RIPPLE);
    private final RemiliaShockwave release = new RemiliaShockwave();
    private final Image[] trails = new Image[3];
    private final ColorBlock[] streaks = new ColorBlock[9];

    public RemiliaRageIntro(BossHealthBar bar) {
        this.bar = bar;
        chrome.visible = shadow.visible = false;
        Camera cam = PixelScene.uiCamera;
        stage.camera = cam;
        add(stage);
        stage.add(new ColorBlock(cam.width,cam.height,0xff000000));
        stage.add(halo);
        stage.add(moon);
        seal.hardlight(0xff414d);
        seal.originToCenter();
        stage.add(seal);
        for (int i=0;i<orbs.length;i++) {
            orbs[i] = new Image("effects/remilia/red_large.png");
            orbs[i].scale.set(ORB_SIZE/orbs[i].width);
            orbs[i].visible = false;
            stage.add(orbs[i]);
        }
        silhouette.hardlight(0,0,0);
        stage.add(silhouette);
        stage.add(feed);
        stage.add(release);
        for (int i=0;i<streaks.length;i++) {
            streaks[i] = new ColorBlock(1,1,0xffe91c38);
            streaks[i].visible = false;
            stage.add(streaks[i]);
        }
        drumWash = new ColorBlock(cam.width,cam.height,0xffd21425);
        drumWash.camera = cam;
        add(drumWash);
        at(0);
    }

    private static void center(Image img, float x, float y) {
        img.x = x-img.width()/2;
        img.y = y-img.height()/2;
    }

    public void at(float t) {
        Camera cam = stage.camera;
        float x = cam.scroll.x+(Game.width*CENTER_X-cam.x)/cam.zoom;
        float y = cam.scroll.y+(Game.height*CENTER_Y-cam.y)/cam.zoom;
        float diameter = Math.min(cam.width,cam.height)*MOON_SIZE;
        float beat = drumPulse(t);
        float zoom = 1+DRUM_ZOOM*beat;
        float absorbed = smooth(progress(t,FIRST_ARRIVAL,THROW));
        moon.scale.set(diameter*(1+MOON_GROWTH*absorbed)*zoom/moon.width);
        moon.rm = 1+.30f*absorbed;
        moon.ra = .12f*absorbed;
        moon.gm = 1-.17f*absorbed;
        moon.bm = 1-.26f*absorbed;
        drumWash.visible = beat>0;
        drumWash.alpha(DRUM_RED*beat);
        float recoil = 1-progress(t,THROW,THROW+.16f);
        float shake = t<THROW ? 0 : recoil*diameter*.022f;
        center(moon,x+MOON_SHIFT_X+shake*(float)Math.cos((t-THROW)*105),y+shake*(float)Math.sin((t-THROW)*132));
        moon.alpha(progress(t,0,MOON_FADE));
        float moonX=moon.x+moon.width()/2, moonY=moon.y+moon.height()/2;
        halo.radius(moon.width()*.71f);
        halo.point(moonX,moonY);
        halo.alpha(.55f*absorbed);
        seal.scale.set(moon.width()*1.13f/seal.width);
        seal.x=moonX-seal.origin.x;
        seal.y=moonY-seal.origin.y;
        seal.angle=absorbed*55;
        seal.alpha(.36f*absorbed);
        // Reserve enough space above her head for the entire vertical weapon.
        float baseH = Math.min(diameter*SILHOUETTE_SIZE,cam.height*.112f);
        float h = baseH*zoom;
        float anchorX=x+baseH*ANCHOR_X, anchorY=y+baseH*ANCHOR_Y;
        silhouette.scale.set(h/silhouette.height);
        silhouette.visible = t>=RISE;
        center(silhouette,x,y+(cam.height+h-y)*(1-smooth(progress(t,RISE,CENTERED))));

        int last = (int)Math.floor((Math.min(t,THROW-FLIGHT)-CONVERGE)/EMIT_INTERVAL);
        int first = Math.max(0,last-orbs.length+1);
        int used = 0;
        for (int n=first;n<=last;n++) {
            float age = t-(CONVERGE+n*EMIT_INTERVAL);
            if (age<0 || age>=FLIGHT) continue;
            double angle = n*2.399963229728653;
            float dx = (float)Math.cos(angle), dy = (float)Math.sin(angle);
            float edge = Math.min((cam.width/2f+ORB_SIZE)/Math.abs(dx),
                                  (cam.height/2f+ORB_SIZE)/Math.abs(dy));
            float distance = edge*(1-age/FLIGHT)*zoom;
            Image ring = orbs[used++];
            ring.visible = true;
            ring.scale.set(ORB_SIZE*zoom/ring.width);
            center(ring,x+dx*distance,y+dy*distance);
        }
        for (int i=used;i<orbs.length;i++) orbs[i].visible = false;

        feed.sample(t,x,y,h,anchorX,anchorY);
        if (t<FORM_START) return;
        if (spear == null) {
            for (int i=0;i<trails.length;i++) {
                trails[i]=weapon();
                trails[i].hardlight(0xef1934);
                stage.add(trails[i]);
            }
            spear=new FormingGungnir();
            stage.add(spear);
        }
        float forming=progress(t,FORM_START,FULL_HP);
        spear.reveal=(float)Math.pow(forming,FORM_EXPONENT);
        float size=SPEAR_INITIAL+(SPEAR_CHARGED-SPEAR_INITIAL)*(float)Math.pow(forming,GROW_EXPONENT);
        size += (SPEAR_FINAL-SPEAR_CHARGED)*(float)Math.pow(progress(t,FULL_HP,SPIN),GROW_EXPONENT);
        // The texture lies diagonally, so use its diagonal as the visible length.
        float length=h*size;
        float scale=length/(1.414214f*spear.height);
        float overhead=anchorY-(spear.origin.x-FormingGungnir.TAIL)*1.414214f*scale;
        spear.edgeY=anchorY+scale-(FormingGungnir.TIP-FormingGungnir.TAIL+1)*1.414214f*scale*spear.reveal;
        float pulled=overhead-h*.16f;
        float target=cam.scroll.y+cam.height*.94f-length*.47f;
        float pull=smooth(progress(t,AIMED,THROW));
        float start=overhead+(pulled-overhead)*pull;
        float spin=progress(t,SPIN,AIMED);
        float angle=-135+540*spin*spin*spin*(10+spin*(-15+6*spin));
        float cy=throwY(t,start,target);
        pose(spear,anchorX,cy,scale,angle);
        for (int i=0;i<trails.length;i++) {
            float past=t-(i+1)*.023f;
            Image ghost=trails[i];
            ghost.visible=past>=THROW && t<=IMPACT;
            if (ghost.visible) {
                pose(ghost,anchorX,throwY(past,pulled,target),scale,angle);
                ghost.alpha(.34f-i*.08f);
            }
        }
        float flight=progress(t,THROW,IMPACT);
        for (int i=0;i<streaks.length;i++) {
            ColorBlock line=streaks[i];
            line.visible=flight>0 && flight<1;
            if (!line.visible) continue;
            float height=h*(.25f+.17f*(i%4))*flight;
            line.size(i%3==0?2:1,height);
            line.x=anchorX+(i-4)*h*.13f;
            line.y=cy-length*.15f-height-h*.17f*((i*7)%5);
            line.alpha(.8f*flight);
        }
        release.sample(x,y,(t-THROW)/(IMPACT-THROW),diameter*.60f);
    }

    private static Image weapon() {
        Image image=new Image("effects/remilia/gungnir.png");
        image.originToCenter();
        return image;
    }

    private static float throwY(float time,float start,float target) {
        float p=progress(time,THROW,IMPACT);
        return start+(target-start)*p*p*p;
    }

    private static void pose(Image image,float x,float y,float scale,float angle) {
        image.x=x-image.origin.x;
        image.y=y-image.origin.y;
        image.angle=angle;
        image.scale.set(scale);
    }

    @Override public void draw() {
        super.draw();
        if (bar.visible) bar.draw();
    }

    @Override public void onBackPressed() {}
}
