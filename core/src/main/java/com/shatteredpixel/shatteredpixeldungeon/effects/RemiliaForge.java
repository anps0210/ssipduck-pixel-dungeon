package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import static com.shatteredpixel.shatteredpixeldungeon.effects.RemiliaRage.*;
import static com.shatteredpixel.shatteredpixeldungeon.effects.RemiliaChargeFlow.noise;

/** The knot stays at the tail. Each short-lived spark starts on an opaque texel
 * from the mask edge at its birth time, independently of the body particles. */
final class RemiliaForge extends Group {
    private final Halo glow=new Halo(1,0xff1633,0);
    private final ColorBlock core=new ColorBlock(1,1,0xffffffff);
    private final ColorBlock[] swirl=new ColorBlock[5];
    private final ColorBlock[] sparks=new ColorBlock[(int)Math.ceil(EDGE_RATE*EDGE_LIFE)+1];

    RemiliaForge() {
        add(glow);
        for (int i=0;i<swirl.length;i++) {
            swirl[i]=new ColorBlock(1,1,i%3==0?0xffffffff:0xffff3453);
            add(swirl[i]);
        }
        add(core);
        for(int i=0;i<sparks.length;i++) {
            sparks[i]=new ColorBlock(1,1,0xffffffff);
            add(sparks[i]);
        }
        visible=false;
    }

    void sample(float t,float ax,float ay,float baseH,FormingGungnir weapon) {
        float fraction=formation(t);
        visible=t>=FORM_START && t<SPIN;
        if (!visible) return;
        float strength=smooth(progress(t,FORM_START,FORM_START+.18f))
                *(1-smooth(progress(t,SPIN-.12f,SPIN)));
        glow.radius(baseH*(.14f+.10f*fraction));
        glow.point(ax,ay);
        glow.alpha((.58f+.37f*fraction)*strength);
        float size=Math.max(1.3f,baseH*(.038f+.040f*fraction));
        core.size(size,size);
        core.x=ax-size/2; core.y=ay-size/2;
        core.alpha((.65f+.35f*fraction)*strength);
        for(int i=0;i<swirl.length;i++) {
            float p=(t-FORM_START)*2.7f+i/(float)swirl.length;
            float age=p-(float)Math.floor(p);
            double angle=i*2.4+age*3.2;
            float r=(1-age)*baseH*.145f;
            ColorBlock m=swirl[i];
            m.x=ax+(float)Math.cos(angle)*r-.5f;
            m.y=ay+(float)Math.sin(angle)*r*.73f-.5f;
            m.alpha(strength*4*age*(1-age));
        }

        int last=(int)Math.floor((t-FORM_START)*EDGE_RATE);
        int used=0;
        for(int n=Math.max(0,last-sparks.length+1);n<=last;n++) {
            float birth=FORM_START+n/EDGE_RATE;
            float age=(t-birth)/EDGE_LIFE;
            if(age<0 || age>=1) continue;
            int pixel=weapon.surfacePixel(formation(birth),noise(n+72));
            float dx=pixel%64+.5f-FormingGungnir.TAIL;
            float dy=pixel/64+.5f-FormingGungnir.TAIL;
            float unit=baseH*(1+DRUM_ZOOM*drumPulse(birth))*weaponSize(birth)/128f;
            float side=dx==dy?(n%2==0?1:-1):Math.signum(dy-dx);
            float drift=Math.min(EDGE_SPREAD,EDGE_SPEED*age*EDGE_LIFE)*baseH;
            float vx=side*(.4f+.6f*noise(n+99)), vy=-.35f-.55f*noise(n+24);
            ColorBlock spark=sparks[used++];
            spark.hardlight(n%3==0?0xffffff:0xff3147);
            spark.size(Math.max(1,baseH*.085f*(1-age)),Math.max(.8f,baseH*.033f));
            spark.angle=(float)Math.toDegrees(Math.atan2(vy,vx));
            spark.x=ax+(dy-dx)*unit+vx*drift;
            spark.y=ay-(dx+dy)*unit+vy*drift;
            spark.alpha(EDGE_BRIGHTNESS*(1-age)*strength);
            spark.visible=true;
        }
        for(int i=used;i<sparks.length;i++) sparks[i].visible=false;
    }
}
