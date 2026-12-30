package app.isol.dump;

/** Coordinates in the small backdrop buffer, independent of display density. */
final class GlassOptics {
    private GlassOptics(){}

    // Bend more near the rim. The derivative stays smooth where the lens flattens.
    static int sample(int x,int y,int w,int h,float left,float top,float right,float bottom,float depth,float strength){
        float radius=Math.min(right-left,bottom-top)*.5f;
        float px=x+.5f,py=y+.5f;
        float dx=px-Math.max(left+radius,Math.min(right-radius,px));
        float dy=py-Math.max(top+radius,Math.min(bottom-radius,py));
        float rr=dx*dx+dy*dy;
        if(radius<=0||rr>=radius*radius||rr<.001f)return y*w+x;
        float edge=Math.min(radius,depth);
        if(rr<(radius-edge)*(radius-edge))return y*w+x;
        float length=(float)Math.sqrt(rr);
        float t=1-(radius-length)/edge;
        float gain=edge*strength*t*t/length;
        int sx=Math.min(w-1,Math.max(0,Math.round(x-dx*gain)));
        int sy=Math.min(h-1,Math.max(0,Math.round(y-dy*gain)));
        return sy*w+sx;
    }
    static int tabOffset(int width,int span,int index){
        return Math.round((width-span)*index/3f);
    }
}
