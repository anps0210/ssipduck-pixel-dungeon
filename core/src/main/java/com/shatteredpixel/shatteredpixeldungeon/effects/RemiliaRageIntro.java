package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import static com.shatteredpixel.shatteredpixeldungeon.effects.RemiliaRage.*;

/** Modal input capture. The pooled rings are screen-space visuals, outside the collision field. */
public final class RemiliaRageIntro extends Window {
    private final Group stage = new Group();
    private final BossHealthBar bar;
    private final Image moon = new Image("effects/remilia/blood_moon.png");
    private final Image silhouette = new Image(Assets.Sprites.REMILIA,0,0,24,32);
    private final Image[] rings = new Image[(int)Math.ceil(FLIGHT/EMIT_INTERVAL)+1];
    private Image spear;

    public RemiliaRageIntro(BossHealthBar bar) {
        this.bar = bar;
        chrome.visible = shadow.visible = false;
        Camera cam = PixelScene.uiCamera;
        stage.camera = cam;
        add(stage);
        stage.add(new ColorBlock(cam.width,cam.height,0xff000000));
        stage.add(moon);
        for (int i=0;i<rings.length;i++) {
            rings[i] = new Image("effects/remilia/red_ring.png");
            rings[i].scale.set(RING_SIZE/rings[i].width);
            rings[i].visible = false;
            stage.add(rings[i]);
        }
        silhouette.hardlight(0,0,0);
        stage.add(silhouette);
        at(0);
    }

    private static void center(Image img, float x, float y) {
        img.x = x-img.width()/2;
        img.y = y-img.height()/2;
    }

    public void at(float t) {
        Camera cam = stage.camera;
        float x = cam.width*CENTER_X, y = cam.height*CENTER_Y;
        float diameter = Math.min(cam.width,cam.height)*MOON_SIZE;
        moon.scale.set(diameter/moon.width);
        center(moon,x,y);
        moon.alpha(progress(t,0,MOON_FADE));
        float h = diameter*SILHOUETTE_SIZE;
        silhouette.scale.set(h/silhouette.height);
        silhouette.visible = t>=RISE;
        center(silhouette,x,y+(cam.height+h-y)*(1-smooth(progress(t,RISE,CENTERED))));

        int last = (int)Math.floor((Math.min(t,FULL_HP-FLIGHT)-CONVERGE)/EMIT_INTERVAL);
        int first = Math.max(0,last-rings.length+1);
        int used = 0;
        for (int n=first;n<=last;n++) {
            float age = t-(CONVERGE+n*EMIT_INTERVAL);
            if (age<0 || age>=FLIGHT) continue;
            double angle = n*2.399963229728653;
            float dx = (float)Math.cos(angle), dy = (float)Math.sin(angle);
            float edge = Math.min((cam.width/2f+RING_SIZE)/Math.abs(dx),
                                  (cam.height/2f+RING_SIZE)/Math.abs(dy));
            float distance = edge*(1-age/FLIGHT);
            Image ring = rings[used++];
            ring.visible = true;
            center(ring,x+dx*distance,y+dy*distance);
        }
        for (int i=used;i<rings.length;i++) rings[i].visible = false;

        if (t<FIRST_ARRIVAL) return;
        if (spear == null) {
            spear = new Image("effects/remilia/gungnir.png");
            spear.origin.set(spear.width/2,spear.height/2);
            stage.add(spear);
        }
        float size = SPEAR_INITIAL+(SPEAR_CHARGED-SPEAR_INITIAL)*progress(t,FIRST_ARRIVAL,FULL_HP);
        size += (SPEAR_FINAL-SPEAR_CHARGED)*progress(t,FULL_HP,SPIN);
        spear.scale.set(h*size/spear.height);
        spear.angle = 405*smooth(progress(t,SPIN,AIMED));
        // Image transformations pivot around the unscaled origin.
        spear.x = x-spear.origin.x;
        spear.y = y-spear.origin.y + (cam.height-y+h)*progress(t,THROW,IMPACT);
    }

    @Override public void draw() {
        super.draw();
        if (bar.visible) bar.draw();
    }

    @Override public void onBackPressed() {}
}
