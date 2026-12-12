package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

/** A sampled, visual-only burst, usable in either the stage or the dungeon camera. */
public final class RemiliaShockwave extends Group {
    private final Image wave = Effects.get(Effects.Type.RIPPLE);
    private final Image core = new Image("effects/remilia/red_large.png");
    private final ColorBlock[] sparks = new ColorBlock[36];

    public RemiliaShockwave() {
        wave.hardlight(0xff2540);
        add(wave);
        add(core);
        for (int i=0;i<sparks.length;i++) {
            sparks[i] = new ColorBlock(1,1,i%3==0 ? 0xffff6464 : 0xffe41632);
            add(sparks[i]);
        }
        visible = false;
    }

    public void sample(float x, float y, float p, float radius) {
        visible = p >= 0 && p < 1;
        if (!visible) return;
        float travel = 1-(1-p)*(1-p);
        wave.scale.set((.1f+1.9f*travel)*radius/wave.width);
        wave.x = x-wave.width()/2;
        wave.y = y-wave.height()/2;
        wave.alpha(1-p);
        core.scale.set((.16f+.65f*travel)*radius/core.width);
        core.x=x-core.width()/2;
        core.y=y-core.height()/2;
        core.alpha(Math.max(0,1-2*p));
        for (int i=0;i<sparks.length;i++) {
            double a = i*2.39996323;
            float range = radius*(.48f+.52f*((i*17)%37)/36f);
            ColorBlock s = sparks[i];
            s.x=x+(float)Math.cos(a)*range*travel;
            s.y=y+(float)Math.sin(a)*range*travel;
            s.angle=(float)Math.toDegrees(a);
            s.size(Math.max(1,radius*(.04f+.07f*(i%3))*(1-p)),i%4==0?2:1);
            s.alpha(1-p*p);
        }
    }
}
