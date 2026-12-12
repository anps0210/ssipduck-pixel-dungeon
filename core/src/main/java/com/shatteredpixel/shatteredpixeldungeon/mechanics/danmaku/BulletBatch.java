package com.shatteredpixel.shatteredpixeldungeon.mechanics.danmaku;

import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Quad;
import com.watabou.noosa.Camera;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.Visual;
import java.nio.Buffer;
import java.nio.FloatBuffer;

/** One reusable mesh for one visible projectile type, independent of the number of simulated bullets. */
final class BulletBatch extends Visual {
    private static final int CAPACITY = 512;
    private final FloatBuffer buffer = Quad.createSet(CAPACITY);
    private final float[] vertices = new float[16];
    private final BulletField field;
    private final int type;
    private final SmartTexture texture;

    BulletBatch(BulletField field, int type) {
        super(0,0,1,1);
        this.field = field;
        this.type = type;
        texture = TextureCache.get(field.types[type].sprite);
        Quad.fillUV(vertices,0,1,0,1);
        active = false;
    }

    @Override public boolean isVisible() { return visible; }

    @Override public void draw() {
        super.draw();
        Camera cam = camera();
        float half = field.types[type].size/2;
        float left = cam.scroll.x-half, right = cam.scroll.x+cam.width+half;
        float top = cam.scroll.y-half, bottom = cam.scroll.y+cam.height+half;
        NoosaScript shader = NoosaScript.get();
        int count = 0;
        ((Buffer)buffer).clear();
        for (int i=0; i<field.size(); i++) {
            BulletField.Bullet b = field.get(i);
            if (b.type != type || b.x < left || b.x > right || b.y < top || b.y > bottom) continue;
            if (count == 0) {
                texture.bind();
                shader.camera(cam);
                shader.uModel.valueM4(matrix);
                shader.lighting(1,1,1,1,0,0,0,0);
            }
            Quad.fillXY(vertices,b.x-half,b.x+half,b.y-half,b.y+half);
            buffer.put(vertices);
            if (++count == CAPACITY) {
                shader.drawQuadSet(buffer,count);
                ((Buffer)buffer).clear();
                count = 0;
            }
        }
        if (count > 0) shader.drawQuadSet(buffer,count);
    }
}
