package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import static com.shatteredpixel.shatteredpixeldungeon.effects.RemiliaRage.*;

/** Positions are reconstructed from the song cursor, including after a seek or a dropped frame. */
final class RemiliaChargeFlow extends Group {
    private final ColorBlock[] motes = new ColorBlock[1+(int)Math.ceil(FEED_RATE*FEED_TRAVEL)];

    RemiliaChargeFlow() {
        for (int i=0;i<motes.length;i++) {
            motes[i]=new ColorBlock(1,1,0xffffffff);
            motes[i].visible=false;
            add(motes[i]);
        }
    }

    private static float noise(int n) {
        int bits=n*0x45d9f3b;
        bits=(bits^(bits>>>16))*0x45d9f3b;
        return ((bits^(bits>>>16))>>>8)*0x1p-24f;
    }

    void sample(float t,float x,float y,float height,float anchorX,float anchorY) {
        int last=(int)Math.floor((Math.min(t,SPIN-FEED_TRAVEL)-FIRST_ARRIVAL)*FEED_RATE);
        int used=0;
        for (int n=Math.max(0,last-motes.length+1);n<=last;n++) {
            float u=(t-FIRST_ARRIVAL-n/FEED_RATE)/FEED_TRAVEL;
            if (u<0 || u>=1) continue;
            float side=n%2==0 ? 1 : -1;
            float ox=x+side*noise(n+1)*BODY_RANGE_X*height;
            float oy=y+height*(BODY_Y+(noise(n+53)-.5f)*2*BODY_RANGE_Y);
            float bend=side*height*FEED_CURVE*(.65f+.5f*noise(n+97));
            float arc=4*u*(1-u);
            ColorBlock mote=motes[used++];
            boolean white=noise(n+17)<WHITE_SHARE;
            mote.hardlight(white ? 0xfffaf2 : 0xff223c);
            float size=height*(white ? .040f : .056f);
            mote.size(size,size);
            mote.x=ox+(anchorX-ox)*u+bend*arc-size/2;
            mote.y=oy+(anchorY-oy)*u*u-size/2;
            mote.alpha(.85f*Math.min(1,u*12));
            mote.visible=true;
        }
        for (int i=used;i<motes.length;i++) motes[i].visible=false;
    }
}
