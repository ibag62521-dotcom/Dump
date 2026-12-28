package app.isol.dump;

// Shared damped response for the navigation lens, sheets and record transitions.
final class Impact {
    static boolean dismissDrag(float offset,float distance,long elapsed,float threshold,float minFling,float speed){
        return offset+distance>threshold || (distance>minFling && distance*1000>speed*elapsed);
    }
    static float smooth(float t){
        t=Math.max(0,Math.min(1,t));
        return t*t*(3-2*t);
    }
    static float spring(float t){
        if(t>=1)return 1;
        return (float)(1-Math.exp(-6.8*t)*(Math.cos(10*t)+.68*Math.sin(10*t)));
    }
    static float stretch(float t){
        return t>=1?0:(float)(Math.sin(11*t)*Math.exp(-5*t));
    }
    // Include the extra width on both sides of a lens scaled around its center.
    static float lensScale(float x,float width,float limit,float desired){
        if(width<=0||limit<=0)return 1;
        float room=Math.max(0,Math.min(x,limit-x));
        return Math.min(desired,1+2*room/width);
    }
    // Compress only the overshoot if a tall panel has little headroom.
    // The top pivot keeps the edge independent of the panel's stretch.
    static float lift(float p,float distance,float room){
        float y=(1-p)*distance;
        if(y>=0||room<=0)return Math.max(0,y);
        return (float)(room*Math.tanh(y/room));
    }
}
