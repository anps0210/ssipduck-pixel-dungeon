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
    public static final float LETTERBOX=.16f;
    public static boolean inverted(float time){
        float start=clock(10.47f);
        return time>=start && time<start+1f;
    }
    public static float impactPulse(float time){
        float value=0;
        for(float cue:new float[]{.20f,.71f,1.34f,1.96f,2.78f,3.30f,3.68f,4.17f,4.92f,5.59f,6.22f,7.12f,7.84f,8.82f,9.45f,10.47f}){
            float age=time-clock(cue);
            if(age>=0 && age<.18f)value=Math.max(value,(1-age/.18f)*(cue==6.22f || cue==10.47f?1f:.55f));
        }
        return value;
    }
    public static float greatswordContact(float time){
        float a=clock(6.05f),b=clock(6.22f),c=clock(6.53f),d=clock(6.65f);
        if(time<a || time>=d)return 0;
        if(time<b)return (time-a)/(b-a);
        if(time<=c)return 1;
        return (d-time)/(d-c);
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
