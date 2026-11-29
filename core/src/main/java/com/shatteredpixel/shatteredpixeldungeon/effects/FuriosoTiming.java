package com.shatteredpixel.shatteredpixeldungeon.effects;

/** One source-audio -> combat clock mapping for sound, movement, flashes and effects. */
public final class FuriosoTiming {
    private FuriosoTiming() {}
    public static final float DAGGER_START=3.30f, DAGGER_END=4.17f;
    public static final float FINAL_START=10.10f, FINAL_END=10.95f, FINAL_STRETCH=1.3f;
    public static float clock(float original){
        float dagger=original<=DAGGER_START?original:original<DAGGER_END?
            DAGGER_START+(original-DAGGER_START)*.5f:original-(DAGGER_END-DAGGER_START)*.5f;
        return dagger+Math.max(0,Math.min(original,FINAL_END)-FINAL_START)*(FINAL_STRETCH-1);
    }
    public static float sourceTime(float time){
        float finalStart=clock(FINAL_START),finalEnd=clock(FINAL_END);
        if(time>=finalStart && time<finalEnd)return FINAL_START+(time-finalStart)/FINAL_STRETCH;
        if(time>=finalEnd)return FINAL_END+time-finalEnd;
        if(time<=DAGGER_START)return time;
        if(time<clock(DAGGER_END))return DAGGER_START+(time-DAGGER_START)*2;
        return time+(DAGGER_END-DAGGER_START)*.5f;
    }
    public static float letterbox(float time){
        float start=clock(FINAL_START),hit=clock(10.47f);
        if(time<start || time>=hit)return LETTERBOX;
        float p=(time-start)/(hit-start);
        return LETTERBOX+.09f*p*p*(3-2*p);
    }
    public static float barAngle(float time){
        float[] cues={.20f,.71f,1.34f,1.96f,2.78f,3.30f,3.68f,4.17f,4.92f,5.59f,6.22f,7.12f,7.84f,8.82f,9.45f,10.47f};
        float[] angles={-1,1,-2,2,-1.5f,-2,2,-2.5f,2,-2,3,-2,-2.5f,2.5f,-2.5f,3};
        float value=0;
        for(int i=0;i<cues.length;i++){
            float age=time-clock(cues[i]);
            if(age>=0 && age<.22f)value=angles[i]*(age<.035f?age/.035f:(.22f-age)/.185f);
        }
        return value;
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
