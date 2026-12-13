package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.watabou.noosa.Image;

/** Each atlas frame adds one diagonal (local x+y) of the original 64px texture.
 * All frames keep the original transparent padding and the same pivot. */
final class FormingGungnir extends Image {
    static final float TAIL = 3.5f;
    private static final int LAST_FRAME = 115;
    private int current = -1;
    private final int[][] surface = new int[LAST_FRAME+1][];

    FormingGungnir() {
        super("effects/remilia/gungnir_form.png");
        reveal(0);
        originToCenter();
        // Cache actual opaque pixels at the leading edge for spark attachment.
        for (int f=1;f<=LAST_FRAME;f++) {
            int[] hits = new int[64];
            int count=0;
            for (int x=0;x<64;x++) {
                int y=f+5-x;
                if (y>=0 && y<64 && (texture.getPixel(64*(f%16)+x,64*(f/16)+y)>>>24)>0)
                    hits[count++]=x;
            }
            surface[f]=java.util.Arrays.copyOf(hits,count);
        }
    }

    static int step(float fraction) {
        return Math.min(LAST_FRAME,(int)Math.ceil(LAST_FRAME*fraction));
    }

    void reveal(float fraction) {
        int f=step(fraction);
        if (current!=f) {
            frame(64*(f%16),64*(f/16),64,64);
            current=f;
        }
    }

    int surfacePixel(float fraction,float choice) {
        int f=step(fraction);
        while (f>0 && surface[f].length==0) f--;
        if (f==0) return 3*64+3;
        int[] hits=surface[f];
        int x=hits[(int)(choice*hits.length)];
        return (f+5-x)*64+x;
    }
}
