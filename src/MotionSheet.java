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
    private final MainActivity host;
    private final LinearLayout panel;
    private final View shade;
    private ValueAnimator motion;
    private boolean closing;
    private float touchY,offset;
    private long downTime;

    MotionSheet(MainActivity a, LinearLayout content){
        super(a,a.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        host=a;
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
        FrameLayout stage=new FrameLayout(a);
        stage.setClipToPadding(false);
        stage.setClipChildren(false);
        stage.setOnClickListener(v->cancel());
        stage.setFocusableInTouchMode(true);
        shade=new View(a);
        shade.setBackgroundColor(a.dark?0x55000616:0x330b1938);
        shade.setAlpha(0);
        FrameLayout backdrop=new FrameLayout(a);
        backdrop.addView(shade,new FrameLayout.LayoutParams(MATCH,MATCH));
        backdrop.addView(stage,new FrameLayout.LayoutParams(MATCH,MATCH));
        stage.setOnApplyWindowInsetsListener((v,i)->{
            int edge=a.dp(8);
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets safe=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());
                v.setPadding(safe.left+edge,safe.top+edge,safe.right+edge,safe.bottom+edge);
            }else v.setPadding(i.getSystemWindowInsetLeft()+edge,i.getSystemWindowInsetTop()+edge,i.getSystemWindowInsetRight()+edge,i.getSystemWindowInsetBottom()+edge);
            return i;
        });
        panel=new LinearLayout(a){
            protected void onMeasure(int width,int height){
                super.onMeasure(MeasureSpec.makeMeasureSpec(Math.min(MeasureSpec.getSize(width),a.dp(620)),MeasureSpec.EXACTLY),height);
            }
        };
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Build.VERSION.SDK_INT>=31?a.lens(31,true):a.round(a.dark?0xfc172338:0xfcf5f9ff,31));
        panel.setClipToOutline(true);
        panel.setElevation(a.dp(9));
        panel.setClickable(true);
        panel.setPivotY(0);
        panel.setVisibility(View.INVISIBLE);
        stage.addView(panel,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
        FrameLayout handle=new FrameLayout(a);
        View grip=new View(a);
        grip.setBackground(a.round(a.dark?0x80d3e4ff:0x6050617b,4));
        handle.addView(grip,new FrameLayout.LayoutParams(a.dp(39),a.dp(4),Gravity.CENTER));
        handle.setOnTouchListener(this::drag);
        panel.addView(handle,a.lp(MATCH,a.dp(26)));
        ScrollView sc=new ScrollView(a);
        sc.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        sc.setVerticalScrollBarEnabled(false);
        content.setPadding(a.dp(17),0,a.dp(17),a.dp(14));
        sc.addView(content);
        panel.addView(sc,a.lp(MATCH,WRAP));
        setContentView(backdrop);
        w.setLayout(MATCH,MATCH);
        stage.requestFocus();
        panel.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
            public void onLayoutChange(View v,int l,int top,int r,int b,int ol,int ot,int or,int ob){
                if(b<=top||closing)return;
                v.removeOnLayoutChangeListener(this);
                v.setPivotX((r-l)/2f);
                v.setVisibility(View.VISIBLE);
                settle(b-top+a.dp(48),true);
            }
        });
    }
    protected void onStart(){super.onStart();host.blur(true);host.dialogs.add(this);}
    protected void onStop(){stopMotion();host.dialogs.remove(this);host.blur(false);super.onStop();}
    private void stopMotion(){
        if(motion!=null){motion.removeAllListeners();motion.cancel();motion=null;}
    }
    private void place(float y,float squeeze,float alpha){
        panel.setTranslationY(y);
        panel.setScaleY(1-.031f*squeeze);
        panel.setScaleX(1+.012f*squeeze);
        shade.setAlpha(alpha);
    }
    private void settle(float travel,boolean opening){
        stopMotion();
        float bounce=Math.min(host.dp(13),Math.min(panel.getHeight()*.042f,travel*.15f));
        float alpha=shade.getAlpha();
        if(!ValueAnimator.areAnimatorsEnabled()||travel<1){place(0,0,1);return;}
        place(travel,0,alpha);
        motion=ValueAnimator.ofFloat(0,1);
        motion.setInterpolator(new LinearInterpolator());
        motion.setDuration(opening?500:350);
        motion.addUpdateListener(anim->{
            float t=(float)anim.getAnimatedValue();
            place(Impact.y(t,travel,bounce),Impact.compression(t)*bounce/host.dp(13),
                  alpha+(1-alpha)*Impact.smooth(t/.46f));
        });
        motion.start();
    }
    private boolean drag(View v,MotionEvent e){
        if(closing)return true;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                stopMotion();touchY=e.getRawY();offset=panel.getTranslationY();downTime=e.getEventTime();break;
            case MotionEvent.ACTION_MOVE:
                float y=e.getRawY()-touchY+offset;
                float f=Math.max(0,y)/panel.getHeight();
                place(Math.max(0,y),Math.min(1,Math.max(0,-y/host.dp(60))),1-Math.min(1,f));break;
            case MotionEvent.ACTION_UP:
                float distance=e.getRawY()-touchY;
                if(panel.getTranslationY()>Math.min(host.dp(118),panel.getHeight()*.28f)||
                    (distance>host.dp(30)&&distance*1000>host.dp(850)*(e.getEventTime()-downTime))){
                    cancel();break;
                }
                settle(panel.getTranslationY(),false);break;
            case MotionEvent.ACTION_CANCEL:settle(panel.getTranslationY(),false);break;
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
        float to=Math.max(from,panel.getHeight()+host.dp(64));
        motion=ValueAnimator.ofFloat(0,1);
        motion.setDuration(210);
        motion.setInterpolator(new LinearInterpolator());
        motion.addUpdateListener(anim->{
            float t=(float)anim.getAnimatedValue();
            place(from+(to-from)*t*(.32f+.68f*t),0,alpha*(1-Impact.smooth(t)));
            panel.setAlpha(1-Impact.smooth((t-.6f)/.4f));
        });
        motion.addListener(new AnimatorListenerAdapter(){
            public void onAnimationEnd(Animator anim){closeNow();}
        });
        motion.start();
    }
}
