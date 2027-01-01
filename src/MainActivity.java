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
    FrameLayout root;
    GlassTabs nav;
    GlassDock dock;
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
    Typeface bodyFont,labelFont,headingFont;
    TextView text(String s,float size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(UiStyle.size(size));t.setTextColor(color);
        int weight=UiStyle.weight(size,bold);
        t.setTypeface(weight==700?headingFont:weight==625?labelFont:bodyFont);
        t.setLetterSpacing(size<20?-.012f:-.025f);t.setIncludeFontPadding(false);t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    void gap(LinearLayout l,int n){l.addView(new Space(this),lp(MATCH,dp(n)));}
    View line(LinearLayout l){View v=new View(this);v.setBackgroundColor(LINE);l.addView(v,lp(MATCH,Math.max(1,dp(.6f))));return v;}
    void tap(View v,Runnable action){
        v.setOnClickListener(a->action.run());
        v.setOnTouchListener((a,e)->{
            if(!a.isClickable()&&!a.isLongClickable())return false;
            int k=e.getActionMasked();
            if(k==0||k==1||k==3){
                if(a.getParent() instanceof LensLabels)return false;
                boolean glass=a.getBackground() instanceof GlassSurface;
                boolean dockControl=dock!=null&&dock.isEntryControl(a);
                float sx=dockControl?1.025f:glass?1.008f:.952f;
                float sy=dockControl?1.025f:glass?1.04f:.922f;
                a.animate().scaleX(k==0?sx:1).scaleY(k==0?sy:1).setStartDelay(0)
                    .setDuration(k==0?100:340).setInterpolator(k==0?ease:spring).start();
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
    int INK,MUTED,ACCENT,PALE,LINE,FILL,FIELD;
    Palette colors;
    boolean dark;
    int theme;
    boolean night(int mode){
        return mode==2||(mode==0&&(getResources().getConfiguration().uiMode&48)==32);
    }
    void palette(){
        theme=getPreferences(0).getInt("appearance",0);
        if(theme<0||theme>2)theme=0;
        colors=Palette.current(this);
        dark=night(theme);
        if(dark)setTheme(android.R.style.Theme_Material_NoActionBar);
        INK=colors.tint(dark?0xfffff8f7:0xff21191c);
        MUTED=colors.tint(dark?0xffd7c4c6:0xff695c60);
        LINE=colors.tint(dark?0x2fffd8da:0x2460444b);
        FIELD=colors.tint(dark?0x76574d54:0xbfffffff);
        ACCENT=colors.accent(dark);FILL=colors.solid(dark);
        PALE=colors==Palette.ALL[0]?(dark?0x48d54551:0x99ffd9dc):
            Palette.alpha(dark?colors.mid:colors.bright,dark?78:44);
    }
    public void onConfigurationChanged(android.content.res.Configuration c){
        super.onConfigurationChanged(c);
        if(theme==0&&dark!=night(0))recreate();
    }
    Drawable lens(int r,boolean panel){
        if(!panel)return new GlassSurface(this,r,false);
        return GlassSurface.sheet(this,r);
    }
    GlassSurface selectedGlass(float radius){return new GlassSurface(this,radius,true);}
    GlassSurface tintedGlass(int color,float radius){
        return GlassSurface.tinted(this,radius,dark,color);
    }
    GlassSurface surface(int radius){
        return GlassSurface.card(this,radius);
    }
    Drawable track(){
        return lens(26,false);
    }
    LinearLayout group(LinearLayout parent){
        LinearLayout card=box(false);card.setBackground(surface(21));pad(card,8,3);
        card.setElevation(dp(1));
        parent.addView(card,lp(MATCH,WRAP));return card;
    }
    void glass(View v,int r){
        v.setBackground(lens(r,false));v.setElevation(dp(6));
        if(android.os.Build.VERSION.SDK_INT>=28){
            v.setOutlineAmbientShadowColor(dark?colors.tint(0xff120307):colors.tint(0xff69636b));
            v.setOutlineSpotShadowColor(dark?colors.tint(0xff0c0204):colors.tint(0xff837b83));
        }
    }
    MultiSelect selection;
    Inbox inbox;
    @Override public void onBackPressed(){
        if(selection!=null&&selection.active())selection.exit();
        else super.onBackPressed();
    }
    int sheets;
    Waves homeWaves;
    FrameLayout homeCard;
    Backdrop backdrop;
    void blur(boolean open){
        boolean covered=sheets>0;
        sheets=Math.max(0,sheets+(open?1:-1));
        // Avoid repeatedly invalidating a rectangular subregion of the blurred layer.
        if(covered==(sheets>0))return;
        if(homeWaves!=null)homeWaves.setCovered(sheets>0);
        if(sheets>0)backdrop=new Backdrop(root,dp(4));
        else if(backdrop!=null){backdrop.close();backdrop=null;dock.changed();}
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
        bodyFont=AppFont.face(this,400);labelFont=AppFont.face(this,625);headingFont=AppFont.face(this,700);
        db=new Records(this);
        draft=getPreferences(0).getString("draft","");
        if(state!=null){tab=state.getInt("tab");selected=LocalDate.parse(state.getString("selected"));draft=state.getString("draft","");}
        if(state!=null){
            LocalDate day=LocalDate.parse(state.getString("homeDay",today.toString()));
            if(day.with(DayOfWeek.MONDAY).equals(today.with(DayOfWeek.MONDAY)))homeDay=day;
        }
        Window win=getWindow();
        win.setStatusBarColor(Color.TRANSPARENT);win.setNavigationBarColor(Color.TRANSPARENT);
        win.getDecorView().setSystemUiVisibility((dark?0:0x2010)|0x400|0x100|0x200);
        root=new FrameLayout(this);
        root.setBackground(new Atmosphere(dark,colors));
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
        LinearLayout header=box(true);header.setPadding(dp(4),dp(5),0,dp(3));
        LinearLayout titles=box(false);titles.setGravity(Gravity.START);
        pageName=text("",30,INK,true);pageDetail=text("",15,MUTED,false);
        titles.addView(pageName,lp(MATCH,WRAP));gap(titles,3);titles.addView(pageDetail,lp(MATCH,WRAP));
        header.addView(titles,flex());
        LinearLayout tools=box(true);glass(tools,25);tools.setAddStatesFromChildren(true);pad(tools,3,0);
        tools.addView(icon("알림 설정",INK,22,this::defaults),lp(dp(46),dp(48)));
        tools.addView(icon("화면 설정",INK,23,()->new Appearance(this)),lp(dp(46),dp(48)));
        tools.addView(icon("검색",INK,23,this::search),lp(dp(46),dp(48)));
        header.addView(tools,lp(WRAP,WRAP));
        screen.addView(header,lp(MATCH,WRAP));
        selection=new MultiSelect(this,header,null);
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        // The outer layout leaves room for glass shadows. Clip the scrolling content itself.
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->v.setClipBounds(new Rect(0,0,r-l,b-t)));
        body=box(false);scroll.addView(body,new ScrollView.LayoutParams(MATCH,WRAP));
        dock=new GlassDock(this);dock.mount();
        quickPrompt=text("",18,INK,true);pad(quickPrompt,20,8);
        quickPrompt.setSingleLine();quickPrompt.setEllipsize(TextUtils.TruncateAt.END);refreshPrompt();
        tap(quickPrompt,()->edit(null,draft));
        dock.addEntry(quickPrompt,icon("마이크",dockAccent(),28,this::voice));
        nav=new GlassTabs(this);glass(nav,34);nav.setClipToOutline(true);nav.setClipToPadding(false);pad(nav,6,6);
        nav.setClickable(true);nav.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        dock.addView(nav,lp(MATCH,dp(67)));
        nav.addOnLayoutChangeListener((v,l,t,r,b,a,c,d,e)->{if(r-l!=d-a)moveTab(false);});
        indicator=new View(this);indicator.setBackground(selectedGlass(30));
        ((GlassSurface)indicator.getBackground()).onLift(this::shapeTab);
        nav.addView(indicator,new FrameLayout.LayoutParams(1,MATCH));
        drawTabs();render(false);
        if(state==null&&Widgets.OPEN.equals(getIntent().getAction()))Widgets.open(this,getIntent());
        else if(state==null&&Alerts.OPEN.equals(getIntent().getAction()))openReminder(getIntent());
        else if(state==null&&Intent.ACTION_SEND.equals(getIntent().getAction())){
            String shared=getIntent().getStringExtra(Intent.EXTRA_TEXT);
            if(shared!=null)root.post(()->edit(null,appendDraft(shared)));
        }else if(state!=null&&state.getBoolean("editing"))root.post(()->edit(null,draft));
    }
    void slideLens(View pill,View labels,int target,int limit){
        android.animation.ValueAnimator last=(android.animation.ValueAnimator)pill.getTag();
        if(last!=null)last.cancel();
        float from=pill.getTranslationX();
        if(Math.abs(target-from)<.5f||!android.animation.ValueAnimator.areAnimatorsEnabled()){
            pill.setTranslationX(target);pill.setScaleX(1);pill.setScaleY(1);
            tilt(pill,0);labels.invalidate();return;
        }
        android.animation.ValueAnimator motion=android.animation.ValueAnimator.ofFloat(0,1);
        pill.setTag(motion);
        motion.setDuration(430);motion.setInterpolator(new android.view.animation.LinearInterpolator());
        motion.addUpdateListener(v->{
            float t=v.getAnimatedFraction(),wave=Impact.stretch(t);
            float x=from+(target-from)*Impact.spring(t);
            x=Math.max(0,Math.min(limit,x));
            float scale=Impact.lensScale(x,pill.getWidth(),limit,1+.26f*wave);
            pill.setTranslationX(x);pill.setScaleX(scale);
            pill.setScaleY(Math.min(1,1-.14f*wave));
            tilt(pill,Math.signum(target-from)*wave*1.6f);labels.invalidate();
        });
        motion.start();
    }
    private void tilt(View view,float strength){
        if(view.getBackground() instanceof GlassSurface)
            ((GlassSurface)view.getBackground()).tilt(strength);
    }
    private float lensLight,baseScaleX=1,baseScaleY=1;
    void positionTab(float x,float scaleX,float scaleY,float light){
        lensLight=light;
        indicator.setTranslationX(x);baseScaleX=scaleX;baseScaleY=scaleY;
        tilt(indicator,light);tilt(nav,light*.48f);
        shapeTab();
    }
    // Stretch for motion and growth from finger contact are independent. Keep
    // the enlarged edges inside the bar even at the first and last stops.
    private void shapeTab(){
        float lift=((GlassSurface)indicator.getBackground()).lift();
        int width=indicator.getWidth(),height=indicator.getHeight();
        int inset=nav.getPaddingLeft(),end=nav.getWidth()-width-2*inset;
        float x=indicator.getTranslationX();
        float sx=baseScaleX+Impact.swell(width,inset,lift,.035f)-1;
        indicator.setScaleX(Impact.lensScale(x+inset,width,end+2*inset,sx));
        indicator.setScaleY(baseScaleY+Impact.swell(height,nav.getPaddingTop(),lift,.045f)-1);
        if(nav.getChildCount()>1)nav.getChildAt(1).invalidate();
        dock.invalidate();
    }
    void moveTab(boolean animate){
        int available=nav.getWidth()-nav.getPaddingLeft()-nav.getPaddingRight();
        int span=Math.round(available/4f),limit=available-span;
        if(span<1)return;
        if(indicator.getLayoutParams().width!=span){indicator.getLayoutParams().width=span;indicator.requestLayout();}
        if(glide!=null)glide.cancel();
        float from=indicator.getTranslationX(),target=GlassOptics.tabOffset(available,span,tab);
        float initialX=baseScaleX,initialY=baseScaleY,initialLight=lensLight;
        if(!animate||!android.animation.ValueAnimator.areAnimatorsEnabled()
                ||(Math.abs(from-target)<.5f&&initialX==1&&initialY==1)){
            positionTab(target,1,1,0);return;
        }
        glide=android.animation.ValueAnimator.ofFloat(0,1);
        glide.setDuration(Math.abs(target-from)<span*.5f?250:460);glide.setInterpolator(new android.view.animation.LinearInterpolator());
        glide.addUpdateListener(a->{
            float t=(float)a.getAnimatedValue();
            float p=spring.getInterpolation(t);
            float stretch=Impact.stretch(t)*Math.min(1,Math.abs(target-from)/span);
            float x=Math.max(0,Math.min(limit,from+(target-from)*p));
            float settle=1-Impact.smooth(t*3);
            float sx=1+(initialX-1)*settle+.31f*stretch;
            float sy=1+(initialY-1)*settle-.15f*stretch;
            positionTab(x,Impact.lensScale(x,span,limit,sx),Math.min(1,sy),
                initialLight*settle+Math.signum(target-from)*stretch*1.65f);
        });glide.start();
    }
    void selectTab(int k){
        if(tab==k){
            if(k==0&&!homeDay.equals(today)){selectHomeDay(today);return;}
            scroll.smoothScrollTo(0,0);return;
        }
        tab=k;drawTabs();moveTab(true);render(true);
    }
    void drawTabs(){
        if(nav.getChildCount()>1)nav.removeViewAt(1);
        LensLabels l=new LensLabels(this);l.accent(dockAccent());nav.addView(l,new FrameLayout.LayoutParams(MATCH,MATCH));
        for(int i=0;i<4;i++){
            final int k=i;
            LinearLayout item=box(false);item.setGravity(Gravity.CENTER);
            Symbol icon=new Symbol(this,tabs[i],INK,i==tab);
            item.addView(icon,lp(dp(26),dp(26)));
            gap(item,2);item.addView(text(tabs[i],13,INK,true),lp(WRAP,WRAP));
            item.setSelected(i==tab);
            if(i!=tab)item.setBackground(GlassSurface.preview(this));
            item.setOnClickListener(v->selectTab(k));
            l.addView(item,new LinearLayout.LayoutParams(0,MATCH,1));
        }
    }
    protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);state.putInt("tab",tab);state.putString("selected",selected.toString());state.putString("homeDay",homeDay.toString());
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
        if(!i.timed())return;
        Reminder r=Alerts.rule(this,i.rule);
        if(!r.enabled)return;
        if(CalendarLink.externalAlarm(this,i.id)){toast("이 일정은 연결한 캘린더에서 알림을 보내요.");return;}
        if(i.fire<=0){toast("알림 시각이 이미 지났어요. 시간을 다시 선택해 주세요.");return;}
        if(!Alerts.allowed(this))askNotifications();
        else if(!Alerts.channelEnabled(this,r))toast("기기 알림 설정에서 이 알림 카테고리를 켜 주세요.");
        else if(!Alerts.exact(this))toast("정확한 알림 권한이 없어 알림이 늦을 수 있어요.");
        else if(r.fullScreen()&&!Alerts.fullScreenAllowed(this))toast("전체 화면 권한이 없어 잠금 중에는 일반 알림으로 알려 드려요.");
        else if(r.style>=2&&!Alerts.popupEnabled(this,r))toast("기기 설정에서 이 카테고리의 팝업을 켜 주세요.");
    }
    public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==170){
            if(CalendarLink.allowed(this))new CalendarSettings(this);
            else toast("연동하려면 앱 설정에서 캘린더 권한을 허용해 주세요.");
        }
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
        else if(Widgets.OPEN.equals(intent.getAction()))Widgets.open(this,intent);
    }
    final BroadcastReceiver syncReceiver=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(dialogs.isEmpty()&&!selection.active())render(false);
        }
    };
    protected void onStart(){
        super.onStart();
        IntentFilter f=new IntentFilter(CalendarLink.DONE);
        if(android.os.Build.VERSION.SDK_INT>=33)registerReceiver(syncReceiver,f,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(syncReceiver,f);
    }
    protected void onResume(){
        super.onResume();
        CalendarLink.watch(this);CalendarLink.changed(this);Widgets.refresh(this);
        Alerts.refresh(db,false);
        if(alertSheet!=null)alertSheet.status();
        if(!today.equals(LocalDate.now()))homeDay=today=LocalDate.now();
        if(dialogs.isEmpty()&&!selection.active())render(false);
    }
    protected void onStop(){
        unregisterReceiver(syncReceiver);
        if(activeInput!=null)remember(activeInput.getText().toString());
        super.onStop();
    }
    protected void onDestroy(){
        for(MotionSheet d:new ArrayList<>(dialogs))d.closeNow();
        if(glide!=null)glide.cancel();
        selection.reset();db.close();super.onDestroy();
    }
    // Stronger ink for small labels on top of changing, saturated content.
    private int dockAccent(){
        return Palette.blend(ACCENT,dark?Color.WHITE:Color.BLACK,dark?.19f:.12f);
    }
    void refreshPrompt(){
        quickPrompt.setText(draft.isEmpty()?"빠른 기록":"이어서 쓰기  ·  "+draft);
        quickPrompt.setTextColor(draft.isEmpty()?INK:dockAccent());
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
    final Set<String> foldedCategories=new HashSet<>();
    void render(boolean animate){
        selection.reset();renderGeneration++;body.removeAllViews();gap(body,tab==0?10:16);
        homeFeed=null;homeWaves=null;homeCard=null;inbox=null;
        if(tab==0)home();
        else if(tab==3){page(tabs[tab],"");calendar();}
        else{
            List<Item> items=db.read("saved=?",tab==1?"day DESC,id DESC":"id DESC",tab==1?"0":"1");
            page(tabs[tab],items.isEmpty()?"":items.size()+"개");
            if(tab==1)inbox=new Inbox(this,items);
            else if(items.isEmpty())empty(body,"보관한 기록이 여기에 모여요.");
            else{
                LinearLayout archive=group(body);
                for(Item i:items)row(archive,i,true,null);
            }
        }
        dock.changed();if(animate){scroll.scrollTo(0,0);enter(body,10);}
    }
    void empty(LinearLayout l,String s){
        TextView hint=text(s,15,MUTED,false);hint.setTag("empty:"+s);pad(hint,6,16);l.addView(hint,lp(MATCH,WRAP));
    }
    LocalDate homeDay=LocalDate.now();
    TextView pageName,pageDetail;
    LinearLayout homeFeed;
    void page(String title,String detail){
        pageName.setText(title);pageDetail.setText(detail);
        pageDetail.setVisibility(detail.isEmpty()?View.GONE:View.VISIBLE);
    }
    View weekLens;
    float pendingWeekX=Float.NaN;
    void selectHomeDay(LocalDate day){
        if(day.equals(homeDay))return;
        LocalDate previous=homeDay;
        // Capture the actual on-screen location before rebuilding. A later weekday
        // may not have a left coordinate yet during a backwards layout pass.
        if(weekLens!=null&&weekLens.isLaidOut())pendingWeekX=weekLens.getTranslationX();
        homeDay=day;
        scroll.scrollTo(0,0);render(false);
        if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
        View content=homeFeed;
        content.setTranslationX(dp(day.isAfter(previous)?9:-9));content.setAlpha(.55f);
        content.animate().translationX(0).alpha(1).setDuration(210).setInterpolator(ease).start();
    }
    void week(){
        LocalDate monday=today.with(DayOfWeek.MONDAY);
        Set<LocalDate> dates=db.recordedDays(monday,monday.plusDays(7));
        FrameLayout weekTrack=new FrameLayout(this);
        View lens=weekLens=new View(this);lens.setBackground(GlassSurface.date(this));
        FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(1,MATCH);
        params.setMargins(dp(3),0,dp(3),0);weekTrack.addView(lens,params);
        LinearLayout strip=new LensLabels(this);
        weekTrack.addView(strip,new FrameLayout.LayoutParams(MATCH,WRAP));
        float start=pendingWeekX;pendingWeekX=Float.NaN;
        int index=homeDay.getDayOfWeek().getValue()-1;
        strip.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,or,ob)->{
            if(r-l==or-ol)return;
            View target=strip.getChildAt(index);
            int width=Math.max(1,target.getWidth()-dp(3)*2);
            if(params.width!=width){params.width=width;lens.requestLayout();}
            if(or==ol&&!Float.isNaN(start)){
                lens.setTranslationX(start);
                slideLens(lens,strip,target.getLeft(),strip.getWidth()-target.getWidth());
            }else{
                if(lens.getTag() instanceof android.animation.ValueAnimator)((android.animation.ValueAnimator)lens.getTag()).cancel();
                lens.setTranslationX(target.getLeft());lens.setScaleX(1);lens.setScaleY(1);strip.invalidate();
            }
        });
        for(int k=0;k<7;k++){
            LocalDate day=monday.plusDays(k);
            boolean active=homeDay.equals(day);
            FrameLayout slot=new FrameLayout(this);slot.setClipChildren(false);
            slot.setTag(day);slot.setSelected(active);
            slot.setContentDescription(day.format(dateFmt)+(dates.contains(day)?", 기록 있음":""));
            LinearLayout cell=box(false);cell.setGravity(Gravity.CENTER);
            int accent=day.equals(today)?ACCENT:INK;
            cell.addView(text("월화수목금토일".substring(k,k+1),13,MUTED,false),lp(WRAP,WRAP));
            gap(cell,3);
            cell.addView(text(String.valueOf(day.getDayOfMonth()),18,accent,true),lp(WRAP,WRAP));
            gap(cell,4);
            View dot=new View(this);
            if(dates.contains(day))dot.setBackground(round(ACCENT,4));
            cell.addView(dot,lp(dp(4),dp(4)));
            slot.addView(cell,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.CENTER));
            slot.setMinimumHeight(dp(62));
            tap(slot,()->selectHomeDay(day));
            strip.addView(slot,new LinearLayout.LayoutParams(0,MATCH,1));
        }
        body.addView(weekTrack,lp(MATCH,WRAP));gap(body,12);
    }
    List<Item> onDay(LocalDate day){return db.read("saved=0 AND day=?","time ASC,id DESC",day.toString());}
    View addRecord(int type,boolean onCard,boolean independent){
        FrameLayout button=new FrameLayout(this);
        if(independent)button.setContentDescription(labels[type]+" 추가");
        FrameLayout circle=new FrameLayout(this);
        circle.setBackground(tintedGlass(onCard?0x28ffffff:PALE,24));
        circle.addView(new Symbol(this,"추가",onCard?WHITE:ACCENT),new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));
        int size=dp(onCard?36:29);
        button.addView(circle,new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
        if(independent)tap(button,()->edit(null,draft,type));
        return button;
    }
    void home(){
        boolean current=homeDay.equals(today);
        boolean tomorrow=homeDay.equals(today.plusDays(1)),yesterday=homeDay.equals(today.minusDays(1));
        String name=current?"오늘":tomorrow?"내일":yesterday?"어제":homeDay.getMonthValue()+"월 "+homeDay.getDayOfMonth()+"일";
        page(name,current||tomorrow||yesterday?homeDay.format(dateFmt):homeDay.format(DateTimeFormatter.ofPattern("EEEE",Locale.KOREAN)));
        week();
        LinearLayout feed=homeFeed=box(false);body.addView(feed,lp(MATCH,WRAP));
        List<Item> items=onDay(homeDay);
        List<Item> events=new ArrayList<>();long sum=0;int done=0;
        String now=LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT));
        Item next=null;
        for(Item i:items){
            if(i.type==EVENT){
                events.add(i);
                if(next==null&&!i.time.isEmpty()&&(!current||i.time.compareTo(now)>=0))next=i;
            }
            if(i.type==COST)sum+=i.cost;
            if(i.type==TASK&&i.done)done++;
        }
        Item focus=next!=null?next:events.isEmpty()?null:events.get(events.size()-1);
        homeWaves=new Waves(this,dark,colors,false);
        homeWaves.setCovered(sheets>0);
        FrameLayout card=homeCard=new FrameLayout(this);card.addView(homeWaves,new FrameLayout.LayoutParams(MATCH,MATCH));
        View heroGlass=new View(this);heroGlass.setBackground(GlassSurface.hero(this,26));
        heroGlass.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(heroGlass,new FrameLayout.LayoutParams(MATCH,MATCH));
        LinearLayout info=box(false);info.setGravity(focus==null?Gravity.TOP:Gravity.CENTER_VERTICAL);pad(info,21,14);
        if(focus!=null){
            String label=current&&next!=null?"다가오는 일정":focus.time.isEmpty()?"일정":homeDay.isBefore(today)||current?"지난 일정":"첫 일정";
            info.addView(text(label,14,0xeaffffff,true));gap(info,3);
        }
        TextView time=text(focus==null?"일정 추가":focus.time.isEmpty()?"하루 종일":focus.time,focus==null||focus.time.isEmpty()?27:40,WHITE,true);
        time.setPadding(0,0,dp(42),0);info.addView(time,lp(MATCH,WRAP));
        if(focus!=null){
            gap(info,5);
            TextView caption=text(focus.displayTitle(),21,WHITE,true);
            caption.setMaxLines(2);caption.setEllipsize(TextUtils.TruncateAt.END);info.addView(caption,lp(MATCH,WRAP));
        }else{
            time.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            card.setContentDescription("일정 추가");
        }
        info.setMinimumHeight(dp(142));card.addView(info,new FrameLayout.LayoutParams(MATCH,WRAP));
        card.setTag(focus==null?0L:focus.id);

        FrameLayout.LayoutParams plus=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.END|Gravity.TOP);
        plus.setMargins(0,dp(10),dp(10),0);
        FrameLayout add=(FrameLayout)addRecord(EVENT,true,focus!=null);
        card.addView(add,plus);
        if(focus==null)tap(card,()->edit(null,draft,EVENT));
        else selection.bind(card,add,focus,true,()->edit(focus,""));
        feed.addView(card,lp(MATCH,WRAP));
        for(Item e:events)if(e!=focus)row(feed,e,false,null);
        for(int k:new int[]{TASK,COST,NOTE}){
            List<Item> group=new ArrayList<>();
            for(Item i:items)if(i.type==k)group.add(i);
            if(feed.getChildCount()>0)gap(feed,11);
            LinearLayout section=group(feed);
            LinearLayout h=box(true);h.setPadding(dp(4),0,0,0);
            h.setTag("section:"+labels[k]);
            h.addView(new Symbol(this,k==COST?"wallet":labels[k],ACCENT),lp(dp(19),dp(19)));
            h.addView(new Space(this),lp(dp(7),1));h.addView(text(labels[k],18,INK,true));
            if((k==TASK&&!group.isEmpty())||group.size()>1){
                String sub=k==TASK?done+" / "+group.size():k==COST?"합계 "+won(sum):group.size()+"개";
                TextView value=text(sub,15,k==COST?ACCENT:MUTED,true);pad(value,10,0);
                value.setMaxLines(1);value.setEllipsize(TextUtils.TruncateAt.END);h.addView(value,flex());
            }else h.addView(new Space(this),flex());
            if(k==COST){
                TextView overview=action("모아보기",ACCENT,()->new SpendSheet(this));
                overview.setContentDescription("지출 모아보기");overview.setTextSize(14);pad(overview,6,4);
                overview.setMinHeight(dp(44));h.addView(overview,lp(WRAP,dp(44)));
            }
            h.addView(addRecord(k,false,k==COST||!group.isEmpty()),lp(dp(48),dp(44)));
            section.addView(h,lp(MATCH,WRAP));
            if(group.isEmpty()){
                if(k!=COST){h.setContentDescription(labels[k]+" 추가");tap(h,()->edit(null,draft,k));}

            }
            for(Item i:group)row(section,i,false,null);
        }
    }
    void row(LinearLayout parent,Item i,boolean detail,Dialog dialog){
        row(parent,i,detail,dialog,null);
    }
    void row(LinearLayout parent,Item i,boolean detail,Dialog dialog,String secondary){
        boolean compact=homeFeed!=null&&!detail;
        boolean homeRow=compact&&dialog==null&&(parent==homeFeed||parent.getParent()==homeFeed);
        LinearLayout l=box(true);l.setMinimumHeight(dp(compact?52:62));
        l.setPadding(dp(1),dp(compact?3:8),dp(UiStyle.rowRightInset(homeRow)),dp(compact?3:8));
        if(i.type==TASK){
            FrameLayout check=new FrameLayout(this);check.setContentDescription(i.done?"완료 취소":"할 일 완료");
            FrameLayout dot=new FrameLayout(this);GradientDrawable d=round(i.done?FILL:0,14);d.setStroke(dp(2),ACCENT);dot.setBackground(d);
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
            FrameLayout badge=new FrameLayout(this);badge.setBackground(tintedGlass(PALE,12));
            if(i.type==COST)badge.setContentDescription(i.icon().label+" 아이콘");
            badge.addView(new Symbol(this,i.type==COST?i.icon().key:i.type==EVENT?"캘린더":labels[i.type],ACCENT),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));
            LinearLayout.LayoutParams p=lp(dp(36),dp(36));p.setMargins(dp(4),0,dp(4),0);l.addView(badge,p);
        }
        LinearLayout center=box(false);pad(center,UiStyle.rowTextInset(homeRow),3);TextView title=text(i.displayTitle(),17,i.done?MUTED:INK,true);
        if(i.organized())NoteStyle.apply(this,title,i.noteSummary);
        title.setMaxLines(3);title.setEllipsize(TextUtils.TruncateAt.END);if(i.done)title.setPaintFlags(title.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);
        center.addView(title,lp(MATCH,WRAP));
        if(detail){
            gap(center,4);
            LinearLayout meta=box(true);
            String symbol=secondary==null||getPreferences(0).getBoolean("inboxByCategory",false)?"캘린더":"분류";
            meta.addView(new Symbol(this,symbol,MUTED),lp(dp(13),dp(13)));
            meta.addView(new Space(this),lp(dp(4),1));
            meta.addView(text(secondary!=null?secondary:i.subtitle()+(i.saved&&dialog!=null?"  ·  보관됨":""),13,MUTED,false),flex());
            center.addView(meta,lp(MATCH,WRAP));
        }
        l.addView(center,flex());
        if((!detail||secondary!=null)&&(i.type==COST||!i.time.isEmpty())){
            if(secondary!=null&&i.timed()&&Alerts.rule(this,i.rule).enabled){
                l.addView(new Symbol(this,"알림 설정",ACCENT),lp(dp(15),dp(15)));
                l.addView(new Space(this),lp(dp(4),1));
            }
            TextView value=text(i.type==COST?won(i.cost):i.time,16,ACCENT,true);
            value.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            value.setMaxWidth(dp(150));l.addView(value);
        }
        l.setTag(i.id);
        MultiSelect scope=dialog==null?selection:((MotionSheet)dialog).selection;
        scope.bindRow(parent,l,i,homeRow,()->{if(dialog!=null)dialog.dismiss();edit(i,"");});
    }
    void calendar(){
        LinearLayout bar=box(true),agenda=box(false);
        bar.addView(text(selected.getYear()+"년 "+selected.getMonthValue()+"월",24,INK,true),flex());
        LocalDate first=selected.withDayOfMonth(1);
        Set<LocalDate> days=db.recordedDays(first,first.plusMonths(1));
        DayGrid grid=new DayGrid(this,selected,false,days,day->{
            selected=day;showAgenda(agenda,true);
        });
        TextView todayButton=action("오늘",ACCENT,()->{
            if(YearMonth.from(today).equals(YearMonth.from(selected)))grid.select(today);
            else{selected=today;render(true);}
        });
        todayButton.setBackground(track());bar.addView(todayButton);
        for(int step:new int[]{-1,1}){
            View arrow=icon(step<0?"이전":"다음",INK,22,()->{
                selected=selected.plusMonths(step);render(true);
            });
            arrow.setBackground(lens(24,false));
            LinearLayout.LayoutParams slot=lp(dp(44),dp(44));slot.leftMargin=dp(5);
            bar.addView(arrow,slot);
        }
        body.addView(bar,lp(MATCH,WRAP));gap(body,12);
        body.addView(grid,lp(MATCH,WRAP));gap(body,20);
        body.addView(agenda,lp(MATCH,WRAP));showAgenda(agenda,false);
        gap(body,14);
        LinearLayout links=box(true);links.setBackground(lens(24,false));
        links.addView(action("캘린더 연동",ACCENT,()->new CalendarSettings(this)),flex());
        links.addView(action("홈 화면 위젯",ACCENT,()->new WidgetShelf(this)),flex());
        body.addView(links,lp(MATCH,WRAP));
    }
    void showAgenda(LinearLayout agenda,boolean animate){
        selection.reset();agenda.removeAllViews();
        TextView heading=text(selected.format(dateFmt),19,INK,true);pad(heading,9,6);
        agenda.addView(heading,lp(MATCH,WRAP));gap(agenda,4);
        List<Item> items=onDay(selected);
        if(items.isEmpty())empty(agenda,"기록이 없어요.");
        else{
            LinearLayout records=box(false);pad(records,8,3);
            agenda.addView(records,lp(MATCH,WRAP));
            for(Item i:items)row(records,i,false,null);
        }
        if(animate&&android.animation.ValueAnimator.areAnimatorsEnabled())enter(agenda,5);
    }
    MotionSheet sheet(LinearLayout content){
        selection.exit();MotionSheet d=new MotionSheet(this,content);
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
        if(undoBar!=null){undoBar.animate().cancel();root.removeView(undoBar);}
        LinearLayout bar=box(true);undoBar=bar;
        bar.setBackground(tintedGlass(dark?colors.tint(0xffffe6e8):colors.tint(0xff2d191f),23));bar.setElevation(dp(12));
        bar.setPadding(dp(16),dp(2),dp(6),dp(2));
        TextView note=text(message,15,dark?colors.tint(0xff2d191f):WHITE,true);
        note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        bar.addView(note,flex());
        bar.addView(action("실행 취소",colors.accent(!dark),()->{
            if(undoBar!=bar)return;
            try{restore.run();}
            catch(android.database.sqlite.SQLiteException ex){toast("복원하지 못했어요. 다시 시도해 주세요.");return;}
            undoBar=null;
            bar.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            bar.animate().cancel();
            bar.animate().alpha(0).scaleX(.79f).scaleY(.53f).translationY(-dp(14))
                .setDuration(190).setInterpolator(new PathInterpolator(.48f,.03f,.71f,.53f))
                .withEndAction(()->root.removeView(bar)).start();
            RecordMotion.refresh(this,id,false);
        }));
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(screen.getWidth()-dp(32),WRAP,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        p.bottomMargin=dock.getHeight()+dp(15);
        root.addView(bar,p);enter(bar,26);
        bar.announceForAccessibility(message+" 실행 취소");
        bar.postDelayed(()->{
            if(undoBar!=bar)return;
            bar.animate().alpha(0).scaleX(.93f).scaleY(.83f).translationY(dp(14)).setDuration(195).setInterpolator(ease).withEndAction(()->{
                root.removeView(bar);if(undoBar==bar)undoBar=null;
            }).start();
        },id==-1L?9000:6000);
    }
    EditText field(String hint,String initial){
        EditText e=new EditText(this);e.setTypeface(bodyFont);e.setLetterSpacing(-.012f);e.setTextSize(UiStyle.size(17));e.setTextColor(INK);e.setHintTextColor(MUTED);
        e.setBackground(tintedGlass(FIELD,18));e.setHint(hint);e.setText(initial);pad(e,14,13);e.setSelection(initial.length());return e;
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
        MotionSheet d=sheet(l);bar.addView(action("닫기",ACCENT,d::dismiss));
        d.selection=new MultiSelect(this,bar,d);
        d.setOnDismissListener(ignored->d.selection.reset());
        Runnable find=()->{
            d.selection.reset();String term=q.getText().toString().trim().toLowerCase(Locale.ROOT);results.removeAllViews();
            if(term.isEmpty()){empty(results,"제목, 날짜, 금액으로 보관함까지 검색해요.");return;}
            LinearLayout card=null;
            for(Item i:db.read(null,"id DESC")){
                String data=(i.title+" "+i.noteSummary+" "+i.category()+" "+i.subtitle()+" "+i.day+" "+(i.cost>0?i.cost:"")).toLowerCase(Locale.ROOT);
                if(data.contains(term)){
                    if(card==null)card=group(results);
                    row(card,i,true,d);
                }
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
        LocalDate start=LocalDate.now();
        boolean span=pair.until&&old==null&&date.isAfter(start);
        int days=span?(int)(date.toEpochDay()-start.toEpochDay())+1:1;
        int[] mode={span?(pair.daily?1:-1):0};
        if(!span)empty(list,date.format(dateFmt)+"  ·  "+(old==null?"저장 전 시간을 확인하세요.":"기존 기록을 두 일정으로 나눠요."));
        TextView confirm=action("일정 2개 저장",WHITE,()->{});
        if(span){
            String end=date.format(DateTimeFormatter.ofPattern("M월 d일",Locale.KOREAN));
            TextView info=text("",14,MUTED,false);pad(info,5,9);list.addView(info,lp(MATCH,WRAP));
            LinearLayout options=box(true);options.setBackground(track());pad(options,3,3);list.addView(options,lp(MATCH,WRAP));
            TextView[] buttons={action(end+"만",MUTED,()->{}),action("오늘부터 매일",MUTED,()->{})};
            Runnable paint=()->{
                for(int k=0;k<2;k++){
                    boolean active=mode[0]==k;
                    buttons[k].setSelected(active);buttons[k].setTextColor(active?ACCENT:MUTED);
                    buttons[k].setBackground(active?selectedGlass(22):null);
                }
                info.setText(mode[0]==1?end+"까지 "+days+"일 동안 하루 두 번":mode[0]==0?end+" 하루만 두 번":end+"까지의 등록 기간을 선택하세요.");
                confirm.setText(mode[0]<0?"기간 선택 후 저장":"일정 "+(mode[0]==1?2*days:2)+"개 저장");
            };
            for(int j=0;j<2;j++){
                final int k=j;buttons[k].setTextSize(15);pad(buttons[k],3,5);
                options.addView(buttons[k],new LinearLayout.LayoutParams(0,dp(44),1));
                buttons[k].setOnClickListener(v->{mode[0]=k;paint.run();});
            }
            paint.run();gap(list,12);
        }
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
            LinearLayout card=box(false);card.setBackground(tintedGlass(FIELD,21));pad(card,10,7);
            names[i]=field("일정 이름",pair.titles[i]);names[i].setSingleLine(true);
            names[i].setBackgroundColor(0);pad(names[i],8,8);
            card.addView(names[i],lp(MATCH,WRAP));
            LinearLayout row=box(true);
            TextView clock=action(times[i],ACCENT,()->{});
            row.addView(clock,flex());
            TextView[] period=new TextView[2];
            Runnable sync=()->{
                LocalTime t=LocalTime.parse(times[n]);
                clock.setText(ready[n]?times[n]:t.format(DateTimeFormatter.ofPattern("h시"+(t.getMinute()==0?"":" mm분"),Locale.KOREAN)));
                for(int k=0;k<2;k++){
                    boolean selected=ready[n]&&t.getHour()/12==k;
                    period[k].setTextColor(selected?ACCENT:MUTED);
                    period[k].setBackground(selected?selectedGlass(21):null);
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
        tap(confirm,()->{
            if(mode[0]<0){toast("하루만 또는 오늘부터 매일을 선택해 주세요.");return;}
            boolean multi=mode[0]==1;
            if(multi&&days>366){toast("매일 등록은 한 번에 1년까지 가능해요.");return;}
            Item[] rows=new Item[multi?2*days:2];
            String alarms=rule;
            if(pair.until){
                // The dated copies already repeat. Never leave an unbounded alarm behind.
                Reminder bounded=Alerts.rule(this,rule);bounded.repeat=0;alarms=bounded.encode();
            }
            for(int i=0;i<2;i++){
                if(!ready[i]){toast((i+1)+"번째 일정의 오전·오후를 선택해주세요.");return;}
                String title=names[i].getText().toString().trim();
                if(title.isEmpty()){names[i].setError("일정 이름을 입력하세요.");return;}
                if(i==1&&times[0].equals(times[1])&&rows[0].title.equals(title)){
                    toast("두 일정의 이름과 시간이 같아요. 시간을 확인하세요.");return;
                }
                for(int n=i;n<rows.length;n+=2){
                    Item row=rows[n]=new Item();
                    row.day=multi?start.plusDays(n/2):date;row.type=EVENT;row.time=times[i];
                    row.title=title;row.saved=old!=null&&old.saved;row.rule=alarms;
                }
            }
            if(old!=null)rows[0].id=old.id;
            db.saveAll(rows);if(tab==3)selected=date;
            if(old==null)finishDraft();d.dismiss();parent.dismiss();render(true);toast("일정 "+rows.length+"개를 저장했어요.");
            for(Item row:rows)if(row.fire>0){afterSave(row);break;}
        });
        confirm.setBackground(tintedGlass(FILL,26));list.addView(confirm,lp(MATCH,dp(52)));
    }
    void edit(Item old,String start){edit(old,start,-1);}
    void edit(Item old,String start,int preset){
        boolean fresh=old==null;
        LocalDate base=tab==3?selected:tab==0?homeDay:today;
        Item item=fresh?new Item():old;
        LinearLayout panel=box(false),top=box(true),choice=new LensLabels(this),when=box(true);
        top.addView(text(fresh?"빠른 기록":"기록 편집",23,INK,true),flex());panel.addView(top,lp(MATCH,WRAP));gap(panel,12);
        String hint="내일 오후 3시 팀플 회의";
        EditText input=field(hint,fresh?start:item.title);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMinLines(2);input.setMaxLines(6);input.setGravity(Gravity.TOP);input.setSelection(input.length());
        // Keep text and the control in separate rows of the same glass field.
        LinearLayout entry=box(false);
        entry.setBackground(tintedGlass(FIELD,18));
        input.setBackground(null);pad(input,14,13);
        entry.addView(input,lp(MATCH,WRAP));
        // Keep the actual editor (and therefore the draft) unchanged while showing the summary.
        TextView organizedText=text("",17,ACCENT,true);
        organizedText.setGravity(Gravity.START|Gravity.TOP);organizedText.setMinLines(2);
        pad(organizedText,14,13);
        organizedText.setVisibility(View.GONE);entry.addView(organizedText,lp(MATCH,WRAP));
        // Both controls share the footer; the title stays at the same left inset as the text.
        LinearLayout entryFooter=box(true);
        entryFooter.setPadding(dp(14),0,dp(10),dp(4));
        TextView titlePreview=text("",14,MUTED,false);
        titlePreview.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        titlePreview.setMaxLines(2);titlePreview.setEllipsize(TextUtils.TruncateAt.END);
        titlePreview.setMinHeight(dp(28));
        titlePreview.setVisibility(View.INVISIBLE);
        entryFooter.addView(titlePreview,flex());
        FrameLayout summarySlot=new FrameLayout(this);
        LinearLayout.LayoutParams summaryPosition=lp(WRAP,WRAP);
        summaryPosition.gravity=Gravity.CENTER_VERTICAL;
        entryFooter.addView(summarySlot,summaryPosition);
        entry.addView(entryFooter,lp(MATCH,WRAP));
        panel.addView(entry,lp(MATCH,WRAP));gap(panel,12);
        FrameLayout segments=new FrameLayout(this);
        segments.setBackground(track());
        pad(segments,3,3);segments.setClipToOutline(true);
        View selectedChip=new View(this);
        selectedChip.setBackground(selectedGlass(20));
        segments.addView(selectedChip,new FrameLayout.LayoutParams(1,MATCH));
        segments.addView(choice,new FrameLayout.LayoutParams(MATCH,WRAP));
        LinearLayout batchPanel=box(false);
        panel.addView(batchPanel,lp(MATCH,WRAP));
        panel.addView(segments,lp(MATCH,WRAP));gap(panel,9);
        panel.addView(when,lp(MATCH,WRAP));
        LinearLayout alarm=box(true);pad(alarm,13,4);
        alarm.addView(new Symbol(this,"알림 설정",ACCENT),lp(dp(20),dp(20)));
        TextView alarmLabel=text("알림",15,INK,true);pad(alarmLabel,8,6);alarm.addView(alarmLabel);
        TextView alarmSummary=text("",14,ACCENT,true);alarmSummary.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);pad(alarmSummary,4,6);
        alarm.addView(alarmSummary,flex());
        alarm.addView(new Symbol(this,"다음",MUTED),lp(dp(16),dp(16)));alarm.setMinimumHeight(dp(48));
        EditText price=field("금액",item.cost==0?"":""+item.cost);price.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditorDetails details=new EditorDetails(this,alarm,price,input);
        panel.addView(details,lp(MATCH,WRAP));
        Space detailGap=new Space(this);panel.addView(detailGap,lp(MATCH,dp(9)));
        TextView preview=text("",14,MUTED,false);pad(preview,3,6);preview.setMaxLines(3);preview.setEllipsize(TextUtils.TruncateAt.END);
        panel.addView(preview,lp(MATCH,WRAP));
        Dialog dialog=sheet(panel);
        if(fresh)activeInput=input;
        dialog.setOnDismissListener(d->{
            if(activeInput==input){
                activeInput=null;
                if(!isDestroyed())remember(input.getText().toString());
            }
        });
        top.addView(icon("닫기",MUTED,24,dialog::dismiss),lp(dp(44),dp(44)));
        TextView split=action("일정 2개로 나누기",ACCENT,()->{});
        split.setBackground(tintedGlass(PALE,23));
        panel.addView(split,lp(MATCH,WRAP));
        TextView save=action("저장",WHITE,()->{});
        class Editor {
            int type=preset>=0?preset:item.type;
            LocalDate date=fresh?base:item.day;
            String clock=item.time,rule=item.rule,iconKey=item.iconKey;
            void settings(){
                if(clock.isEmpty()&&proposal==null)return;
                alertSheet=new AlertSheet(MainActivity.this,dialog,rule,value->{rule=value;update();});
            }
            boolean fixed=!fresh||preset>=0,manualDay=!fresh,manualTime=!fresh,manualCost=!fresh,writing;
            Parser parsed;
            Pair proposal;
            List<Batch.Part> batch=Collections.emptyList();
            boolean one,showBatch;
            boolean titleOverride,keepSource=item.organized();
            String summary=item.noteSummary;
            boolean organized(){return !summary.isEmpty();}
            void summarize(boolean allowDate){
                String raw=input.getText().toString();
                NoteSummary result=NoteSummary.organize(raw,LocalDate.now(),date,!allowDate,
                        type,clock,amount(price.getText().toString()));
                summary=result.text;
                if(allowDate)date=result.date;
            }
            void toggleSummary(){
                // Old organized event/expense entries may restore their source by tapping
                // their compact text, but no new summary switch is offered in those categories.
                if(!organized()&&!NoteSummary.supportsToggle(type))return;
                String raw=input.getText().toString();
                if(raw.trim().isEmpty()){input.setError("정리할 내용을 입력해 주세요.");keyboard(input);return;}
                fixed=true;keepSource=true;
                if(organized()){
                    summary="";
                }else{
                    if(item.organized()&&raw.equals(item.title)&&type==item.type&&date.equals(item.day)
                            &&clock.equals(item.time)&&amount(price.getText().toString())==item.cost){
                        summary=item.noteSummary;
                    }else summarize(fresh&&type==NOTE&&!manualDay);
                    if(summary.equals(raw.trim()))toast("의미를 유지하기 위해 원문을 그대로 표시해요.");
                    manualDay=true;
                    getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
                }
                update();
                enter(organized()?organizedText:input,3);
            }
            void category(int n){
                fixed=true;
                if(n!=type){
                    titleOverride=false;
                    type=n;
                    if(organized())summary="";
                    if(!NoteSummary.supportsToggle(n))keepSource=false;
                }
                update();
            }
            void reviewBatch(){
                if(!batch.isEmpty())new BatchReview(MainActivity.this,dialog,batch,rule);
            }
            void suggestions(){
                batchPanel.removeAllViews();
                for(int n=0;n<Math.min(3,batch.size());n++){
                    Batch.Part p=batch.get(n);
                    LinearLayout line=box(true);pad(line,12,6);line.setMinimumHeight(dp(46));
                    line.setBackground(tintedGlass(FIELD,17));
                    if(p.type==COST)line.addView(new Symbol(MainActivity.this,ExpenseIcons.resolve(p.title,"").key,ACCENT),lp(dp(22),dp(22)));
                    line.addView(text(labels[p.type],14,ACCENT,true));
                    TextView name=text(p.title,16,INK,true);pad(name,12,1);name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);
                    line.addView(name,flex());
                    String value=p.type==COST?won(p.cost):p.displayTime();
                    if(!p.date.equals(base))value=(p.date.getMonthValue()+"월 "+p.date.getDayOfMonth()+"일 "+value).trim();
                    line.addView(text(value,14,MUTED,true));
                    batchPanel.addView(line,lp(MATCH,WRAP));if(n<2&&n+1<batch.size())gap(batchPanel,6);
                }
                if(batch.size()>3){
                    gap(batchPanel,8);
                    TextView more=action("+ "+(batch.size()-3)+"개 더 보기  ›",ACCENT,this::reviewBatch);
                    more.setTextSize(14);pad(more,16,3);more.setMinHeight(dp(40));
                    more.setBackground(tintedGlass(PALE,22));
                    LinearLayout.LayoutParams position=lp(WRAP,dp(40));position.gravity=Gravity.CENTER_HORIZONTAL;
                    batchPanel.addView(more,position);gap(batchPanel,6);
                }
                tap(batchPanel,this::reviewBatch);
            }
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
                    slideLens(selectedChip,choice,chip.getLeft(),choice.getWidth()-chip.getWidth());
                }else{
                    if(selectedChip.getTag() instanceof android.animation.ValueAnimator)((android.animation.ValueAnimator)selectedChip.getTag()).cancel();
                    selectedChip.setTranslationX(chip.getLeft());
                    selectedChip.setScaleX(1);selectedChip.setScaleY(1);choice.invalidate();
                }
                highlighted=type;
            }
            String title(){
                String raw=input.getText().toString().trim();
                if(organized()||keepSource)return input.getText().toString();
                if(raw.isEmpty()||titleOverride)return raw;
                if(type==NOTE)return !fresh||type!=parsed.type||one?raw:parsed.title;
                if(!fresh&&type==item.type&&raw.equals(item.title))return raw;
                return type==parsed.type?parsed.title:Parser.forCategory(raw,type,base).title;
            }
            void editSuggestedTitle(){
                if(type==NOTE||proposal!=null||showBatch)return;
                String result=title();
                if(result.isEmpty())return;
                // Keep the extracted metadata; the title is now literal editable text.
                titleOverride=true;fixed=true;manualDay=true;manualTime=true;manualCost=true;
                input.setText(result);input.setSelection(input.length());update();keyboard(input);
            }
            void update(){
                String typed=input.getText().toString();
                LocalDate anchor=(tab==0||tab==3)&&Parser.DAY.matcher(typed).find()?today:base;
                parsed=new Parser(typed,anchor);
                if(fixed&&type!=NOTE&&parsed.type!=type&&!titleOverride)
                    parsed=Parser.forCategory(typed,type,anchor);
                batch=fresh&&!organized()&&!titleOverride?Batch.parse(typed,anchor):Collections.emptyList();
                showBatch=!batch.isEmpty()&&!one&&!fixed&&!manualTime&&!manualCost&&!manualDay;
                batchPanel.setVisibility(showBatch?View.VISIBLE:View.GONE);
                segments.setVisibility(showBatch?View.GONE:View.VISIBLE);
                when.setVisibility(showBatch?View.GONE:View.VISIBLE);
                if(showBatch){
                    entryFooter.setVisibility(View.GONE);
                    proposal=null;
                    details.select(NOTE);preview.setVisibility(View.GONE);
                    suggestions();split.setVisibility(View.VISIBLE);
                    split.setText("하나의 메모로 기록");
                    save.setText("기록 "+batch.size()+"개 확인");
                    return;
                }
                if(!fixed)type=parsed.type;
                boolean showOrganizer=NoteSummary.supportsToggle(type);
                summarySlot.setVisibility(showOrganizer?View.VISIBLE:View.GONE);
                if(!manualDay)date=parsed.date;
                boolean compact=organized();
                input.setVisibility(compact?View.GONE:View.VISIBLE);
                organizedText.setVisibility(compact?View.VISIBLE:View.GONE);

                detailGap.setVisibility(type==NOTE?View.GONE:View.VISIBLE);
                if(!manualTime)clock=parsed.time;
                if(!manualCost){writing=true;price.setText(parsed.cost>0?""+parsed.cost:"");writing=false;}
                if(compact)NoteStyle.apply(MainActivity.this,organizedText,summary);
                for(int i=0;i<4;i++)chips[i].setSelected(i==type);
                if(highlighted!=type)move(true);
                if(input.length()==0)input.setHint(!fixed?hint:type==COST?"사용처 또는 품목":type==TASK?"할 일 입력":type==EVENT?"일정 이름과 시간":"메모 입력");
                when.removeAllViews();
                TextView day=action(date.getYear()==today.getYear()?date.format(dateFmt):date.toString(),ACCENT,()->{
                    GlassPrompt.date(MainActivity.this,date,value->{date=value;manualDay=true;if(organized())summarize(false);update();});
                });
                day.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);pad(day,3,6);
                when.addView(day,flex());
                if(showOrganizer&&(summarySlot.getChildCount()==0||summarySlot.getChildAt(0).isSelected()!=compact)){
                    summarySlot.removeAllViews();
                    summarySlot.addView(NoteStyle.button(MainActivity.this,compact,this::toggleSummary),
                            new FrameLayout.LayoutParams(WRAP,WRAP));
                }
                proposal=type!=EVENT||titleOverride||compact?null:parsed.pair!=null?parsed.pair:fresh?null:Parser.recover(clock,input.getText().toString().trim());
                if(!batch.isEmpty()){
                    proposal=null;split.setText("기록 "+batch.size()+"개로 나누기");split.setVisibility(View.VISIBLE);
                }else{
                    split.setText("일정 2개로 나누기");
                    split.setVisibility(!fresh&&proposal!=null?View.VISIBLE:View.GONE);
                }
                Reminder config=Alerts.rule(MainActivity.this,rule);
                details.select(clock.isEmpty()&&proposal==null&&type!=COST?NOTE:type);
                String status=config.summary();
                if(config.enabled&&!clock.isEmpty()&&proposal==null&&config.next(date,clock,System.currentTimeMillis(),ZoneId.systemDefault())==0)
                    status="알림 시각 지남";
                else if(config.enabled&&(!clock.isEmpty()||proposal!=null)&&!Alerts.allowed(MainActivity.this))status="권한 필요 · "+status;
                alarmSummary.setText(CalendarLink.externalAlarm(MainActivity.this,item.id)?"캘린더에서 알림":status);
                if(proposal==null&&(type==EVENT||type==TASK)){
                    when.addView(action(clock.isEmpty()?"시간 추가":clock,ACCENT,()->{
                        LocalTime time=clock.isEmpty()?LocalTime.now():LocalTime.parse(clock);
                        GlassPrompt.time(MainActivity.this,time,value->{clock=value.toString();manualTime=true;if(organized())summarize(false);update();});
                    }));
                    if(!clock.isEmpty()){
                        View clear=icon("닫기",MUTED,18,()->{clock="";manualTime=true;if(organized())summarize(false);update();});
                        clear.setContentDescription("시간 삭제");when.addView(clear,lp(dp(44),dp(44)));
                    }
                }
                save.setText(fresh&&proposal!=null?"일정 2개 확인":!fresh&&proposal!=null?"하나로 저장":"저장");
                String result=title();
                if(type==COST)details.icon.bind(compact?summary:result,amount(price.getText().toString()),iconKey,
                    value->{iconKey=value;update();});
                boolean transformed=type!=NOTE&&!titleOverride&&!result.isEmpty()&&!result.equals(typed.trim());
                // Multi-event proposals stay in their original separate detail row.
                boolean showTitle=proposal==null&&transformed;
                entryFooter.setVisibility(showOrganizer||showTitle?View.VISIBLE:View.GONE);
                titlePreview.setVisibility(showTitle?View.VISIBLE:View.INVISIBLE);
                if(showTitle)titlePreview.setText("저장 제목  ·  "+result+"  ✎");
                titlePreview.setClickable(showTitle);
                titlePreview.setContentDescription(showTitle?"저장 제목 수정":null);
                preview.setVisibility(proposal!=null?View.VISIBLE:View.GONE);
                if(proposal!=null){
                    String first=proposal.titles[0],second=proposal.titles[1];
                    String times=proposal.display(0)+" · "+proposal.display(1);
                    preview.setText(first.equals(second)?first+"  ·  "+times:proposal.display(0)+" "+first+"  ·  "+proposal.display(1)+" "+second);
                    if(proposal.until)day.setText(date.format(dateFmt)+"까지");
                }

            }
            void save(){
                if(showBatch){reviewBatch();return;}
                if(fresh&&proposal!=null){review(proposal,null,date,dialog,rule);return;}
                String sourceTitle=title();
                if(sourceTitle.trim().isEmpty()){input.setError("내용을 적어주세요.");return;}
                long cost=type==COST?amount(price.getText().toString()):0;
                if(type==COST&&cost==0){price.setError("1원 이상 금액을 입력하세요.");price.requestFocus();return;}
                item.noteSummary=organized()?summary:"";
                item.iconKey=type==COST?iconKey:"";
                item.rule=type==EVENT||type==TASK?rule:"";item.type=type;item.title=sourceTitle;item.day=date;item.cost=cost;
                item.time=type==TASK||type==EVENT?clock:"";item.done=type==TASK&&item.done;
                db.write(item);if(tab==3)selected=date;
                if(fresh)finishDraft();
                dialog.setOnDismissListener(ignored->{
                    if(!isFinishing()&&!isDestroyed())RecordMotion.refresh(MainActivity.this,item.id,false);
                });
                dialog.dismiss();afterSave(item);
                if(!date.equals(base)||tab==2&&fresh)toast(date.format(dateFmt)+"에 저장했어요.");
            }
        }
        Editor ui=new Editor();tap(alarm,ui::settings);tap(titlePreview,ui::editSuggestedTitle);
        tap(organizedText,()->{if(ui.organized()){ui.toggleSummary();keyboard(input);}});
        choice.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)ui.move(false);});
        for(int k=0;k<4;k++){
            int n=k;TextView chip=action(labels[k],MUTED,()->ui.category(n));
            pad(chip,1,6);chip.setMinHeight(dp(40));ui.chips[k]=chip;choice.addView(chip,flex());
        }
        watch(input,ui::update);watch(price,()->{if(!ui.writing){ui.manualCost=true;if(ui.organized())ui.summarize(false);ui.update();}});ui.update();
        tap(split,()->{
            if(ui.showBatch){ui.one=true;ui.fixed=true;ui.type=NOTE;ui.update();}
            else if(!ui.batch.isEmpty())ui.reviewBatch();
            else if(ui.proposal!=null)review(ui.proposal,old,ui.date,dialog,ui.rule);
        });
        tap(save,ui::save);save.setBackground(tintedGlass(FILL,25));gap(panel,6);panel.addView(save,lp(MATCH,dp(51)));
        if(!fresh){
            LinearLayout buttons=box(true);
            buttons.addView(action(item.saved?"보관 해제":"보관함으로",ACCENT,()->{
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
        if(code==AlertSheet.PICK_FULL_SOUND&&result==RESULT_OK&&alertSheet!=null){alertSheet.soundPicked(i);return;}
        if(code==17&&result==RESULT_OK&&i!=null){
            ArrayList<String> data=i.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(data!=null&&!data.isEmpty())edit(null,appendDraft(data.get(0)));
        }
    }
}
