package app.isol.dump;

import android.graphics.*;
import android.view.*;
import android.widget.*;

/** Scrolling content and floating controls are siblings. Only the narrow strip
 * under the dock is sampled, never the dock itself or an overlaid sheet. */
final class GlassDock extends LinearLayout {
    private final MainActivity a;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF[] panes={new RectF(),new RectF(),new RectF()};
    private LinearLayout entry;
    private FrameLayout typing,voice;
    private final Matrix matrix=new Matrix();
    private Bitmap source,output;
    private Canvas buffer;
    private int[] color,temp,lookup,plate,sharp,clear;
    private byte[] detail;
    private int w,h,previousScroll=Integer.MIN_VALUE;
    private float sx,sy;
    private boolean dirty=true,clearReady;
    private final Rect waveBounds=new Rect();
    private long lastWaveFrame;

    GlassDock(MainActivity host){
        super(host);a=host;
        setOrientation(VERTICAL);setWillNotDraw(false);setClipChildren(false);
    }

    // Keep the glass stationary when the label or icon scales on press.
    void addEntry(TextView prompt,View mic){
        entry=a.box(true);entry.setClipChildren(false);
        typing=new FrameLayout(a);voice=new FrameLayout(a);
        a.glass(typing,100);a.glass(voice,27);
        typing.setAddStatesFromChildren(true);voice.setAddStatesFromChildren(true);
        // A press only changes the material mix. Keep the two backdrops
        // independent so the empty gap always reveals the actual scroll view.
        ((GlassSurface)typing.getBackground()).onLift(this::invalidate);
        ((GlassSurface)voice.getBackground()).onLift(this::invalidate);
        prompt.setMinHeight(a.dp(54));
        typing.addView(prompt,new FrameLayout.LayoutParams(-1,-2));
        voice.addView(mic,new FrameLayout.LayoutParams(-1,-1));
        entry.addView(typing,a.flex());
        entry.addView(new Space(a),a.lp(a.dp(9),1));
        entry.addView(voice,a.lp(a.dp(54),a.dp(54)));
        addView(entry,a.lp(-1,-2));a.gap(this,11);
    }

    boolean isEntryControl(View view){
        return view.getParent()==typing||view.getParent()==voice;
    }

    void mount(){
        FrameLayout stage=new FrameLayout(a){
            @Override public void onDescendantInvalidated(View child,View target){
                super.onDescendantInvalidated(child,target);
                if(child!=a.scroll||a.sheets>0)return;
                // The empty schedule may sit behind the dock. Only the slow
                // ambient wave is rate limited, never input, scrolling or tabs.
                if(target instanceof Art.Waves&&target==a.homeWaves&&target.isLaidOut()){
                    waveBounds.set(0,0,target.getWidth(),target.getHeight());
                    offsetDescendantRectToMyCoords(target,waveBounds);
                    if(waveBounds.bottom<GlassDock.this.getTop()-a.dp(12)
                            ||waveBounds.top>=GlassDock.this.getBottom())return;
                    long now=android.os.SystemClock.uptimeMillis();
                    if(now-lastWaveFrame<32)return;
                    lastWaveFrame=now;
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
            sharp=new int[w*h];clear=new int[w*h];detail=new byte[w*h];
            paint.setShader(new BitmapShader(output,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP));
        }
        sx=(float)w/getWidth();sy=(float)h/getHeight();
        matrix.setScale(1/sx,1/sy);paint.getShader().setLocalMatrix(matrix);
        for(int i=0;i<lookup.length;i++){lookup[i]=i<<12;detail[i]=0;}
        // Refraction, clipping and the visible outline share exactly the same
        // bounds. The space between the two top controls is never painted.
        panes[0].set(typing.getLeft(),typing.getTop(),typing.getRight(),typing.getBottom());
        panes[1].set(voice.getLeft(),voice.getTop(),voice.getRight(),voice.getBottom());
        panes[0].offset(entry.getLeft(),entry.getTop());
        panes[1].offset(entry.getLeft(),entry.getTop());
        panes[2].set(a.nav.getLeft(),a.nav.getTop(),a.nav.getRight(),a.nav.getBottom());
        for(RectF pane:panes){
            float left=pane.left*sx,top=pane.top*sy,right=pane.right*sx,bottom=pane.bottom*sy;
            for(int y=Math.max(0,(int)top);y<h&&y<bottom;y++)
                for(int x=Math.max(0,(int)left);x<w&&x<right;x++){
                    lookup[y*w+x]=GlassOptics.outerRay(x,y,w,h,left,top,right,bottom);
                    detail[y*w+x]=(byte)GlassOptics.detail(x,y,left,top,right,bottom);
                }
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
        Backdrop.pass(color,temp,w,h,1);
        Backdrop.pass(temp,sharp,h,w,1);
        Backdrop.pass(sharp,temp,w,h,5);
        Backdrop.pass(temp,color,h,w,4);
        for(int i=0;i<plate.length;i++)
            plate[i]=GlassOptics.sample(color,sharp,w,lookup[i],detail[i],a.dark);
        clearReady=false;
    }
    // Defer the clearer layer until contact. Ordinary scrolling never needs it.
    private void prepareClear(){
        if(clearReady)return;
        for(int i=0;i<plate.length;i++)
            clear[i]=GlassOptics.sample(color,sharp,w,lookup[i],42+detail[i]/3,a.dark);
        clearReady=true;
    }
    private void reveal(View control,RectF pane){
        float lift=((GlassSurface)control.getBackground()).lift();
        if(lift<=0)return;
        prepareClear();
        int left=Math.max(0,(int)(pane.left*sx)),top=Math.max(0,(int)(pane.top*sy));
        int right=Math.min(w,(int)Math.ceil(pane.right*sx)),bottom=Math.min(h,(int)Math.ceil(pane.bottom*sy));
        for(int y=top;y<bottom;y++)for(int x=left;x<right;x++){
            int i=y*w+x;
            temp[i]=GlassOptics.reveal(plate[i],clear[i],lift);
        }
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(lookup==null||getWidth()<1||getHeight()<1)return;
        if(dirty||previousScroll!=a.scroll.getScrollY())capture();
        System.arraycopy(plate,0,temp,0,plate.length);
        reveal(typing,panes[0]);reveal(voice,panes[1]);
        // Second, mobile lens. Reuse the blur when only the tab moves.
        View pill=a.indicator;
        float lift=((GlassSurface)pill.getBackground()).lift();
        if(lift>0)prepareClear();
        float cx=(pill.getX()+pill.getWidth()*.5f)*sx;
        float cy=(a.nav.getTop()+pill.getY()+pill.getHeight()*.5f)*sy;
        float rx=pill.getWidth()*pill.getScaleX()*.5f*sx,ry=pill.getHeight()*pill.getScaleY()*.5f*sy;
        float lensRadius=Math.min(rx,ry);
        int right=Math.min(w,(int)Math.ceil(cx+rx)),bottom=Math.min(h,(int)Math.ceil(cy+ry));
        for(int y=Math.max(0,(int)(cy-ry));y<bottom;y++)
            for(int x=Math.max(0,(int)(cx-rx));x<right;x++){
                int i=y*w+x;
                float dx=Math.max(0,Math.abs(x+.5f-cx)-rx+lensRadius);
                float dy=Math.max(0,Math.abs(y+.5f-cy)-ry+lensRadius);
                if(dx*dx+dy*dy>=lensRadius*lensRadius)continue;
                int ray=GlassOptics.selectionRay(x,y,w,h,cx-rx,cy-ry,cx+rx,cy+ry,lift);
                int base=GlassOptics.read(plate,w,ray);
                temp[i]=lift==0?base:GlassOptics.reveal(base,GlassOptics.read(clear,w,ray),lift);
            }
        output.setPixels(temp,0,w,0,0,w,h);
        for(RectF pane:panes){
            float radius=Math.min(pane.width(),pane.height())*.5f;
            canvas.drawRoundRect(pane,radius,radius,paint);
        }
    }
}
