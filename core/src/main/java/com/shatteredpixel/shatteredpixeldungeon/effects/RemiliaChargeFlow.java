package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import static com.shatteredpixel.shatteredpixeldungeon.effects.RemiliaRage.*;

/** Two outward-curving supply streams. Heads and both trail samples follow the same cubic. */
final class RemiliaChargeFlow extends Group {
    private final ColorBlock[][] tracks=new ColorBlock[(int)Math.ceil(FEED_RATE*FEED_TRAVEL*1.15f)+2][3];

    RemiliaChargeFlow() {
        for (int j=2;j>=0;j--) for (ColorBlock[] track : tracks) {
            track[j]=new ColorBlock(1,1,0xffffffff);
            track[j].visible=false;
            add(track[j]);
        }
    }

    static float noise(int n) {
        int bits=n*0x45d9f3b;
        bits=(bits^(bits>>>16))*0x45d9f3b;
        return ((bits^(bits>>>16))>>>8)*0x1p-24f;
    }

    void sample(float t,float x,float y,float h,float ax,float ay) {
        int last=(int)Math.floor((t-FIRST_ARRIVAL)*FEED_RATE);
        int used=0;
        for (int n=Math.max(0,last-tracks.length+1);n<=last && t<SPIN;n++) {
            float birth=FIRST_ARRIVAL+n/FEED_RATE;
            float travel=FEED_TRAVEL*(.85f+.30f*noise(n+71));
            if (n==0) travel=FORM_START-FIRST_ARRIVAL;
            float u=(t-birth)/travel;
            if (u>=1 || birth+travel>SPIN) continue;
            ColorBlock[] track=tracks[used++];
            float side=n%2==0?1:-1;
            float ox=x+side*(.25f+.75f*noise(n+1))*BODY_RANGE_X*h;
            float oy=y+h*(BODY_Y+(noise(n+53)-.5f)*2*BODY_RANGE_Y);
            float width=side*h*FEED_CURVE*(.72f+.55f*noise(n+97));
            boolean white=noise(n+17)<WHITE_SHARE;
            for (int j=0;j<track.length;j++) {
                float v=Math.max(0,u-j*.046f/travel), w=1-v;
                float wobble=(float)Math.sin(6*v+6*noise(n+18))*h*.037f*v*w*4;
                float px=w*w*w*ox+3*w*w*v*(ox+width)+3*w*v*v*(ax+.74f*width)+v*v*v*ax+wobble;
                float py=w*w*w*oy+3*w*w*v*(oy-h*.04f)+3*w*v*v*(ay+h*.20f)+v*v*v*ay;
                float size=Math.max(1.4f,h*(white?.060f:.079f))*(1-j*.20f);
                ColorBlock dot=track[j];
                dot.size(size,size);
                dot.x=px-size/2; dot.y=py-size/2;
                dot.hardlight(white?0xffffff:0xff213b);
                dot.alpha((j==0?1:j==1?.44f:.21f)*Math.min(1,u*14));
                dot.visible=true;
            }
        }
        for (int i=used;i<tracks.length;i++) for (ColorBlock dot:tracks[i]) dot.visible=false;
    }
}
