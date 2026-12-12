package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.NoosaScript;
import com.watabou.utils.DeviceCompat;

/** Screen-space horizontal reveal of the upright, rotated sprite. */
final class FormingGungnir extends Image {
    float reveal, edgeY;
    // First and last opaque pixel centers of the diagonal artwork in the 64px texture.
    static final float TAIL = 3.5f, TIP = 60.5f;

    FormingGungnir() {
        super("effects/remilia/gungnir.png");
        originToCenter();
    }

    @Override public void draw() {
        if (reveal>=1) { super.draw(); return; }
        if (reveal<=0) return;
        Camera cam=camera();
        float screenY=(edgeY-cam.scroll.y)*cam.zoom+cam.y;
        int rows=Math.round((Game.height-screenY)*DeviceCompat.getRealPixelScaleY());
        if (rows<=0) return;
        NoosaScript shader=script();
        shader.camera(cam);
        Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
        Gdx.gl.glScissor(0,0,Gdx.graphics.getBackBufferWidth(),rows);
        try { super.draw(); }
        finally {
            shader.resetCamera();
            shader.camera(cam);
        }
    }
}
