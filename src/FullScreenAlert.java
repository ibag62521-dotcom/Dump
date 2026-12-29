package app.isol.dump;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import app.isol.dump.Records.Item;

/** Dedicated, non-exported activity launched through the user's notification.
 * It never dismisses or bypasses the lock screen. */
public final class FullScreenAlert extends Activity {
    long id,soundToken;
    String testTag;
    final FullSoundPlayer controlledPlayer=new FullSoundPlayer();
    boolean triedSound;
    boolean demo,early,snoozed,dark,started;
    long eventAt;
    Item item;
    Reminder rule;
    Palette palette;
    TextView heading,time,title,detail;
    int ink,muted,accent,fill,pale;
    final BroadcastReceiver unlocked=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){updatePrivacy();}
    };
    int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        load();
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);controlledPlayer.stop();setIntent(intent);load();startControlledSound();}
    @Override protected void onStart(){
        super.onStart();started=true;
        if(Build.VERSION.SDK_INT>=33)registerReceiver(unlocked,new IntentFilter(Intent.ACTION_USER_PRESENT),Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(unlocked,new IntentFilter(Intent.ACTION_USER_PRESENT));
    }
    @Override protected void onPause(){controlledPlayer.stop();super.onPause();}
    @Override protected void onStop(){if(started){unregisterReceiver(unlocked);started=false;}super.onStop();}
    @Override protected void onResume(){super.onResume();updatePrivacy();startControlledSound();}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)updatePrivacy();}
    private void load(){
        Intent intent=getIntent();id=intent.getLongExtra("note",-1);soundToken=intent.getLongExtra("soundToken",0);triedSound=false;
        demo=intent.getBooleanExtra("demo",false)&&id==0;testTag=intent.getStringExtra("testTag");
        eventAt=intent.getLongExtra("eventAt",0);
        early=intent.getBooleanExtra("early",false);snoozed=intent.getBooleanExtra("snoozed",false);
        if(demo){
            item=new Item();item.title="테스트 알림";item.type=Parser.EVENT;
            item.time=LocalTime.now().plusMinutes(early?intent.getIntExtra("lead",0):0).format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT));
            rule=new Reminder(intent.getStringExtra("rule"));
        }else{
            try(Records db=new Records(this)){item=db.find(id);if(item!=null)rule=Alerts.rule(this,item.rule);}
        }
        if(item==null||rule==null||!rule.enabled||!rule.fullScreen()||(!demo&&!item.timed())){finish();return;}
        palette=Palette.current(this);
        int appearance=getSharedPreferences("MainActivity",0).getInt("appearance",0);
        dark=appearance==2||(appearance==0&&(getResources().getConfiguration().uiMode&48)==32);
        ink=palette.tint(dark?0xfff9f3f4:0xff21191c);
        muted=palette.tint(dark?0xffd1c2c8:0xff695d63);
        accent=palette.accent(dark);fill=palette.solid(dark);
        pale=Palette.blend(dark?0xff262332:0xfff2f5fc,dark?palette.mid:palette.bright,dark?.30f:.26f);
        buildScreen();
    }
    private GradientDrawable round(int color){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(30));return d;
    }
    private TextView label(float size,int color,boolean bold){
        TextView t=new TextView(this);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return t;
    }
    private void spacer(LinearLayout column,float weight,int minimum){
        Space s=new Space(this);s.setMinimumHeight(dp(minimum));column.addView(s,new LinearLayout.LayoutParams(-1,dp(minimum),weight));
    }
    private TextView button(String name,int bg,int color,Runnable action){
        TextView t=label(18,color,true);t.setText(name);t.setBackground(round(bg));t.setMinHeight(dp(56));
        t.setPadding(dp(12),dp(8),dp(12),dp(8));t.setOnClickListener(v->action.run());return t;
    }
    private void buildScreen(){
        Window w=getWindow();w.setStatusBarColor(Color.TRANSPARENT);w.setNavigationBarColor(Color.TRANSPARENT);
        if(Build.VERSION.SDK_INT>=30)w.setDecorFitsSystemWindows(false);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
        FrameLayout root=new FrameLayout(this);
        root.addView(new Glow(this,palette,dark),new FrameLayout.LayoutParams(-1,-1));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(dp(24),dp(22),dp(24),dp(22));
        scroll.addView(column,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        root.setOnApplyWindowInsetsListener((v,in)->{
            if(Build.VERSION.SDK_INT>=30){
                Insets bars=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                column.setPadding(bars.left+dp(24),bars.top+dp(22),bars.right+dp(24),bars.bottom+dp(22));
            }else column.setPadding(in.getSystemWindowInsetLeft()+dp(24),in.getSystemWindowInsetTop()+dp(22),in.getSystemWindowInsetRight()+dp(24),in.getSystemWindowInsetBottom()+dp(22));
            return in;
        });
        heading=label(17,accent,true);column.addView(heading,new LinearLayout.LayoutParams(-1,-2));
        spacer(column,1,28);
        time=label(58,accent,true);time.setSingleLine(true);
        time.setAutoSizeTextTypeUniformWithConfiguration(28,58,1,TypedValue.COMPLEX_UNIT_SP);
        column.addView(time,new LinearLayout.LayoutParams(-1,dp(82)));
        title=label(27,ink,true);title.setMaxLines(4);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        column.addView(title,new LinearLayout.LayoutParams(-1,-2));
        spacer(column,0,14);detail=label(15,muted,false);column.addView(detail,new LinearLayout.LayoutParams(-1,-2));
        spacer(column,1.8f,42);
        column.addView(button(rule.snooze+"분 후 다시 알림",pale,accent,()->respond(Alerts.DELAY)),new LinearLayout.LayoutParams(-1,-2));
        spacer(column,0,12);
        column.addView(button(item.type==Parser.TASK&&rule.repeat==0?"완료":"확인",fill,Color.WHITE,()->respond(Alerts.DONE)),new LinearLayout.LayoutParams(-1,-2));
        setContentView(root);root.requestApplyInsets();updatePrivacy();
    }
    private void updatePrivacy(){
        if(heading==null||item==null||rule==null)return;
        boolean hidden=rule.hideContent(getSystemService(KeyguardManager.class).isKeyguardLocked());
        heading.setText(hidden?"Dump 알림":"Dump · "+(demo?"테스트 알림":Parser.labels[item.type]+" 알림"));
        time.setText(hidden?"알림":item.time);
        title.setText(hidden?"예약한 알림이 있어요":item.displayTitle());
        String when=eventAt>0?Instant.ofEpochMilli(eventAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("M월 d일 HH:mm",Locale.KOREAN)):item.time;
        detail.setText(hidden?"잠금을 해제하면 내용을 확인할 수 있어요":snoozed?"다시 알림 시간이에요":
            early?rule.leadLabel()+" 미리 알림  ·  "+when:demo?"전체 화면 알림 테스트":"예약한 알림 시간이에요");
    }
    private void startControlledSound(){
        if(triedSound||rule==null||isFinishing())return;
        if(demo&&getIntent().getBooleanExtra("previewOnly",false)){
            triedSound=true;controlledPlayer.play(this,rule,3500,null);return;
        }
        if(!Alerts.soundPending(id,soundToken))return;
        triedSound=true;final long record=id,token=soundToken;
        controlledPlayer.play(this,rule,30000,()->Alerts.soundPending(record,token),
            ()->Alerts.soundOpened(record,token),()->Alerts.soundFailed(record,token));
    }
    private void respond(String action){
        controlledPlayer.stop();if(demo&&testTag!=null)Alerts.clearTest(this,testTag);else Alerts.clear(this,id);
        if(!demo)sendBroadcast(new Intent(this,Alerts.class).setAction(action).setData(Uri.parse("dump://record/"+id)).putExtra("note",id));
        finish();
    }
    /** Peripheral, low-opacity ambient colors: no new drawing while hidden. */
    static final class Glow extends View {
        final Palette p;final boolean night;final long begun=SystemClock.uptimeMillis();
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Glow(Context c,Palette p,boolean night){super(c);this.p=p;this.night=night;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);
            int w=getWidth(),h=getHeight();if(w==0||h==0)return;
            boolean animate=ValueAnimator.areAnimatorsEnabled()&&isShown()&&getWindowVisibility()==VISIBLE;
            float t=animate?(SystemClock.uptimeMillis()-begun)/1000f:0f;
            canvas.drawColor(Palette.blend(night?0xff10121b:0xfff6f8fc,night?p.mid:p.bright,night?.07f:.08f));
            float scale=Math.max(w,h);
            for(int i=0;i<3;i++){
                float x=(i==1?.98f:.02f)*w+(float)Math.sin(t*.35f+1.9*i)*w*.09f;
                float y=(.20f+.30f*i)*h+(float)Math.cos(t*.29f+1.5*i)*h*.06f;
                int color=i==1?p.mid:p.bright;
                paint.setShader(new RadialGradient(x,y,scale*(i==1?.40f:.46f),Palette.alpha(color,night?48:54),Palette.alpha(color,0),Shader.TileMode.CLAMP));
                canvas.drawRect(0,0,w,h,paint);
            }
            paint.setShader(null);
            if(animate)postInvalidateDelayed(42);
        }
        @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)invalidate();}
    }
}
