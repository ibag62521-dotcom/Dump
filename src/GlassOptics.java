package app.isol.dump;

/** Coordinates in the downsampled, opaque backdrop strip. */
final class GlassOptics {
    private GlassOptics(){}

    static int outerRay(int x,int y,int w,int h,float left,float top,float right,float bottom){
        return ray(x,y,w,h,left,top,right,bottom,6f,.68f,0);
    }
    static int selectionRay(int x,int y,int w,int h,float left,float top,float right,float bottom){
        return selectionRay(x,y,w,h,left,top,right,bottom,0);
    }
    static int selectionRay(int x,int y,int w,int h,float left,float top,float right,float bottom,float lift){
        // Resting tint is almost flat. On contact the shoulder widens and
        // the center magnifies, without sampling icons or text drawn above it.
        return ray(x,y,w,h,left,top,right,bottom,4f+.5f*lift,.62f+.10f*lift,.008f+.065f*lift);
    }
    static int reveal(int soft,int clear,float lift){
        return blend(soft,clear,Math.round(64*lift));
    }

    // The lip preserves fine detail, while the center diffuses the scene
    // behind the labels. Compute the mixing weights only during layout.
    static int detail(int x,int y,float left,float top,float right,float bottom){
        float r=Math.min(right-left,bottom-top)*.5f;
        float px=x+.5f,py=y+.5f;
        float dx=px-Math.max(left+r,Math.min(right-r,px));
        float dy=py-Math.max(top+r,Math.min(bottom-r,py));
        float depth=r-(float)Math.sqrt(dx*dx+dy*dy);
        if(depth<0||depth>=7)return 0;
        return Math.round(54*Impact.smooth(1-depth/7));
    }
    static int sample(int[] soft,int[] sharp,int width,int ray,int detail,boolean night){
        int color=read(soft,width,ray);
        if(detail>0)color=blend(color,read(sharp,width,ray),detail);
        return adapt(color,night);
    }

    // 20 bits of pixel index, then two six-bit subpixel fractions. The dock
    // stays under 620 dp wide. Subpixel sampling avoids steps on a moving rim.
    static int ray(int x,int y,int w,int h,float left,float top,float right,float bottom,
                   float depth,float strength,float zoom){
        float r=Math.min(right-left,bottom-top)*.5f;
        float px=x+.5f,py=y+.5f;
        float dx=px-Math.max(left+r,Math.min(right-r,px));
        float dy=py-Math.max(top+r,Math.min(bottom-r,py));
        float rr=dx*dx+dy*dy;
        if(r<=0||rr>=r*r)return (y*w+x)<<12;
        // The face magnifies gently. A rounded lip turns the rays inward
        // more rapidly near the silhouette, folding a thin band of the scene.
        float edge=Math.min(r,depth);
        float gain=0;
        if(rr>(r-edge)*(r-edge)){
            float length=(float)Math.sqrt(rr);
            float t=1-(r-length)/edge;
            gain=edge*strength*t*t*(.65f+.35f*t)/length;
        }else if(zoom==0)return (y*w+x)<<12;
        float u=x-dx*gain-(px-(left+right)*.5f)*zoom;
        float v=y-dy*gain-(py-(top+bottom)*.5f)*zoom;
        int fx=Math.max(0,Math.min((w-1)*64,Math.round(u*64)));
        int fy=Math.max(0,Math.min((h-1)*64,Math.round(v*64)));
        return ((fy/64*w+fx/64)<<12)|((fy&63)<<6)|(fx&63);
    }
    private static int blend(int a,int b,int t){
        int rb=(((a&0xff00ff)*(64-t)+(b&0xff00ff)*t+0x200020)>>>6)&0xff00ff;
        int g=(((a&0xff00)*(64-t)+(b&0xff00)*t+0x2000)>>>6)&0xff00;
        return 0xff000000|rb|g;
    }
    static int read(int[] pixels,int width,int ray){
        int i=ray>>>12,x=ray&63,y=(ray>>>6)&63;
        int top=x==0?pixels[i]:blend(pixels[i],pixels[i+1],x);
        if(y==0)return top;
        i+=width;
        return blend(top,x==0?pixels[i]:blend(pixels[i],pixels[i+1],x),y);
    }
    // Preserve nearby colors while compressing local luminance under the ink.
    static int adapt(int rgb,boolean night){
        int luma=(54*((rgb>>16)&255)+183*((rgb>>8)&255)+19*(rgb&255))>>8;
        if(night)return blend(rgb,0xff100e15,Math.min(12,1+luma*11/255));
        return blend(rgb,0xffffffff,Math.min(10,1+(255-luma)*9/255));
    }
    // The 1.9.6 stops, with only the opacity reduced by twelve percent.
    static int classicAlpha(boolean night,boolean selected,int stop){
        int alpha=selected?(night?new int[]{205,149,165}[stop]:new int[]{203,151,141}[stop])
            :(night?new int[]{183,144,179}[stop]:new int[]{161,112,154}[stop]);
        return Math.round(alpha*.88f);
    }
    static int tabOffset(int width,int span,int index){
        return Math.round((width-span)*index/3f);
    }
}
