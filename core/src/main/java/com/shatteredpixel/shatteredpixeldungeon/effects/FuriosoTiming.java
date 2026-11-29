package com.shatteredpixel.shatteredpixeldungeon.effects;

/** One source-audio -> combat clock mapping for sound, movement, flashes and effects. */
public final class FuriosoTiming {
    private FuriosoTiming() {}
    public static final float DAGGER_START=3.30f, DAGGER_END=4.17f;
    public static float clock(float original){
        if(original<=DAGGER_START)return original;
        if(original<DAGGER_END)return DAGGER_START+(original-DAGGER_START)*.5f;
        return original-(DAGGER_END-DAGGER_START)*.5f;
    }
    public static boolean facingAway(float clock){
        return clock>=clock(9.34f) && clock<clock(10.10f);
    }
    public static float flash(float time){
        float result=0;
        float[] cues={1.34f,2.78f,6.22f,7.12f,7.84f,10.47f};
        float[] strength={.12f,.16f,.28f,.18f,.16f,.34f};
        for(int i=0;i<cues.length;i++){
            float age=time-clock(cues[i]);
            if(age>=0 && age<.12f){
                float envelope=age<.015f?age/.015f:(.12f-age)/.105f;
                result=Math.max(result,envelope*strength[i]);
            }
        }
        return result;
    }
}
