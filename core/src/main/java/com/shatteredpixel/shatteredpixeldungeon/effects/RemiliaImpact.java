package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;

/** Draws the impact over the dungeon without taking ownership of input or hit detection. */
public final class RemiliaImpact extends Group {
    private final RemiliaShockwave blast = new RemiliaShockwave();
    private final ColorBlock negative, flash;
    private final float x,y;

    public RemiliaImpact(float x,float y) {
        this.x=x;
        this.y=y;
        Camera ui=PixelScene.uiCamera;
        blast.camera=Camera.main;
        add(blast);
        negative=new ColorBlock(ui.width,ui.height,0xffffffff) {
            @Override public void draw() {
                Gdx.gl.glBlendFunc(GL20.GL_ONE_MINUS_DST_COLOR,GL20.GL_ZERO);
                try { super.draw(); } finally { Blending.setNormalMode(); }
            }
        };
        negative.camera=ui;
        add(negative);
        flash=new ColorBlock(ui.width,ui.height,0xffffffff);
        flash.camera=ui;
        add(flash);
    }

    public boolean sample(float age) {
        float p=RemiliaRage.progress(age,0,RemiliaRage.SHAKE_SECONDS);
        blast.sample(x,y,p,46);
        negative.visible=age<RemiliaRage.INVERT_END;
        flash.visible=!negative.visible && age<RemiliaRage.FLASH_END;
        flash.alpha(1-RemiliaRage.progress(age,RemiliaRage.INVERT_END,RemiliaRage.FLASH_END));
        if (p<1) PixelScene.shake(RemiliaRage.SHAKE*(1-p),RemiliaRage.SHAKE_SECONDS-age);
        return p<1;
    }
}
