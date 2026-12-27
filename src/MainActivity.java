package app.isol.dump;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.view.animation.Interpolator;
import android.widget.*;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.*;
import android.view.inputmethod.InputMethodManager;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static app.isol.dump.Art.*;
import static app.isol.dump.Parser.*;
import app.isol.dump.Records.Item;

public class MainActivity extends Activity {
    static final int MATCH=-1, WRAP=-2, WHITE=0xffffffff;
    static final String[] tabs={"홈","인박스","보관함","캘린더"};
    static final Interpolator ease=new PathInterpolator(.2f,.85f,.22f,1);
    static final Interpolator spring=Impact::spring;
    final DateTimeFormatter dateFmt=DateTimeFormatter.ofPattern("M월 d일 EEEE",Locale.KOREAN);
    Records db;
    FrameLayout root,nav;
    LinearLayout body,screen;
    ScrollView scroll;
    View indicator;
    LocalDate selected=LocalDate.now(), today=LocalDate.now();
    int tab,renderGeneration;
    String draft="";
    EditText activeInput;
    TextView quickPrompt;
    View undoBar;
    final List<MotionSheet> dialogs=new ArrayList<>();
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    LinearLayout.LayoutParams flex(){return new LinearLayout.LayoutParams(0,WRAP,1);}
    LinearLayout box(boolean horizontal){
        LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);
        l.setGravity(horizontal?Gravity.CENTER_VERTICAL:Gravity.CENTER_HORIZONTAL);return l;
    }
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable round(int color,float r){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;
    }
    Typeface bodyFont,labelFont;
    Typeface smallFont(int weight){
        Typeface face=new Typeface.Builder(getAssets(),"PretendardVariable.ttf")
            .setFontVariationSettings("'wght' "+weight).setWeight(weight).build();
        return face!=null?face:Typeface.create(weight>=600?"sans-serif-medium":"sans-serif",Typeface.NORMAL);
    }
    TextView text(String s,float size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(size<20)t.setTypeface(bold?labelFont:bodyFont);
        else t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setLetterSpacing(size<20?-.012f:-.025f);t.setIncludeFontPadding(false);t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    void gap(LinearLayout l,int n){l.addView(new Space(this),lp(MATCH,dp(n)));}
    void line(LinearLayout l){View v=new View(this);v.setBackgroundColor(LINE);l.addView(v,lp(MATCH,Math.max(1,dp(.6f))));}
    void tap(View v,Runnable action){
        v.setOnClickListener(a->action.run());
        v.setOnTouchListener((a,e)->{
            int k=e.getActionMasked();
            if(k==0||k==1||k==3){
                float f=k==0?.952f:1f;
                a.animate().scaleX(f).scaleY(k==0?.922f:1f).setStartDelay(0).setDuration(k==0?84:390).setInterpolator(k==0?ease:spring).start();
            }
            return false;
        });
    }
    View icon(String name,int color,int n,Runnable action){
        FrameLayout hold=new FrameLayout(this);hold.setContentDescription(name);
        hold.addView(new Symbol(this,name,color),new FrameLayout.LayoutParams(dp(n),dp(n),Gravity.CENTER));
        tap(hold,action);return hold;
    }
    TextView action(String label,int color,Runnable run){
        TextView t=text(label,16,color,true);t.setGravity(Gravity.CENTER);pad(t,10,11);t.setMinHeight(dp(48));tap(t,run);return t;
    }
    int INK=0xff10172a,MUTED=0xff505e77,BLUE=0xff104ecd,PALE=0x994f96ff,LINE=0x26466099;
    int FILL=0xff154fe7,FIELD=0xbfffffff;
    boolean dark;
    int theme;
    boolean night(int mode){
        return mode==2||(mode==0&&(getResources().getConfiguration().uiMode&48)==32);
    }
    void palette(){
        theme=getPreferences(0).getInt("appearance",0);
        dark=night(theme);
        if(dark){
            setTheme(android.R.style.Theme_Material_NoActionBar);
            INK=0xfff6f8ff;MUTED=0xffbfcae1;BLUE=0xff92caff;PALE=0x524f83d5;
            FILL=0xff225ad2;FIELD=0x753b4d69;LINE=0x38bfdaff;
        }else PALE=0x9dcfe4ff;
    }
    public void onConfigurationChanged(android.content.res.Configuration c){
        super.onConfigurationChanged(c);
        if(theme==0&&dark!=night(0))recreate();
    }
    void appearance(){
        LinearLayout l=box(false);
        LinearLayout top=box(true);top.addView(text("화면 모드",22,INK,true),flex());
        l.addView(top,lp(MATCH,WRAP));gap(l,10);
        Dialog d=sheet(l);
        top.addView(icon("닫기",MUTED,23,d::dismiss),lp(dp(44),dp(44)));
        String[] options={"기기 설정 따르기","라이트 모드","다크 모드"};
        for(int i=0;i<options.length;i++){
            int k=i;
            LinearLayout row=box(true);pad(row,16,13);
            row.addView(text(options[i],17,theme==i?BLUE:INK,theme==i),flex());
            if(i==theme){
                row.setBackground(round(PALE,19));
                row.addView(new Symbol(this,"완료",BLUE),lp(dp(23),dp(23)));
            }
            tap(row,()->{
                if(k==theme){d.dismiss();return;}
                getPreferences(0).edit().putInt("appearance",k).apply();
                d.setOnDismissListener(ignored->{if(!isFinishing()&&!isDestroyed())recreate();});
                d.dismiss();
            });
            l.addView(row,lp(MATCH,dp(54)));gap(l,4);
        }
    }
    GradientDrawable lens(int r,boolean panel){
        int[] shades=dark?(panel?new int[]{0xe2263552,0xce121c32,0xea1c2d46}:new int[]{0x9f3e506f,0x65182640,0x98334769})
            :(panel?new int[]{0xedffffff,0xd4e6f1ff,0xeaffffff}:new int[]{0xdaffffff,0x65ffffff,0xb3f8ffff});
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,shades);
        g.setCornerRadius(dp(r));g.setStroke(Math.max(1,dp(.8f)),dark?0x57cedfff:0xeaffffff);
        return g;
    }
    void glass(View v,int r){
        v.setBackground(lens(r,false));v.setElevation(dp(5));
        if(android.os.Build.VERSION.SDK_INT>=28){
            v.setOutlineAmbientShadowColor(dark?0xff010817:0xff6683ba);
            v.setOutlineSpotShadowColor(dark?0xff020512:0xff80a1d4);
        }
    }
    int sheets;
    void blur(boolean open){
        sheets=Math.max(0,sheets+(open?1:-1));
        if(android.os.Build.VERSION.SDK_INT>=31){
            root.setRenderEffect(sheets>0?RenderEffect.createBlurEffect(dp(9),dp(9),Shader.TileMode.CLAMP):null);
        }
    }
    void enter(View v,float y){
        v.animate().cancel();v.setAlpha(0);v.setTranslationY(dp(y));
        boolean notice=v==undoBar;
        v.setScaleX(notice?.82f:.989f);v.setScaleY(notice?.69f:1);
        v.animate().alpha(1).translationY(0).scaleX(1).scaleY(1).setStartDelay(0)
            .setDuration(notice?465:395).setInterpolator(spring).start();
    }
    android.animation.ValueAnimator glide;
    public void onCreate(Bundle state){
        palette();super.onCreate(state);
        bodyFont=smallFont(460);labelFont=smallFont(625);
        db=new Records(this);
        draft=getPreferences(0).getString("draft","");
        if(state!=null){tab=state.getInt("tab");selected=LocalDate.parse(state.getString("selected"));draft=state.getString("draft","");}
        Window win=getWindow();
        win.setStatusBarColor(Color.TRANSPARENT);win.setNavigationBarColor(Color.TRANSPARENT);
        win.getDecorView().setSystemUiVisibility((dark?0:0x2010)|0x400|0x100|0x200);
        root=new FrameLayout(this);
        root.setBackground(new Atmosphere(dark));
        setContentView(root);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        });
        screen=box(false);root.addView(screen,new FrameLayout.LayoutParams(MATCH,MATCH,Gravity.CENTER_HORIZONTAL));
        root.addOnLayoutChangeListener((v,l,t,r,b,a,c,d,e)->{
            int w=Math.min(dp(620),r-l-v.getPaddingLeft()-v.getPaddingRight());
            if(w>0&&screen.getLayoutParams().width!=w){screen.getLayoutParams().width=w;screen.post(screen::requestLayout);}
        });
        screen.setClipChildren(false);pad(screen,16,7);
        LinearLayout header=box(true);pad(header,3,1);
        TextView logo=text("Dump",34,BLUE,true);logo.setTypeface(Typeface.create("sans-serif-black",0));logo.setLetterSpacing(-.052f);
        header.addView(logo);Symbol star=new Symbol(this,"별",BLUE);star.setTranslationY(-dp(12));header.addView(star,lp(dp(15),dp(15)));
        header.addView(new Space(this),flex());
        header.addView(icon("알림 설정",INK,24,this::defaults),lp(dp(46),dp(48)));
        header.addView(icon("화면 모드",INK,24,this::appearance),lp(dp(48),dp(48)));header.addView(icon("검색",INK,26,this::search),lp(dp(48),dp(48)));
        screen.addView(header,lp(MATCH,WRAP));
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        body=box(false);scroll.addView(body,new ScrollView.LayoutParams(MATCH,WRAP));
        screen.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
        gap(screen,8);
        LinearLayout quick=box(true);glass(quick,30);pad(quick,5,3);
        TextView prompt=quickPrompt=text("",17,MUTED,true);pad(prompt,16,8);
        prompt.setSingleLine();prompt.setEllipsize(TextUtils.TruncateAt.END);refreshPrompt();
        quick.addView(prompt,flex());View div=new View(this);div.setBackgroundColor(LINE);quick.addView(div,lp(dp(1),dp(23)));
        quick.addView(icon("마이크",BLUE,26,this::voice),lp(dp(53),dp(48)));
        tap(quick,()->edit(null,draft));screen.addView(quick,lp(MATCH,WRAP));gap(screen,12);
        nav=new FrameLayout(this);glass(nav,33);pad(nav,5,5);screen.addView(nav,lp(MATCH,dp(67)));
        nav.addOnLayoutChangeListener((v,l,t,r,b,a,c,d,e)->{if(r-l!=d-a)moveTab(false);});
        indicator=new View(this);GradientDrawable pill=round(PALE,30);pill.setStroke(dp(1),dark?0x7292caff:0xcaffffff);indicator.setBackground(pill);nav.addView(indicator,new FrameLayout.LayoutParams(1,MATCH));
        drawTabs();render(false);
        if(state==null&&Alerts.OPEN.equals(getIntent().getAction()))openReminder(getIntent());
        else if(state==null&&Intent.ACTION_SEND.equals(getIntent().getAction())){
            String shared=getIntent().getStringExtra(Intent.EXTRA_TEXT);
            if(shared!=null)root.post(()->edit(null,appendDraft(shared)));
        }else if(state!=null&&state.getBoolean("editing"))root.post(()->edit(null,draft));
    }
    void slideLens(View pill,int target,int limit){
        android.animation.ValueAnimator last=(android.animation.ValueAnimator)pill.getTag();
        if(last!=null)last.cancel();
        float from=pill.getTranslationX();
        android.animation.ValueAnimator motion=android.animation.ValueAnimator.ofFloat(0,1);
        pill.setTag(motion);
        motion.setDuration(430);motion.setInterpolator(new android.view.animation.LinearInterpolator());
        motion.addUpdateListener(v->{
            float t=v.getAnimatedFraction(),wave=Impact.stretch(t);
            float x=from+(target-from)*Impact.spring(t);
            pill.setTranslationX(Math.max(0,Math.min(limit,x)));
            pill.setScaleX(1+.26f*wave);pill.setScaleY(1-.14f*wave);
        });
        motion.start();
    }
    void moveTab(boolean animate){
        int span=(nav.getWidth()-dp(10))/4;
        if(span<1)return;
        if(indicator.getLayoutParams().width!=span){indicator.getLayoutParams().width=span;indicator.requestLayout();}
        if(glide!=null)glide.cancel();
        float from=indicator.getTranslationX(),target=tab*span;
        if(!animate){indicator.setTranslationX(target);indicator.setScaleX(1);indicator.setScaleY(1);return;}
        glide=android.animation.ValueAnimator.ofFloat(0,1);
        glide.setDuration(510);glide.setInterpolator(new android.view.animation.LinearInterpolator());
        glide.addUpdateListener(a->{
            float t=(float)a.getAnimatedValue();
            float p=spring.getInterpolation(t);
            float stretch=Impact.stretch(t);
            indicator.setTranslationX(Math.max(0,Math.min(3*span,from+(target-from)*p)));
            indicator.setScaleX(t==1?1:1+.39f*stretch);
            indicator.setScaleY(t==1?1:1-.18f*stretch);
        });glide.start();
    }
    void drawTabs(){
        if(nav.getChildCount()>1)nav.removeViewAt(1);
        LinearLayout l=box(true);nav.addView(l,new FrameLayout.LayoutParams(MATCH,MATCH));
        for(int i=0;i<4;i++){
            final int k=i;int color=i==tab?BLUE:MUTED;
            LinearLayout item=box(false);item.setGravity(Gravity.CENTER);
            item.addView(new Symbol(this,tabs[i],color),lp(dp(24),dp(24)));
            gap(item,3);item.addView(text(tabs[i],12,color,i==tab),lp(WRAP,WRAP));
            item.setSelected(i==tab);
            tap(item,()->{if(tab==k){scroll.smoothScrollTo(0,0);return;}tab=k;drawTabs();moveTab(true);render(true);});
            l.addView(item,new LinearLayout.LayoutParams(0,MATCH,1));
        }
    }
    protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);state.putInt("tab",tab);state.putString("selected",selected.toString());
        state.putString("draft",activeInput==null?draft:activeInput.getText().toString());state.putBoolean("editing",activeInput!=null);
    }
    AlertSheet alertSheet;
    void defaults(){
        alertSheet=new AlertSheet(this,null,"",value->{
            Alerts.prefs(this).edit().putString("defaults",value).apply();
            for(Item i:db.read("rule='' AND time<>'' AND type IN (1,2)","id")){
                i.fire=Alerts.next(this,i,System.currentTimeMillis());
                if(!new Reminder(value).enabled){i.later=0;Alerts.clear(this,i.id);}
                db.times(i);
            }
            Alerts.arm(db);
            if(new Reminder(value).enabled)askNotifications();
            toast("기본 알림 설정을 저장했어요.");
        });
    }
    void askNotifications(){
        if(Alerts.allowed(this))return;
        if(android.os.Build.VERSION.SDK_INT>=33&&(!Alerts.prefs(this).getBoolean("asked",false)||shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS"))){
            Alerts.prefs(this).edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},42);
        }else toast("상단 종 모양에서 알림을 허용해 주세요.");
    }
    void afterSave(Item i){
        if(i.fire<=0)return;
        if(!Alerts.allowed(this))askNotifications();
        else if(!Alerts.exact(this))toast("정확한 알림은 상단 종 모양에서 허용해 주세요.");
        else if(getSystemService(NotificationManager.class).getNotificationChannel(Alerts.channel(this,Alerts.rule(this,i.rule))).getImportance()==NotificationManager.IMPORTANCE_NONE)
            toast("기기 알림 카테고리가 꺼져 있어요.");
    }
    public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==42){
            Alerts.refresh(db,false);
            if(alertSheet!=null)alertSheet.status();
            if(!Alerts.allowed(this))toast("알림이 꺼져 있어요. 상단 종 모양에서 변경할 수 있어요.");
            else if(!Alerts.exact(this))toast("정확한 알림은 상단 종 모양에서 허용해 주세요.");
        }
    }
    void openReminder(Intent intent){
        long id=intent.getLongExtra("note",0);
        if(id==0)return;
        root.post(()->{
            if(isFinishing()||isDestroyed())return;
            Item i=db.find(id);
            if(i!=null)edit(i,"");
        });
    }
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        if(Alerts.OPEN.equals(intent.getAction()))openReminder(intent);
    }
    protected void onResume(){
        super.onResume();
        Alerts.refresh(db,false);
        if(alertSheet!=null)alertSheet.status();
        if(!today.equals(LocalDate.now()))today=LocalDate.now();
        if(dialogs.isEmpty())render(false);
    }
    protected void onStop(){
        if(activeInput!=null)remember(activeInput.getText().toString());
        super.onStop();
    }
    protected void onDestroy(){
        for(MotionSheet d:new ArrayList<>(dialogs))d.closeNow();
        db.close();super.onDestroy();
    }
    void refreshPrompt(){
        quickPrompt.setText(draft.isEmpty()?"빠른 기록":"이어서 쓰기  ·  "+draft);
        quickPrompt.setTextColor(draft.isEmpty()?MUTED:BLUE);
    }
    void remember(String s){
        draft=s.trim().isEmpty()||s.equals("일정 ")?"":s;
        getPreferences(0).edit().putString("draft",draft).apply();
        refreshPrompt();
    }
    void finishDraft(){
        activeInput=null;
        remember("");
    }
    void render(boolean animate){
        renderGeneration++;body.removeAllViews();gap(body,16);
        if(tab==0)home();
        else if(tab==3)calendar();
        else{
            List<Item> items=db.read("saved=?", "id DESC",tab==1?"0":"1");
            heading(tabs[tab],items.isEmpty()?"":items.size()+"개");
            if(items.isEmpty())empty(body,tab==1?"빠른 기록에 떠오른 생각을 남겨보세요.":"보관한 기록이 여기에 모여요.");
            for(Item i:items)row(body,i,true,null);
        }
        gap(body,26);if(animate){scroll.scrollTo(0,0);enter(body,10);}
    }
    void heading(String title,String sub){
        LinearLayout h=box(true);pad(h,4,2);h.addView(text(title,33,INK,true));
        if(!sub.isEmpty()){TextView t=text(sub,16,MUTED,false);pad(t,14,1);h.addView(t);}
        body.addView(h,lp(MATCH,WRAP));gap(body,18);
    }
    void empty(LinearLayout l,String s){
        TextView hint=text(s,15,MUTED,false);hint.setTag("empty:"+s);pad(hint,6,16);l.addView(hint,lp(MATCH,WRAP));
    }
    void section(String title,String sub){
        gap(body,20);LinearLayout h=box(true);pad(h,4,2);h.addView(text(title,21,INK,true),flex());
        h.setTag("section:"+title);h.addView(text(sub,16,BLUE,true));body.addView(h,lp(MATCH,WRAP));gap(body,4);
    }
    List<Item> onDay(LocalDate day){return db.read("saved=0 AND day=?","time ASC,id DESC",day.toString());}
    void home(){
        heading("오늘",today.format(dateFmt));
        List<Item> items=onDay(today);
        List<Item> events=new ArrayList<>();long sum=0;int count=0;
        String now=LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT));
        Item next=null;
        for(Item i:items){
            if(i.type==EVENT){events.add(i);if(next==null&&i.time.compareTo(now)>=0)next=i;}
            if(i.type==COST){sum+=i.cost;count++;}
        }
        if(next==null&&!events.isEmpty())next=events.get(events.size()-1);
        Item focus=next;
        FrameLayout card=new FrameLayout(this);card.addView(new Waves(this,dark),new FrameLayout.LayoutParams(MATCH,MATCH));
        LinearLayout info=box(false);info.setGravity(Gravity.CENTER_VERTICAL);pad(info,21,17);
        info.addView(text(focus==null?"오늘 일정":focus.time.isEmpty()?"하루 종일":focus.time,focus==null||focus.time.isEmpty()?28:47,WHITE,true));
        gap(info,5);TextView caption=text(focus==null?"＋  새 일정 추가":focus.title,focus==null?18:23,WHITE,true);
        caption.setMaxLines(2);caption.setEllipsize(TextUtils.TruncateAt.END);info.addView(caption,lp(MATCH,WRAP));
        info.setMinimumHeight(dp(156));card.addView(info,new FrameLayout.LayoutParams(MATCH,WRAP));
        card.setTag(focus==null?0L:focus.id);
        tap(card,()->edit(focus,focus==null?(draft.isEmpty()?"일정 ":draft):""));body.addView(card,lp(MATCH,WRAP));
        for(Item e:events)if(e!=focus)row(body,e,false,null);
        for(int k:new int[]{TASK,COST,NOTE}){
            boolean any=false;
            for(Item i:items)if(i.type==k){
                if(!any)section(labels[k],k==COST&&count>1?"합계 "+won(sum):"");
                any=true;row(body,i,false,null);
            }
            if(!any&&k!=NOTE){section(labels[k],"");empty(body,k==TASK?"완료할 일이 없어요.":"오늘 기록한 지출이 없어요.");line(body);}
        }
    }
    void row(LinearLayout parent,Item i,boolean detail,Dialog dialog){
        LinearLayout l=box(true);l.setMinimumHeight(dp(62));pad(l,1,8);
        if(i.type==TASK){
            FrameLayout check=new FrameLayout(this);check.setContentDescription(i.done?"완료 취소":"할 일 완료");
            FrameLayout dot=new FrameLayout(this);GradientDrawable d=round(i.done?FILL:0,14);d.setStroke(dp(2),BLUE);dot.setBackground(d);
            if(i.done)dot.addView(new Symbol(this,"완료",WHITE));
            check.addView(dot,new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));
            tap(check,()->{
                i.done=!i.done;db.write(i);check.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                dot.removeAllViews();d.setColor(i.done?FILL:0);
                if(i.done)dot.addView(new Symbol(this,"완료",WHITE));
                dot.setScaleX(.54f);dot.setScaleY(.65f);
                dot.animate().scaleX(1).scaleY(1).setDuration(360).setInterpolator(spring).withEndAction(()->{
                    if(dialog!=null)dialog.dismiss();render(false);
                }).start();
            });
            l.addView(check,lp(dp(44),dp(46)));
        }else{
            FrameLayout badge=new FrameLayout(this);badge.setBackground(round(PALE,12));
            badge.addView(new Symbol(this,i.type==EVENT?"캘린더":labels[i.type],BLUE),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));
            LinearLayout.LayoutParams p=lp(dp(36),dp(36));p.setMargins(dp(4),0,dp(4),0);l.addView(badge,p);
        }
        LinearLayout center=box(false);pad(center,9,3);TextView title=text(i.title,17,i.done?MUTED:INK,true);
        title.setMaxLines(3);title.setEllipsize(TextUtils.TruncateAt.END);if(i.done)title.setPaintFlags(title.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);
        center.addView(title,lp(MATCH,WRAP));if(detail){gap(center,4);center.addView(text(i.subtitle()+(i.saved?"  ·  보관됨":""),13,MUTED,false),lp(MATCH,WRAP));}
        l.addView(center,flex());
        if(!detail){TextView value=text(i.type==COST?won(i.cost):i.time,16,BLUE,true);value.setMaxWidth(dp(160));l.addView(value);}
        l.setTag(i.id);
        tap(l,()->{if(dialog!=null)dialog.dismiss();edit(i,"");});
        parent.addView(l,lp(MATCH,WRAP));line(parent);
    }
    void calendar(){
        LinearLayout bar=box(true),agenda=box(false);
        bar.addView(text(selected.getYear()+"년 "+selected.getMonthValue()+"월",24,INK,true),flex());
        LocalDate first=selected.withDayOfMonth(1);Set<LocalDate> days=new HashSet<>();
        for(Item i:db.read("saved=0 AND day>=? AND day<?","day",first.toString(),first.plusMonths(1).toString()))days.add(i.day);
        DayGrid grid=new DayGrid(this,selected,false,days,day->{
            selected=day;showAgenda(agenda,true);
        });
        bar.addView(action("오늘",BLUE,()->{
            if(YearMonth.from(today).equals(YearMonth.from(selected)))grid.select(today);
            else{selected=today;render(true);}
        }));
        for(int step:new int[]{-1,1})bar.addView(icon(step<0?"이전":"다음",INK,22,()->{
            selected=selected.plusMonths(step);render(true);
        }),lp(dp(44),dp(48)));
        body.addView(bar,lp(MATCH,WRAP));gap(body,12);
        body.addView(grid,lp(MATCH,WRAP));gap(body,20);
        body.addView(agenda,lp(MATCH,WRAP));showAgenda(agenda,false);
    }
    void showAgenda(LinearLayout agenda,boolean animate){
        agenda.removeAllViews();
        TextView heading=text(selected.format(dateFmt),21,INK,true);pad(heading,4,2);
        agenda.addView(heading,lp(MATCH,WRAP));gap(agenda,4);
        List<Item> items=onDay(selected);
        if(items.isEmpty())empty(agenda,"이 날짜에 기록을 추가해보세요.");
        for(Item i:items)row(agenda,i,false,null);
        if(animate&&android.animation.ValueAnimator.areAnimatorsEnabled())enter(agenda,5);
    }
    MotionSheet sheet(LinearLayout content){
        MotionSheet d=new MotionSheet(this,content);
        d.show();
        return d;
    }
    void afterRemoval(Dialog owner,long id,String message,Runnable restore){
        // Reveal the list before contracting a row, so the editor cannot obscure it.
        owner.setOnDismissListener(ignored->{
            if(isFinishing()||isDestroyed())return;
            RecordMotion.refresh(this,id,true);
            offerUndo(message,id,restore);
        });
        owner.dismiss();
    }
    void offerUndo(String message,long id,Runnable restore){
        if(undoBar!=null)root.removeView(undoBar);
        LinearLayout bar=box(true);undoBar=bar;
        bar.setBackground(round(dark?0xffe0eeff:0xff142139,23));bar.setElevation(dp(12));
        bar.setPadding(dp(16),dp(2),dp(6),dp(2));
        TextView note=text(message,15,dark?0xff142139:WHITE,true);
        note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        bar.addView(note,flex());
        bar.addView(action("실행 취소",dark?0xff084dc4:0xffa6d4ff,()->{
            if(undoBar!=bar)return;
            undoBar=null;restore.run();
            bar.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            bar.animate().cancel();
            bar.animate().alpha(0).scaleX(.79f).scaleY(.53f).translationY(-dp(14))
                .setDuration(190).setInterpolator(new PathInterpolator(.48f,.03f,.71f,.53f))
                .withEndAction(()->root.removeView(bar)).start();
            RecordMotion.refresh(this,id,false);
        }));
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(screen.getWidth()-dp(32),WRAP,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        p.bottomMargin=dp(153);
        root.addView(bar,p);enter(bar,26);
        bar.announceForAccessibility(message+" 실행 취소");
        bar.postDelayed(()->{
            if(undoBar!=bar)return;
            bar.animate().alpha(0).scaleX(.93f).scaleY(.83f).translationY(dp(14)).setDuration(195).setInterpolator(ease).withEndAction(()->{
                root.removeView(bar);if(undoBar==bar)undoBar=null;
            }).start();
        },6000);
    }
    EditText field(String hint,String initial){
        EditText e=new EditText(this);e.setTypeface(bodyFont);e.setLetterSpacing(-.012f);e.setTextSize(17);e.setTextColor(INK);e.setHintTextColor(MUTED);
        e.setBackground(round(FIELD,16));e.setHint(hint);e.setText(initial);pad(e,14,13);e.setSelection(initial.length());return e;
    }
    void keyboard(EditText e){
        // Wait for the dialog's first focused frame instead of racing the window manager.
        e.post(()->{
            if(!e.isAttachedToWindow())return;
            Runnable focus=()->{
                if(!e.isAttachedToWindow()||!e.requestFocus())return;
                e.post(()->{
                    if(e.isFocused()&&e.hasWindowFocus())
                        getSystemService(InputMethodManager.class).showSoftInput(e,InputMethodManager.SHOW_IMPLICIT);
                });
            };
            if(e.hasWindowFocus()){focus.run();return;}
            e.getViewTreeObserver().addOnWindowFocusChangeListener(new ViewTreeObserver.OnWindowFocusChangeListener(){
                public void onWindowFocusChanged(boolean hasFocus){
                    if(!hasFocus)return;
                    e.getViewTreeObserver().removeOnWindowFocusChangeListener(this);focus.run();
                }
            });
        });
    }
    void watch(EditText e,Runnable fn){
        e.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){fn.run();}
        });
    }
    void search(){
        LinearLayout l=box(false);LinearLayout bar=box(true);
        EditText q=field("전체 기록 검색","");q.setSingleLine();bar.addView(q,flex());l.addView(bar,lp(MATCH,WRAP));
        LinearLayout results=box(false);l.addView(results,lp(MATCH,WRAP));l.setMinimumHeight((int)(root.getHeight()*.64));
        Dialog d=sheet(l);bar.addView(action("닫기",BLUE,d::dismiss));
        Runnable find=()->{
            String term=q.getText().toString().trim().toLowerCase(Locale.ROOT);results.removeAllViews();
            if(term.isEmpty()){empty(results,"보관함까지 제목, 날짜, 금액으로 검색해요.");return;}
            for(Item i:db.read(null,"id DESC")){
                String data=(i.title+" "+i.subtitle()+" "+i.day+" "+(i.cost>0?i.cost:"")).toLowerCase(Locale.ROOT);
                if(data.contains(term))row(results,i,true,d);
            }
            if(results.getChildCount()==0)empty(results,"검색 결과가 없어요.");
        };
        Runnable reveal=()->{
            if(!d.isShowing())return;
            results.animate().cancel();results.setAlpha(.65f);results.setTranslationY(dp(5));
            results.animate().alpha(1).translationY(0).setDuration(310).setInterpolator(spring).start();
        };
        watch(q,()->{find.run();q.removeCallbacks(reveal);q.postDelayed(reveal,90);});find.run();keyboard(q);
    }
    void returnToSheet(View previous){
        previous.animate().cancel();
        previous.setTranslationY(dp(12));previous.setAlpha(.3f);
        previous.animate().alpha(1).translationY(0).setInterpolator(spring).setDuration(345).start();
    }
    void review(Pair pair,Item old,LocalDate date,Dialog parent,String rule){
        LinearLayout list=box(false),bar=box(true);
        bar.addView(text("일정 2개 확인",22,INK,true),flex());
        list.addView(bar,lp(MATCH,WRAP));
        empty(list,date.format(dateFmt)+"  ·  "+(old==null?"저장 전 시간을 확인하세요.":"기존 기록을 두 일정으로 나눠요."));
        Dialog d=sheet(list);
        View previous=parent.getWindow().getDecorView();
        previous.setAlpha(0f);
        d.setOnDismissListener(ignored->{
            if(parent.isShowing())returnToSheet(previous);
        });
        bar.addView(icon("닫기",MUTED,23,d::dismiss),lp(dp(44),dp(44)));
        EditText[] names=new EditText[2];
        String[] times=pair.times.clone();
        boolean[] ready={!pair.ambiguous[0],!pair.ambiguous[1]};
        for(int i=0;i<2;i++){
            int n=i;
            LinearLayout card=box(false);card.setBackground(round(FIELD,21));pad(card,10,7);
            names[i]=field("일정 이름",pair.titles[i]);names[i].setSingleLine(true);
            names[i].setBackgroundColor(0);pad(names[i],8,8);
            card.addView(names[i],lp(MATCH,WRAP));
            LinearLayout row=box(true);
            TextView clock=action(times[i],BLUE,()->{});
            row.addView(clock,flex());
            TextView[] period=new TextView[2];
            Runnable sync=()->{
                LocalTime t=LocalTime.parse(times[n]);
                clock.setText(ready[n]?times[n]:t.format(DateTimeFormatter.ofPattern("h시"+(t.getMinute()==0?"":" mm분"),Locale.KOREAN)));
                for(int k=0;k<2;k++){
                    boolean selected=ready[n]&&t.getHour()/12==k;
                    period[k].setTextColor(selected?WHITE:MUTED);
                    period[k].setBackground(round(selected?FILL:0,21));
                }
            };
            for(int j=0;j<2;j++){
                int half=j;
                period[j]=action(j==0?"오전":"오후",MUTED,()->{
                    LocalTime t=LocalTime.parse(times[n]);
                    times[n]=t.withHour(t.getHour()%12+half*12).toString();
                    ready[n]=true;sync.run();
                    period[half].setScaleX(.88f);period[half].setScaleY(.8f);
                    period[half].animate().scaleX(1).scaleY(1).setDuration(360).setInterpolator(spring).start();
                });
                row.addView(period[j],lp(dp(70),dp(46)));
            }
            tap(clock,()->{
                LocalTime t=LocalTime.parse(times[n]);
                GlassPrompt.time(this,t,value->{
                    times[n]=value.toString();ready[n]=true;sync.run();
                });
            });
            sync.run();card.addView(row,lp(MATCH,WRAP));list.addView(card,lp(MATCH,WRAP));gap(list,10);
        }
        if(!ready[0]||!ready[1])empty(list,"시간마다 오전 또는 오후를 골라주세요.");
        TextView confirm=action("일정 2개 저장",WHITE,()->{
            Item[] rows={new Item(),new Item()};
            for(int i=0;i<2;i++){
                if(!ready[i]){toast((i+1)+"번째 일정의 오전·오후를 선택해주세요.");return;}
                Item row=rows[i];row.day=date;row.type=EVENT;row.time=times[i];
                row.title=names[i].getText().toString().trim();
                if(row.title.isEmpty()){names[i].setError("일정 이름을 입력하세요.");return;}
                row.saved=old!=null&&old.saved;row.rule=rule;
            }
            if(old!=null)rows[0].id=old.id;
            db.savePair(rows[0],rows[1]);if(tab==3)selected=date;
            if(old==null)finishDraft();d.dismiss();parent.dismiss();render(true);toast("일정 2개를 저장했어요.");afterSave(rows[0].fire>0?rows[0]:rows[1]);
        });
        confirm.setBackground(round(FILL,26));list.addView(confirm,lp(MATCH,dp(52)));
    }
    void edit(Item old,String start){
        boolean fresh=old==null;
        LocalDate base=tab==3?selected:today;
        Item item=fresh?new Item():old;
        LinearLayout panel=box(false),top=box(true),choice=box(true),when=box(true);
        top.addView(text(fresh?"빠른 기록":"기록 편집",23,INK,true),flex());panel.addView(top,lp(MATCH,WRAP));gap(panel,12);
        EditText input=field("내일 오후 3시 팀플 회의",fresh?start:item.title);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMinLines(2);input.setMaxLines(6);input.setGravity(Gravity.TOP);input.setSelection(input.length());
        panel.addView(input,lp(MATCH,WRAP));gap(panel,12);
        FrameLayout segments=new FrameLayout(this);
        segments.setBackground(round(dark?0x7708162a:0x80cedeef,23));
        pad(segments,3,3);
        View selectedChip=new View(this);
        selectedChip.setBackground(round(FILL,20));
        segments.addView(selectedChip,new FrameLayout.LayoutParams(1,MATCH));
        segments.addView(choice,new FrameLayout.LayoutParams(MATCH,WRAP));
        panel.addView(segments,lp(MATCH,WRAP));gap(panel,9);
        panel.addView(when,lp(MATCH,WRAP));
        LinearLayout alarm=box(true);alarm.setBackground(round(FIELD,18));pad(alarm,13,4);
        alarm.addView(new Symbol(this,"알림 설정",BLUE),lp(dp(20),dp(20)));
        TextView alarmLabel=text("알림",15,INK,true);pad(alarmLabel,8,6);alarm.addView(alarmLabel);
        TextView alarmSummary=text("",14,BLUE,true);alarmSummary.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);pad(alarmSummary,4,6);
        alarm.addView(alarmSummary,flex());
        alarm.addView(new Symbol(this,"다음",MUTED),lp(dp(16),dp(16)));alarm.setMinimumHeight(dp(48));
        panel.addView(alarm,lp(MATCH,WRAP));
        EditText price=field("금액 (원)",item.cost==0?"":""+item.cost);price.setInputType(InputType.TYPE_CLASS_NUMBER);
        panel.addView(price,lp(MATCH,WRAP));gap(panel,9);
        TextView preview=text("",14,MUTED,false);pad(preview,3,6);preview.setMaxLines(3);preview.setEllipsize(TextUtils.TruncateAt.END);
        panel.addView(preview,lp(MATCH,WRAP));gap(panel,8);
        Dialog dialog=sheet(panel);
        if(fresh)activeInput=input;
        dialog.setOnDismissListener(d->{
            if(activeInput==input){
                activeInput=null;
                if(!isDestroyed())remember(input.getText().toString());
            }
        });
        top.addView(icon("닫기",MUTED,24,dialog::dismiss),lp(dp(44),dp(44)));
        TextView split=action("일정 2개로 나누기",BLUE,()->{});
        split.setBackground(round(PALE,23));
        panel.addView(split,lp(MATCH,WRAP));
        TextView save=action("저장",WHITE,()->{});
        class Editor {
            int type=item.type;
            LocalDate date=fresh?base:item.day;
            String clock=item.time,rule=item.rule;
            void settings(){
                if(clock.isEmpty()&&proposal==null){
                    LocalTime t=LocalTime.now().plusHours(1);
                    GlassPrompt.time(MainActivity.this,t,value->{
                        clock=value.toString();manualTime=true;update();settings();
                    });
                    return;
                }
                alertSheet=new AlertSheet(MainActivity.this,dialog,rule,value->{rule=value;update();});
            }
            boolean fixed=!fresh,manualDay=!fresh,manualTime=!fresh,manualCost=!fresh,writing;
            Parser parsed;
            Pair proposal;
            TextView[] chips=new TextView[4];
            int highlighted=-1;
            void move(boolean animate){
                View chip=chips[type];
                if(chip.getWidth()==0)return;
                selectedChip.animate().cancel();
                if(selectedChip.getLayoutParams().width!=chip.getWidth()){
                    selectedChip.getLayoutParams().width=chip.getWidth();selectedChip.requestLayout();
                }
                if(animate&&highlighted>=0){
                    slideLens(selectedChip,chip.getLeft(),choice.getWidth()-chip.getWidth());
                }else{
                    selectedChip.setTranslationX(chip.getLeft());
                    selectedChip.setScaleX(1);selectedChip.setScaleY(1);
                }
                highlighted=type;
            }
            String title(){
                String raw=input.getText().toString().trim();
                if(!fresh||type!=parsed.type||type==NOTE&&!raw.startsWith("메모 "))return raw;
                return parsed.title;
            }
            void update(){
                parsed=new Parser(input.getText().toString(),base);
                if(!fixed)type=parsed.type;
                if(!manualDay)date=parsed.date;
                if(!manualTime)clock=parsed.time;
                if(!manualCost){writing=true;price.setText(parsed.cost>0?""+parsed.cost:"");writing=false;}
                for(int i=0;i<4;i++){
                    if(chips[i].isSelected()!=(i==type)){
                        TextView chip=chips[i];
                        chip.setSelected(i==type);
                        int target=i==type?WHITE:MUTED;
                        android.animation.ValueAnimator prior=(android.animation.ValueAnimator)chip.getTag();
                        if(prior!=null)prior.cancel();
                        if(highlighted<0)chip.setTextColor(target);
                        else{
                            android.animation.ValueAnimator change=android.animation.ValueAnimator.ofArgb(chip.getCurrentTextColor(),target);
                            change.addUpdateListener(a->chip.setTextColor((int)a.getAnimatedValue()));
                            chip.setTag(change);change.setDuration(160);change.start();
                        }
                    }
                }
                boolean changed=highlighted>=0&&highlighted!=type;
                if(highlighted!=type)move(true);
                if(changed){
                    View target=type==COST?price:type==EVENT||type==TASK?alarm:preview;
                    target.animate().cancel();target.setTranslationY(dp(7));target.setScaleY(.91f);
                    target.animate().translationY(0).scaleY(1).setDuration(365).setInterpolator(spring).start();
                }
                price.setVisibility(type==COST?View.VISIBLE:View.GONE);
                when.removeAllViews();
                TextView day=action(date.getYear()==today.getYear()?date.format(dateFmt):date.toString(),BLUE,()->{
                    GlassPrompt.date(MainActivity.this,date,value->{date=value;manualDay=true;update();});
                });
                when.addView(day,flex());
                proposal=type!=EVENT?null:parsed.pair!=null?parsed.pair:fresh?null:Parser.recover(clock,input.getText().toString().trim());
                split.setVisibility(!fresh&&proposal!=null?View.VISIBLE:View.GONE);
                alarm.setVisibility(type==EVENT||type==TASK?View.VISIBLE:View.GONE);
                Reminder config=Alerts.rule(MainActivity.this,rule);
                String status=clock.isEmpty()&&proposal==null?"시간 선택":config.summary();
                if(config.enabled&&(!clock.isEmpty()||proposal!=null)&&!Alerts.allowed(MainActivity.this))status="권한 필요 · "+status;
                alarmSummary.setText(status);
                if(proposal==null&&(type==EVENT||type==TASK)){
                    when.addView(action(clock.isEmpty()?"시간 추가":clock,BLUE,()->{
                        LocalTime time=clock.isEmpty()?LocalTime.now():LocalTime.parse(clock);
                        GlassPrompt.time(MainActivity.this,time,value->{clock=value.toString();manualTime=true;update();});
                    }));
                    if(!clock.isEmpty())when.addView(icon("닫기",MUTED,18,()->{clock="";manualTime=true;update();}),lp(dp(40),dp(44)));
                }
                save.setText(fresh&&proposal!=null?"일정 2개 확인":!fresh&&proposal!=null?"하나로 저장":"저장");
                if(proposal!=null){
                    preview.setText(proposal.titles[0]+"  ·  "+proposal.titles[1]);
                    return;
                }
                String summary=labels[type]+"  ·  "+title();
                if(!fresh){
                    String relative=date.equals(today)?"오늘":date.equals(today.plusDays(1))?"내일":date.toString().replace('-','.');
                    summary=labels[type]+"  ·  "+relative;
                    if(type==EVENT||type==TASK)summary+="  ·  "+(clock.isEmpty()?"시간 미지정":clock);
                    if(type==COST)summary+="  ·  "+won(amount(price.getText().toString()));
                }
                preview.setText(title().isEmpty()?"날짜와 금액을 적으면 자동으로 분류해요.":summary);
            }
            void save(){
                if(fresh&&proposal!=null){review(proposal,null,date,dialog,rule);return;}
                if(title().isEmpty()){input.setError("내용을 적어주세요.");return;}
                long cost=type==COST?amount(price.getText().toString()):0;
                if(type==COST&&cost==0){price.setError("1원 이상 금액을 입력하세요.");price.requestFocus();return;}
                item.rule=type==EVENT||type==TASK?rule:"";item.type=type;item.title=title();item.day=date;item.cost=cost;
                item.time=type==TASK||type==EVENT?clock:"";item.done=type==TASK&&item.done;
                db.write(item);if(tab==3)selected=date;
                if(fresh)finishDraft();
                dialog.setOnDismissListener(ignored->{
                    if(!isFinishing()&&!isDestroyed())RecordMotion.refresh(MainActivity.this,item.id,false);
                });
                dialog.dismiss();afterSave(item);
                if(!date.equals(today)||tab==2&&fresh)toast(date.format(dateFmt)+"에 저장했어요.");
            }
        }
        Editor ui=new Editor();tap(alarm,ui::settings);
        choice.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)ui.move(false);});
        for(int k=0;k<4;k++){
            int n=k;TextView chip=action(labels[k],MUTED,()->{ui.fixed=true;ui.type=n;ui.update();});
            pad(chip,1,6);chip.setMinHeight(dp(40));ui.chips[k]=chip;choice.addView(chip,flex());
        }
        watch(input,ui::update);watch(price,()->{if(!ui.writing){ui.manualCost=true;if(!fresh)ui.update();}});ui.update();
        tap(split,()->{if(ui.proposal!=null)review(ui.proposal,old,ui.date,dialog,ui.rule);});
        tap(save,ui::save);save.setBackground(round(FILL,25));gap(panel,6);panel.addView(save,lp(MATCH,dp(51)));
        if(!fresh){
            LinearLayout buttons=box(true);
            buttons.addView(action(item.saved?"보관 해제":"보관함으로",BLUE,()->{
                item.saved=!item.saved;db.write(item);
                afterRemoval(dialog,item.id,item.saved?"보관함으로 옮겼어요":"보관을 해제했어요",()->{
                    Item latest=db.find(item.id);
                    if(latest!=null){latest.saved=!item.saved;db.write(latest);}
                });
            }),flex());
            buttons.addView(action("삭제",dark?0xffff99a3:0xffb52038,()->GlassPrompt.delete(this,item,()->{
                db.remove(item);
                afterRemoval(dialog,item.id,"기록을 삭제했어요",()->db.write(item));
            })),flex());
            panel.addView(buttons,lp(MATCH,WRAP));
        }else keyboard(input);
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    String appendDraft(String s){return draft.isEmpty()||draft.equals(s)?s:draft+"\n"+s;}
    void voice(){
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ko-KR");i.putExtra(RecognizerIntent.EXTRA_PROMPT,"무엇을 기록할까요?");
        try{startActivityForResult(i,17);}catch(ActivityNotFoundException e){toast("음성 인식 앱이 없어 키보드로 입력합니다.");edit(null,draft);}
    }
    protected void onActivityResult(int code,int result,Intent i){
        super.onActivityResult(code,result,i);
        if(code==17&&result==RESULT_OK&&i!=null){
            ArrayList<String> data=i.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(data!=null&&!data.isEmpty())edit(null,appendDraft(data.get(0)));
        }
    }
}
