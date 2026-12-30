package app.isol.dump;

import android.animation.*;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.*;
import android.view.animation.LinearInterpolator;
import android.widget.*;
import static app.isol.dump.MainActivity.MATCH;
import static app.isol.dump.MainActivity.WRAP;

final class MotionSheet extends Dialog {
    MultiSelect selection;
    void pin(LinearLayout toolbar){
        LinearLayout.LayoutParams p=host.lp(MATCH,WRAP);
        p.setMargins(host.dp(15),0,host.dp(15),host.dp(8));
        panel.addView(toolbar,1,p);
    }
    void footer(View button){
        View scroller=panel.getChildAt(panel.getChildCount()-1);
        scroller.setLayoutParams(new LinearLayout.LayoutParams(MATCH,WRAP,1));
        LinearLayout.LayoutParams params=host.lp(MATCH,WRAP);
        params.setMargins(host.dp(17),host.dp(6),host.dp(17),host.dp(14));
        panel.addView(button,params);
    }
    @Override public void onBackPressed(){
        if(selection!=null&&selection.active())selection.exit();
        else super.onBackPressed();
    }
    private final MainActivity host;
    private final LinearLayout panel;
    private final View shade;
    private final FrameLayout stage;
    private ValueAnimator motion;
    private boolean closing;
    private final boolean center;
    private final SheetCover<MotionSheet> cover;
    private MotionSheet behind;
    private float touchY,offset;
    private long downTime;

    MotionSheet(MainActivity a,LinearLayout content){this(a,content,false);}
    MotionSheet(MainActivity a,LinearLayout content,boolean centered){this(a,content,centered,false);}
    MotionSheet(MainActivity a,LinearLayout content,boolean centered,boolean exclusive){
        super(a,a.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        host=a;center=centered;
        cover=exclusive?new SheetCover<>(s->s.panel.getVisibility()==View.VISIBLE,MotionSheet::isShowing,
            (s,visible)->s.panel.setVisibility(visible?View.VISIBLE:View.INVISIBLE)):null;
        Window w=getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setWindowAnimations(0);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        w.getDecorView().setSystemUiVisibility((a.dark?0:0x2010)|0x500);
        if(Build.VERSION.SDK_INT>=30)w.setDecorFitsSystemWindows(false);

        // The window covers the whole screen. Only its inner card moves.
        stage=new FrameLayout(a);
        stage.setClipToPadding(false);
        stage.setClipChildren(false);
        stage.setOnClickListener(v->cancel());
        stage.setFocusableInTouchMode(true);
        shade=new View(a);
        shade.setBackgroundColor(center?(a.dark?a.colors.tint(0x820f0205):a.colors.tint(0x50321821)):(a.dark?a.colors.tint(0x50110004):a.colors.tint(0x302a1219)));
        shade.setAlpha(0);
        FrameLayout backdrop=new FrameLayout(a);
        backdrop.addView(shade,new FrameLayout.LayoutParams(MATCH,MATCH));
        backdrop.addView(stage,new FrameLayout.LayoutParams(MATCH,MATCH));
        stage.setOnApplyWindowInsetsListener((v,i)->{
            int edge=a.dp(center?23:8);
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets safe=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());
                v.setPadding(safe.left+edge,safe.top+edge,safe.right+edge,safe.bottom+edge);
            }else v.setPadding(i.getSystemWindowInsetLeft()+edge,i.getSystemWindowInsetTop()+edge,i.getSystemWindowInsetRight()+edge,i.getSystemWindowInsetBottom()+edge);
            return i;
        });
        panel=new LinearLayout(a){
            protected void onMeasure(int width,int height){
                super.onMeasure(MeasureSpec.makeMeasureSpec(Math.min(MeasureSpec.getSize(width),a.dp(center?382:620)),MeasureSpec.EXACTLY),height);
            }
        };
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(a.lens(31,true));
        panel.setClipToOutline(true);
        panel.setElevation(a.dp(9));
        panel.setClickable(true);

        if(!center)panel.setPivotY(0);
        panel.setVisibility(View.INVISIBLE);
        stage.addView(panel,new FrameLayout.LayoutParams(MATCH,WRAP,center?Gravity.CENTER:Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
        if(!center){
            FrameLayout handle=new FrameLayout(a);
            View grip=new View(a);
            grip.setBackground(a.round(a.dark?a.colors.tint(0x80ffe0e2):a.colors.tint(0x606e5358),4));
            handle.addView(grip,new FrameLayout.LayoutParams(a.dp(39),a.dp(4),Gravity.CENTER));
            handle.setOnTouchListener(this::drag);
            panel.addView(handle,a.lp(MATCH,a.dp(26)));
        }
        ScrollView sc=new ScrollView(a);
        sc.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        sc.setVerticalScrollBarEnabled(false);
        if(center)a.pad(content,19,20);else content.setPadding(a.dp(17),0,a.dp(17),a.dp(14));
        sc.addView(content);
        panel.addView(sc,a.lp(MATCH,WRAP));
        setContentView(backdrop);
        w.setLayout(MATCH,MATCH);
        stage.requestFocus();
        panel.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
            public void onLayoutChange(View v,int l,int top,int r,int b,int ol,int ot,int or,int ob){
                if(b<=top||closing)return;
                v.removeOnLayoutChangeListener(this);

                v.setVisibility(View.VISIBLE);
                settle(center?a.dp(10):Math.min(a.dp(72),(b-top)*.45f),true);
            }
        });
    }
    protected void onStart(){
        super.onStart();
        if(cover!=null){
            // Wheel sheets stay translucent, but never render any underlying dialog's content.
            // Preserve the laid-out parent panels and their original decor alpha.
            int hidden=cover.hide(host.dialogs);
            android.util.Log.i("DumpSheet","Wheel opened: hidden="+hidden+" visible="+cover.visibleCount());
        }else if(center&&!host.dialogs.isEmpty()&&Build.VERSION.SDK_INT>=31){
            behind=host.dialogs.get(host.dialogs.size()-1);
            behind.panel.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(
                host.dp(5),host.dp(5),android.graphics.Shader.TileMode.CLAMP));
        }
        host.blur(true);host.dialogs.add(this);
    }
    protected void onStop(){
        stopMotion();
        if(cover!=null){
            int restored=cover.restore();
            android.util.Log.i("DumpSheet","Wheel closed: restored="+restored);
        }
        if(behind!=null&&Build.VERSION.SDK_INT>=31)behind.panel.setRenderEffect(null);
        host.dialogs.remove(this);host.blur(false);super.onStop();
    }
    private void stopMotion(){
        if(motion!=null){motion.removeAllListeners();motion.cancel();motion=null;}
    }
    private void place(float y,float alpha){
        panel.setTranslationY(y);
        shade.setAlpha(alpha);
        panel.setAlpha(alpha);
    }
    private void settle(float travel,boolean opening){
        stopMotion();
        float alpha=shade.getAlpha();
        float startX=opening?(center?.91f:.975f):panel.getScaleX();
        float startY=opening?(center?.91f:.95f):panel.getScaleY();
        if(!ValueAnimator.areAnimatorsEnabled()||travel<1){
            place(0,1);panel.setScaleX(1);panel.setScaleY(1);return;
        }
        place(travel,alpha);
        motion=ValueAnimator.ofFloat(0,1);
        motion.setInterpolator(new LinearInterpolator());
        motion.setDuration(center?350:opening?470:385);
        motion.addUpdateListener(anim->{
            float t=(float)anim.getAnimatedValue(),p=Impact.spring(t);
            float room=Math.max(0,panel.getTop()-stage.getPaddingTop()+host.dp(center?18:6));
            float wave=Impact.stretch(t);
            float y=Impact.lift(p,travel,room);
            float margin=Math.max(0,Math.min(panel.getLeft(),stage.getWidth()-panel.getRight())-host.dp(2));
            panel.setScaleX(Math.min(1+2*margin/Math.max(1,panel.getWidth()),1+(startX-1)*(1-p)+.012f*wave));
            float scaleY=1+(startY-1)*(1-p)-.010f*wave;
            float roomBelow=Math.max(0,stage.getHeight()-panel.getBottom()-Math.max(0,y));
            float maxY=center?1+2*Math.min(Math.max(0,panel.getTop()+y),roomBelow)/Math.max(1,panel.getHeight())
                              :1+roomBelow/Math.max(1,panel.getHeight());
            panel.setScaleY(Math.min(maxY,scaleY));
            place(y,alpha+(1-alpha)*Math.min(1,p));
        });
        motion.start();
    }
    private boolean drag(View v,MotionEvent e){
        if(closing)return true;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                ((GlassSurface)panel.getBackground()).contact(true);
                stopMotion();touchY=e.getRawY();offset=panel.getTranslationY();downTime=e.getEventTime();break;
            case MotionEvent.ACTION_MOVE:
                float y=e.getRawY()-touchY+offset;
                float f=Math.max(0,y)/panel.getHeight();
                panel.setTranslationY(Math.max(0,y));
                panel.setScaleX(1-.042f*Math.min(1,f));
                panel.setScaleY(1-.022f*Math.min(1,f));
                panel.setAlpha(1);shade.setAlpha(1-Math.min(1,f));break;
            case MotionEvent.ACTION_UP:
                ((GlassSurface)panel.getBackground()).contact(false);
                float distance=e.getRawY()-touchY;
                // MOVE events may be batched while the glass is rendering. The UP
                // position includes the final segment, even when it was never drawn.
                if(Impact.dismissDrag(offset,distance,e.getEventTime()-downTime,
                    Math.min(host.dp(118),panel.getHeight()*.28f),host.dp(30),host.dp(850))){
                    cancel();break;
                }
                settle(panel.getTranslationY(),false);break;
            case MotionEvent.ACTION_CANCEL:
                ((GlassSurface)panel.getBackground()).contact(false);
                settle(panel.getTranslationY(),false);break;
        }
        return true;
    }
    public boolean dispatchTouchEvent(MotionEvent e){return closing||super.dispatchTouchEvent(e);}
    void closeNow(){closing=true;stopMotion();super.dismiss();}
    public void dismiss(){
        if(closing||!isShowing())return;
        closing=true;
        if(!ValueAnimator.areAnimatorsEnabled()||panel.getHeight()==0||getWindow().getDecorView().getAlpha()==0){
            closeNow();return;
        }
        stopMotion();
        float from=panel.getTranslationY(),alpha=shade.getAlpha();
        float to=center?host.dp(6):Math.max(from,host.dp(84));
        float sx=panel.getScaleX(),sy=panel.getScaleY(),opacity=panel.getAlpha();
        motion=ValueAnimator.ofFloat(0,1);
        motion.setDuration(center?165:205);
        motion.setInterpolator(new LinearInterpolator());
        motion.addUpdateListener(anim->{
            float t=(float)anim.getAnimatedValue();
            float p=Impact.smooth(t),pull=(float)Math.sin(Math.PI*t);
            panel.setTranslationY(from+(to-from)*p);
            panel.setScaleX(sx*(1-(center?.1f:.047f)*p+.009f*pull));
            panel.setScaleY(sy*(1-(center?.1f:.08f)*p));
            panel.setAlpha(opacity*(1-p));shade.setAlpha(alpha*(1-p));
        });
        motion.addListener(new AnimatorListenerAdapter(){
            public void onAnimationEnd(Animator anim){closeNow();}
        });
        motion.start();
    }
}
