package app.isol.dump;

import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;

/** A single frozen, full-window blur shared by the stack of sheets. */
final class Backdrop implements View.OnLayoutChangeListener {
    private final View root;
    private final int step;
    private Drawable layer;

    Backdrop(View root,int step){
        this.root=root;this.step=Math.max(1,step);
        root.addOnLayoutChangeListener(this);
        show();
    }
    void close(){
        root.removeOnLayoutChangeListener(this);
        if(layer!=null)root.getOverlay().remove(layer);
        layer=null;
    }
    public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
        if(layer==null)show();
        else layer.setBounds(0,0,r-l,b-t);
    }
    private void show(){
        int width=root.getWidth(),height=root.getHeight();
        if(width<1||height<1)return;
        // Capture across the card edges. No per-view clipping or partial GPU damage.
        int w=Math.max(1,width/step),h=Math.max(1,height/step);
        Bitmap frame=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(frame);
        c.scale((float)w/width,(float)h/height);
        root.draw(c);
        int[] pixels=new int[w*h],temp=new int[w*h];
        frame.getPixels(pixels,0,w,0,0,w,h);
        // Three separable box passes approximate a broad Gaussian. Each pass
        // transposes to make both directions contiguous and extends the edges.
        for(int radius:new int[]{12,13,14}){
            pass(pixels,temp,w,h,radius);
            pass(temp,pixels,h,w,radius);
        }
        frame.setPixels(pixels,0,w,0,0,w,h);
        BitmapDrawable d=new BitmapDrawable(root.getResources(),frame);
        d.setFilterBitmap(true);
        d.setBounds(0,0,width,height);
        layer=d;root.getOverlay().add(layer);
    }
    private static void pass(int[] in,int[] out,int w,int h,int radius){
        int size=2*radius+1,half=size/2;
        for(int y=0;y<h;y++){
            int start=y*w,r=0,g=0,b=0;
            for(int k=-radius;k<=radius;k++){
                int color=in[start+Math.min(w-1,Math.max(0,k))];
                r+=Color.red(color);g+=Color.green(color);b+=Color.blue(color);
            }
            for(int x=0;x<w;x++){
                out[x*h+y]=Color.rgb((r+half)/size,(g+half)/size,(b+half)/size);
                int from=in[start+Math.max(0,x-radius)],to=in[start+Math.min(w-1,x+radius+1)];
                r+=Color.red(to)-Color.red(from);
                g+=Color.green(to)-Color.green(from);
                b+=Color.blue(to)-Color.blue(from);
            }
        }
    }
}
