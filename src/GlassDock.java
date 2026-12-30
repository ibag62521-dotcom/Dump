package app.isol.dump;

import android.graphics.*;
import android.view.*;
import android.widget.*;

/** Scrolling content and floating controls are siblings. Only the narrow strip
 * under the dock is sampled, never the dock itself or an overlaid sheet. */
final class GlassDock extends LinearLayout {
    private final MainActivity a;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF capsule=new RectF();
    private final Matrix matrix=new Matrix();
    private Bitmap source,output;
    private Canvas buffer;
    private int[] color,temp,lookup,plate;
    private int w,h,previousScroll=Integer.MIN_VALUE;
    private float sx,sy;
    private boolean dirty=true;
    private final Rect waveBounds=new Rect();

    GlassDock(MainActivity host){
        super(host);a=host;
        setOrientation(VERTICAL);setWillNotDraw(false);setClipChildren(false);
    }

    void mount(){
        FrameLayout stage=new FrameLayout(a){
            @Override public void onDescendantInvalidated(View child,View target){
                super.onDescendantInvalidated(child,target);
                if(child!=a.scroll||a.sheets>0)return;
                // The home wave animation usually runs well above the glass.
                if(target instanceof Art.Waves&&target==a.homeWaves&&target.isLaidOut()){
                    waveBounds.set(0,0,target.getWidth(),target.getHeight());
                    offsetDescendantRectToMyCoords(target,waveBounds);
                    if(waveBounds.bottom<GlassDock.this.getTop()-a.dp(12))return;
                }
                changed();
            }
        };
        stage.setClipChildren(false);
        a.screen.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        stage.addView(a.scroll,new FrameLayout.LayoutParams(-1,-1));
        stage.addView(this,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        a.scroll.setOnScrollChangeListener((v,x,y,oldX,oldY)->changed());
        a.body.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->changed());
        addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            int clear=b-t+a.dp(12);
            if(a.body.getPaddingBottom()!=clear)a.body.setPadding(0,0,0,clear);
            changed();
        });
    }
    void changed(){dirty=true;invalidate();}
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        super.onLayout(changed,l,t,r,b);
        prepare();
        dirty=true;
    }
    private void prepare(){
        if(getWidth()<1||getHeight()<1)return;
        float step=Math.max(1,getResources().getDisplayMetrics().density*1.65f);
        int width=Math.max(1,Math.round(getWidth()/step)),height=Math.max(1,Math.round(getHeight()/step));
        if(w!=width||h!=height){
            w=width;h=height;
            source=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            output=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            buffer=new Canvas(source);
            color=new int[w*h];temp=new int[w*h];lookup=new int[w*h];plate=new int[w*h];
            paint.setShader(new BitmapShader(output,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP));
        }
        sx=(float)w/getWidth();sy=(float)h/getHeight();
        matrix.setScale(1/sx,1/sy);paint.getShader().setLocalMatrix(matrix);
        for(int i=0;i<lookup.length;i++)lookup[i]=i<<12;
        for(int n=0;n<getChildCount();n++){
            View v=getChildAt(n);if(v instanceof Space)continue;
            float top=v.getTop()*sy,bottom=v.getBottom()*sy;
            for(int y=(int)top;y<Math.min(h,Math.ceil(bottom));y++)for(int x=0;x<w;x++)
                lookup[y*w+x]=GlassOptics.ray(x,y,w,h,0,top,w,bottom,7.2f,1.08f,0);
        }
    }
    private void capture(){
        dirty=false;previousScroll=a.scroll.getScrollY();
        int save=buffer.save();
        buffer.scale(sx,sy);
        int originX=a.screen.getLeft()+a.screen.getPaddingLeft();
        int originY=a.screen.getTop()+a.scroll.getTop()+((View)getParent()).getTop()+getTop();
        buffer.translate(-originX,-originY);
        a.root.getBackground().draw(buffer);
        buffer.restoreToCount(save);
        save=buffer.save();
        buffer.scale(sx,sy);
        buffer.translate(a.body.getLeft(),a.body.getTop()-previousScroll-getTop());
        buffer.concat(a.body.getMatrix());
        if(a.body.getAlpha()<1)buffer.saveLayerAlpha(0,0,a.body.getWidth(),a.body.getHeight(),
            Math.round(255*a.body.getAlpha()));
        a.body.draw(buffer);
        buffer.restoreToCount(save);
        source.getPixels(color,0,w,0,0,w,h);
        Backdrop.pass(color,temp,w,h,2);
        Backdrop.pass(temp,color,h,w,2);
        Backdrop.pass(color,temp,w,h,3);
        Backdrop.pass(temp,color,h,w,3);
        for(int i=0;i<plate.length;i++)
            plate[i]=GlassOptics.adapt(GlassOptics.read(color,w,lookup[i]),a.dark);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(lookup==null||getWidth()<1||getHeight()<1)return;
        if(dirty||previousScroll!=a.scroll.getScrollY())capture();
        System.arraycopy(plate,0,temp,0,plate.length);
        // Second, mobile lens. Reuse the blur when only the tab moves.
        View pill=a.indicator;
        float cx=(pill.getX()+pill.getWidth()*.5f)*sx;
        float cy=(a.nav.getTop()+pill.getY()+pill.getHeight()*.5f)*sy;
        float rx=pill.getWidth()*pill.getScaleX()*.5f*sx,ry=pill.getHeight()*pill.getScaleY()*.5f*sy;
        int right=Math.min(w,(int)Math.ceil(cx+rx)),bottom=Math.min(h,(int)Math.ceil(cy+ry));
        for(int y=Math.max(0,(int)(cy-ry));y<bottom;y++)
            for(int x=Math.max(0,(int)(cx-rx));x<right;x++)
                temp[y*w+x]=GlassOptics.read(plate,w,GlassOptics.ray(x,y,w,h,
                    cx-rx,cy-ry,cx+rx,cy+ry,5.4f,.98f,.115f));
        output.setPixels(temp,0,w,0,0,w,h);
        for(int i=0;i<getChildCount();i++){
            View v=getChildAt(i);if(v instanceof Space)continue;
            capsule.set(v.getLeft(),v.getTop(),v.getRight(),v.getBottom());
            float radius=capsule.height()*.5f;
            canvas.drawRoundRect(capsule,radius,radius,paint);
        }
    }
}
