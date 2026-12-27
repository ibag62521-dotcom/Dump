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
    static final int MATCH=-1, WRAP=-2, WHITE=0xffffffff, LINE=0xffdee5f3;
    static final String[] tabs={"홈","인박스","보관함","캘린더"};
    static final Interpolator ease=new PathInterpolator(.2f,.85f,.22f,1);
    static final Interpolator spring=new PathInterpolator(.23f,1.23f,.39f,1);
    final DateTimeFormatter dateFmt=DateTimeFormatter.ofPattern("M월 d일 EEEE",Locale.KOREAN);
    Records db;
    FrameLayout root,nav;
    LinearLayout body,screen;
    ScrollView scroll;
    View indicator;
    LocalDate selected=LocalDate.now(), today=LocalDate.now();
    int tab;
    String draft="";
    EditText activeInput;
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
    TextView text(String s,float size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setLetterSpacing(-.025f);t.setIncludeFontPadding(false);t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    void gap(LinearLayout l,int n){l.addView(new Space(this),lp(MATCH,dp(n)));}
    void line(LinearLayout l){View v=new View(this);v.setBackgroundColor(LINE);l.addView(v,lp(MATCH,Math.max(1,dp(.6f))));}
    void tap(View v,Runnable action){
        v.setOnClickListener(a->action.run());
        v.setOnTouchListener((a,e)->{
            int k=e.getActionMasked();
            if(k==0||k==1||k==3){
                float f=k==0?.965f:1f;
                a.animate().scaleX(f).scaleY(f).setDuration(k==0?90:270).setInterpolator(k==0?ease:spring).start();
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
    void glass(View v,int r){
        GradientDrawable d=round(0xfaffffff,r);d.setStroke(dp(1),0xffeef3ff);v.setBackground(d);
        v.setElevation(dp(6));if(android.os.Build.VERSION.SDK_INT>=28){v.setOutlineAmbientShadowColor(0xff7492d4);v.setOutlineSpotShadowColor(0xff8ea4cd);}
    }
    void enter(View v,float y){
        v.setAlpha(0);v.setTranslationY(dp(y));
        v.animate().alpha(1).translationY(0).setDuration(320).setInterpolator(ease).start();
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        db=new Records(this);
        if(state!=null){tab=state.getInt("tab");selected=LocalDate.parse(state.getString("selected"));draft=state.getString("draft","");}
        Window win=getWindow();
        win.setStatusBarColor(Color.TRANSPARENT);win.setNavigationBarColor(Color.TRANSPARENT);
        win.getDecorView().setSystemUiVisibility(0x00002000|0x10|0x400|0x100|0x200);
        root=new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{WHITE,0xfff5f8ff,0xfff3f6fe}));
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
        header.addView(new Space(this),flex());header.addView(icon("검색",INK,26,this::search),lp(dp(48),dp(48)));
        screen.addView(header,lp(MATCH,WRAP));
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        body=box(false);scroll.addView(body,new ScrollView.LayoutParams(MATCH,WRAP));
        screen.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
        LinearLayout quick=box(true);glass(quick,30);pad(quick,5,3);
        TextView prompt=text("빠른 기록",17,MUTED,true);pad(prompt,16,8);
        quick.addView(prompt,flex());View div=new View(this);div.setBackgroundColor(LINE);quick.addView(div,lp(dp(1),dp(23)));
        quick.addView(icon("마이크",BLUE,26,this::voice),lp(dp(53),dp(48)));
        tap(quick,()->edit(null,draft));screen.addView(quick,lp(MATCH,WRAP));gap(screen,12);
        nav=new FrameLayout(this);glass(nav,33);pad(nav,5,5);screen.addView(nav,lp(MATCH,dp(67)));
        nav.addOnLayoutChangeListener((v,l,t,r,b,a,c,d,e)->{if(r-l!=d-a)moveTab(false);});
        indicator=new View(this);indicator.setBackground(round(PALE,30));nav.addView(indicator,new FrameLayout.LayoutParams(1,MATCH));
        drawTabs();render(false);
        if(state==null&&Intent.ACTION_SEND.equals(getIntent().getAction())){
            String shared=getIntent().getStringExtra(Intent.EXTRA_TEXT);
            if(shared!=null)root.post(()->edit(null,shared));
        }else if(state!=null&&state.getBoolean("editing"))root.post(()->edit(null,draft));
    }
    void moveTab(boolean animate){
        int span=(nav.getWidth()-dp(10))/4;
        if(span<1)return;
        if(indicator.getLayoutParams().width!=span){indicator.getLayoutParams().width=span;indicator.requestLayout();}
        indicator.animate().cancel();
        if(animate)indicator.animate().translationX(tab*span).setDuration(340).setInterpolator(spring).start();
        else indicator.setTranslationX(tab*span);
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
    protected void onResume(){super.onResume();if(!today.equals(LocalDate.now())){today=LocalDate.now();render(false);}}
    protected void onDestroy(){db.close();super.onDestroy();}
    void render(boolean animate){
        body.removeAllViews();gap(body,16);
        if(tab==0)home();
        else if(tab==3)calendar();
        else{
            heading(tabs[tab],"");
            List<Item> items=db.read("saved=?", "id DESC",tab==1?"0":"1");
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
        TextView hint=text(s,15,MUTED,false);pad(hint,6,16);l.addView(hint,lp(MATCH,WRAP));
    }
    void section(String title,String sub){
        gap(body,20);LinearLayout h=box(true);pad(h,4,2);h.addView(text(title,21,INK,true),flex());
        h.addView(text(sub,16,BLUE,true));body.addView(h,lp(MATCH,WRAP));gap(body,4);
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
        FrameLayout card=new FrameLayout(this);card.addView(new Waves(this),new FrameLayout.LayoutParams(MATCH,MATCH));
        LinearLayout info=box(false);info.setGravity(Gravity.CENTER_VERTICAL);pad(info,21,17);
        info.addView(text(focus==null?"오늘 일정":focus.time.isEmpty()?"하루 종일":focus.time,focus==null||focus.time.isEmpty()?28:47,WHITE,true));
        gap(info,5);TextView caption=text(focus==null?"＋  새 일정 추가":focus.title,focus==null?18:23,WHITE,true);
        caption.setMaxLines(2);caption.setEllipsize(TextUtils.TruncateAt.END);info.addView(caption,lp(MATCH,WRAP));
        info.setMinimumHeight(dp(156));card.addView(info,new FrameLayout.LayoutParams(MATCH,WRAP));
        tap(card,()->edit(focus,focus==null?"일정 ":""));body.addView(card,lp(MATCH,WRAP));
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
            FrameLayout dot=new FrameLayout(this);GradientDrawable d=round(i.done?BLUE:0,14);d.setStroke(dp(2),BLUE);dot.setBackground(d);
            if(i.done)dot.addView(new Symbol(this,"완료",WHITE));
            check.addView(dot,new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));
            tap(check,()->{
                i.done=!i.done;db.write(i);check.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                dot.removeAllViews();d.setColor(i.done?BLUE:0);
                if(i.done)dot.addView(new Symbol(this,"완료",WHITE));
                dot.setScaleX(.65f);dot.setScaleY(.65f);
                dot.animate().scaleX(1).scaleY(1).setDuration(220).setInterpolator(spring).withEndAction(()->{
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
        tap(l,()->{if(dialog!=null)dialog.dismiss();edit(i,"");});
        parent.addView(l,lp(MATCH,WRAP));line(parent);
    }
    void calendar(){
        LinearLayout bar=box(true);
        bar.addView(text(selected.getYear()+"년 "+selected.getMonthValue()+"월",24,INK,true),flex());
        bar.addView(action("오늘",BLUE,()->{selected=today;render(true);}));
        for(int step:new int[]{-1,1})bar.addView(icon(step<0?"이전":"다음",INK,22,()->{selected=selected.plusMonths(step);render(true);}),lp(dp(44),dp(48)));
        body.addView(bar,lp(MATCH,WRAP));gap(body,12);
        LocalDate first=selected.withDayOfMonth(1);Set<LocalDate> days=new HashSet<>();
        for(Item i:db.read("saved=0 AND day>=? AND day<?","day",first.toString(),first.plusMonths(1).toString()))days.add(i.day);
        int offset=first.getDayOfWeek().getValue()%7;
        for(int r=-1;r<(offset+first.lengthOfMonth()+6)/7;r++){
            LinearLayout week=box(true);
            for(int col=0;col<7;col++){
                int day=r*7+col-offset+1;
                LocalDate date=first.plusDays(day-1);boolean visible=day>0&&day<=first.lengthOfMonth();
                boolean active=selected.equals(date);int color=active?WHITE:today.equals(date)?BLUE:col==0?0xffcc4455:INK;
                TextView cell=text(r<0?"일월화수목금토".substring(col,col+1):visible?""+day:"",r<0?13:16,r<0?MUTED:color,active||today.equals(date));
                cell.setGravity(Gravity.CENTER);
                FrameLayout tile=new FrameLayout(this);tile.addView(cell);
                if(visible){
                    if(active)tile.setBackground(round(BLUE,16));
                    if(days.contains(date)){
                        View dot=new View(this);dot.setBackground(round(active?WHITE:BLUE,3));dot.setTranslationY(dp(16));
                        tile.addView(dot,new FrameLayout.LayoutParams(dp(4),dp(4),Gravity.CENTER));
                    }
                    tap(tile,()->{selected=date;render(false);});
                }
                week.addView(tile,new LinearLayout.LayoutParams(0,dp(r<0?28:44),1));
            }
            body.addView(week,lp(MATCH,WRAP));
        }
        section(selected.format(dateFmt),"");
        List<Item> items=onDay(selected);
        if(items.isEmpty())empty(body,"이 날짜에 기록을 추가해보세요.");
        for(Item i:items)row(body,i,false,null);
    }
    Dialog sheet(LinearLayout content){
        Dialog d=new Dialog(this,android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.setDimAmount(.26f);
        w.setGravity(Gravity.BOTTOM);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        ScrollView sc=new ScrollView(this);sc.setBackground(round(0xfff7f9ff,26));sc.setClipToOutline(true);
        sc.addView(content);pad(content,18,16);d.setContentView(sc);d.setCanceledOnTouchOutside(true);
        d.show();w.setLayout(Math.min(dp(620),getResources().getDisplayMetrics().widthPixels),WRAP);enter(sc,38);
        return d;
    }
    EditText field(String hint,String initial){
        EditText e=new EditText(this);e.setTextSize(17);e.setTextColor(INK);e.setHintTextColor(MUTED);
        e.setBackground(round(WHITE,16));e.setHint(hint);e.setText(initial);pad(e,14,13);e.setSelection(initial.length());return e;
    }
    void keyboard(EditText e){
        e.requestFocus();e.postDelayed(()->{if(e.isAttachedToWindow())getSystemService(InputMethodManager.class).showSoftInput(e,InputMethodManager.SHOW_IMPLICIT);},170);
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
        watch(q,find);find.run();keyboard(q);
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
        panel.addView(choice,lp(MATCH,WRAP));gap(panel,9);
        panel.addView(when,lp(MATCH,WRAP));
        EditText price=field("금액 (원)",item.cost==0?"":""+item.cost);price.setInputType(InputType.TYPE_CLASS_NUMBER);
        panel.addView(price,lp(MATCH,WRAP));gap(panel,9);
        TextView preview=text("",14,MUTED,false);pad(preview,3,6);preview.setMaxLines(3);preview.setEllipsize(TextUtils.TruncateAt.END);
        panel.addView(preview,lp(MATCH,WRAP));gap(panel,8);
        Dialog dialog=sheet(panel);
        if(fresh){activeInput=input;draft=start;}
        dialog.setOnDismissListener(d->{if(activeInput==input)activeInput=null;});
        top.addView(icon("닫기",MUTED,24,dialog::dismiss),lp(dp(44),dp(44)));
        class Editor {
            int type=item.type;
            LocalDate date=fresh?base:item.day;
            String clock=item.time;
            boolean fixed=!fresh,manualDay=!fresh,manualTime=!fresh,manualCost=!fresh,writing;
            Parser parsed;
            TextView[] chips=new TextView[4];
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
                    chips[i].setBackground(round(i==type?BLUE:0,18));chips[i].setTextColor(i==type?WHITE:MUTED);chips[i].setSelected(i==type);
                }
                price.setVisibility(type==COST?View.VISIBLE:View.GONE);
                when.removeAllViews();
                TextView day=action(date.getYear()==today.getYear()?date.format(dateFmt):date.toString(),BLUE,()->{
                    new DatePickerDialog(MainActivity.this,(v,y,m,d)->{date=LocalDate.of(y,m+1,d);manualDay=true;update();},date.getYear(),date.getMonthValue()-1,date.getDayOfMonth()).show();
                });
                when.addView(day,flex());
                if(type==EVENT||type==TASK){
                    when.addView(action(clock.isEmpty()?"시간 추가":clock,BLUE,()->{
                        LocalTime time=clock.isEmpty()?LocalTime.now():LocalTime.parse(clock);
                        new TimePickerDialog(MainActivity.this,(v,h,m)->{clock=String.format(Locale.ROOT,"%02d:%02d",h,m);manualTime=true;update();},time.getHour(),time.getMinute(),true).show();
                    }));
                    if(!clock.isEmpty())when.addView(icon("닫기",MUTED,18,()->{clock="";manualTime=true;update();}),lp(dp(40),dp(44)));
                }
                preview.setText(title().isEmpty()?"날짜와 금액을 적으면 자동으로 분류해요.":labels[type]+"  ·  "+title());
            }
            void save(){
                if(title().isEmpty()){input.setError("내용을 적어주세요.");return;}
                long cost=type==COST?amount(price.getText().toString()):0;
                if(type==COST&&cost==0){price.setError("1원 이상 금액을 입력하세요.");price.requestFocus();return;}
                item.type=type;item.title=title();item.day=date;item.cost=cost;
                item.time=type==TASK||type==EVENT?clock:"";item.done=type==TASK&&item.done;
                db.write(item);if(tab==3)selected=date;
                draft="";dialog.dismiss();render(true);
                if(!date.equals(today)||tab==2&&fresh)toast(date.format(dateFmt)+"에 저장했어요.");
            }
        }
        Editor ui=new Editor();choice.setBackground(round(0xffedf1fc,20));pad(choice,3,3);
        for(int k=0;k<4;k++){
            int n=k;TextView chip=action(labels[k],MUTED,()->{ui.fixed=true;ui.type=n;ui.update();});
            pad(chip,1,6);chip.setMinHeight(dp(40));ui.chips[k]=chip;choice.addView(chip,flex());
        }
        watch(input,ui::update);watch(price,()->{if(!ui.writing)ui.manualCost=true;});ui.update();
        TextView save=action("저장",WHITE,ui::save);save.setBackground(round(BLUE,25));panel.addView(save,lp(MATCH,dp(51)));
        if(!fresh){
            LinearLayout buttons=box(true);
            buttons.addView(action(item.saved?"보관 해제":"보관함으로",BLUE,()->{item.saved=!item.saved;db.write(item);dialog.dismiss();render(false);}),flex());
            buttons.addView(action("삭제",0xffc83445,()->new AlertDialog.Builder(this).setTitle("기록을 삭제할까요?").setNegativeButton("취소",null)
                .setPositiveButton("삭제",(d,k)->{db.remove(item);dialog.dismiss();render(false);}).show()),flex());
            panel.addView(buttons,lp(MATCH,WRAP));
        }else keyboard(input);
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    void voice(){
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ko-KR");i.putExtra(RecognizerIntent.EXTRA_PROMPT,"무엇을 기록할까요?");
        try{startActivityForResult(i,17);}catch(ActivityNotFoundException e){toast("음성 인식 앱이 없어 키보드로 입력합니다.");edit(null,"");}
    }
    protected void onActivityResult(int code,int result,Intent i){
        super.onActivityResult(code,result,i);
        if(code==17&&result==RESULT_OK&&i!=null){
            ArrayList<String> data=i.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(data!=null&&!data.isEmpty())edit(null,data.get(0));
        }
    }
}
