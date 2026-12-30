package app.isol.dump;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.util.SizeF;
import android.os.Build;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import app.isol.dump.Records.Item;
import static app.isol.dump.R.id.*;
import static app.isol.dump.Parser.*;

public class Widgets extends AppWidgetProvider {
    public static final class Quick extends Widgets {}
    public static final class Bar extends Widgets {}
    public static final class Next extends Widgets {}
    public static final class Tasks extends Widgets {}
    public static final class Spend extends Widgets {}
    public static final class Today extends Widgets {}
    public static final class Month extends Widgets {}
    static final Class<?>[] types={Quick.class,Bar.class,Next.class,Tasks.class,Spend.class,Today.class,Month.class};
    static final String[] names={"빠른 기록","글과 음성","다음 일정","할 일","오늘 지출","오늘 일정","월간 달력"};
    static final int[] cols={1,4,2,2,2,4,4},rows={1,1,1,2,2,2,4};
    static final String OPEN="app.isol.dump.WIDGET",TAP="app.isol.dump.CHECK";
    static void refresh(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        for(int k=0;k<types.length;k++){
            int[] ids=m.getAppWidgetIds(new ComponentName(c,types[k]));
            if(ids.length>0)update(c,m,k,ids);
        }
    }
    public void onUpdate(Context c,AppWidgetManager m,int[] ids){update(c,m,Arrays.asList(types).indexOf(getClass()),ids);}
    public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){onUpdate(c,m,new int[]{id});}
    public void onReceive(Context c,Intent in){
        if(TAP.equals(in.getAction())){
            try(Records db=new Records(c)){
                Item i=db.find(in.getLongExtra("id",0));
                if(i!=null&&!i.saved&&i.type==TASK){
                    boolean target=in.getBooleanExtra("done",!i.done);
                    if(i.done!=target){i.done=target;db.write(i);}
                    else refresh(c);
                }else refresh(c);
            }
        }else super.onReceive(c,in);
    }
    static void update(Context c,AppWidgetManager m,int k,int[] ids){
        try(Records db=new Records(c)){
            for(int id:ids){
                Bundle b=m.getAppWidgetOptions(id);
                boolean landscape=c.getResources().getConfiguration().orientation==2;
                int w=b.getInt(landscape?AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH:AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
                int h=b.getInt(landscape?AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT:AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
                if((k==3||k==4||k==5||k==6)&&Build.VERSION.SDK_INT>=31){
                    ArrayList<SizeF> sizes=b.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
                    if(sizes!=null&&!sizes.isEmpty()&&sizes.size()<=2){
                        Map<SizeF,RemoteViews> views=new LinkedHashMap<>();
                        for(SizeF size:sizes)if(size.getWidth()>0&&size.getHeight()>0)
                            views.put(size,new Tile(c,db,k,Math.round(size.getWidth()),Math.round(size.getHeight())).r);
                        if(!views.isEmpty()){m.updateAppWidget(id,new RemoteViews(views));continue;}
                    }
                }
                m.updateAppWidget(id,new Tile(c,db,k,w>0?w:cols[k]*72,h>0?h:rows[k]*68).r);
            }
        }
    }
    static void open(MainActivity a,Intent i){
        String key=i.getStringExtra("action");
        if(key==null)return;
        if(key.equals("edit")){a.openReminder(i);return;}
        a.root.post(()->{
            if(a.isDestroyed()||a.isFinishing())return;
            // A widget always represents today, even when the app was on a different day.
            if(!key.equals("month")){
                a.homeDay=a.today=LocalDate.now();a.tab=0;
                a.drawTabs();a.moveTab(false);a.render(false);a.scroll.scrollTo(0,0);
            }
            switch(key){
                case "home":break;
                case "voice":a.voice();break;
                case "quick":a.edit(null,a.draft);break;
                case "event":a.edit(null,"",EVENT);break;
                case "task":a.edit(null,"",TASK);break;
                case "cost":a.edit(null,"",COST);break;
                case "month":a.tab=3;a.selected=LocalDate.now();a.drawTabs();a.moveTab(false);a.render(false);break;
            }
        });
    }
    static class Tile {
        final Context c;
        final Records db;
        final RemoteViews r;
        final Palette p;
        final boolean night;
        final int ink,tint,muted;
        final LocalDate date=LocalDate.now();
        final int w,h;
        int dp(int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
        PendingIntent intent(String key,long n){
            boolean check="check".equals(key)||"uncheck".equals(key);
            Intent i=new Intent(c,check?Tasks.class:MainActivity.class).setAction(check?TAP:OPEN)
                .setData(Uri.parse("dump://widgets/"+key+"/"+n)).putExtra("note",n).putExtra("id",n).putExtra("action",key);
            if(check)i.putExtra("done","check".equals(key));
            return check?PendingIntent.getBroadcast(c,1,i,Alerts.FLAGS):PendingIntent.getActivity(c,1,i,Alerts.FLAGS);
        }
        void symbol(int id,String name,String desc,String key,int color){
            Bitmap bm=Bitmap.createBitmap(72,72,Bitmap.Config.ARGB_8888);
            Canvas g=new Canvas(bm);g.scale(3,3);
            Paint q=new Paint(3);q.setStyle(Paint.Style.STROKE);q.setStrokeCap(Paint.Cap.ROUND);q.setStrokeJoin(Paint.Join.ROUND);
            q.setStrokeWidth(2);q.setColor(color);g.drawPath(Art.parse(Art.paths.get(name)),q);
            r.setImageViewBitmap(id,bm);r.setViewVisibility(id,View.VISIBLE);r.setContentDescription(id,desc);
            r.setOnClickPendingIntent(id,intent(key,0));
        }
        void title(String s,int size,int color){
            r.setTextViewText(label,s);r.setTextColor(label,color);r.setTextViewTextSize(label,TypedValue.COMPLEX_UNIT_SP,size);
        }
        void sub(String s,int size,int color){
            r.setViewVisibility(detail,View.VISIBLE);r.setTextViewText(detail,s);r.setTextColor(detail,color);r.setTextViewTextSize(detail,TypedValue.COMPLEX_UNIT_SP,size);
        }
        Bitmap card(boolean wave){
            float scale=Math.min(2f,680f/Math.max(w,h));
            Bitmap bm=Bitmap.createBitmap(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)),Bitmap.Config.ARGB_8888);
            Canvas g=new Canvas(bm);g.scale(scale,scale);
            Paint q=new Paint(3);
            int[] shades=wave?p.wave(night):night?new int[]{p.tint(0xf535272b),p.tint(0xf01e1a20)}:new int[]{0xfaffffff,p.tint(0xefffe8ea)};
            q.setShader(new LinearGradient(0,0,w,h,shades,null,Shader.TileMode.CLAMP));
            // Keep the bitmap full bleed. The host cuts the actual measured widget
            // once, so fitXY never stretches the corners or intersects a second mask.
            g.drawPaint(q);q.setShader(null);
            if(wave&&w>80){
                for(int j=0;j<4;j++){
                    float y=h*(.23f+j*.11f);
                    Path path=new Path();path.moveTo(w*.36f,h*1.4f);
                    path.cubicTo(w*.63f,y,w*.69f,h*1.22f,w*.9f,y);path.quadTo(w*.96f,y-h*.14f,w*1.13f,y-h*.18f);
                    path.lineTo(w*1.15f,h*1.5f);path.close();
                    q.setStyle(Paint.Style.FILL);q.setColor(0x1cffffff);g.drawPath(path,q);
                    q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(.65f);q.setColor(0x96ffffff);g.drawPath(path,q);
                }
            }
            return bm;
        }
        void entry(Item i,boolean task){
            RemoteViews row=new RemoteViews(c.getPackageName(),R.layout.dump_widget_line);
            row.setTextViewText(time,task?(i.done?"✓":"○"):i.time.isEmpty()?"종일":i.time);
            row.setTextColor(time,tint);
            String caption=i.displayTitle();
            row.setTextViewText(name,caption);row.setTextColor(name,i.done?muted:ink);
            row.setOnClickPendingIntent(line,intent(task?(i.done?"uncheck":"check"):"edit",i.id));
            row.setContentDescription(line,caption+(task?(i.done?" 완료 해제":" 완료하기"):" "+i.time));
            r.addView(lines,row);
        }
        Tile(Context c,Records db,int k,int width,int height){
            this.c=c;this.db=db;w=width;h=height;p=Palette.current(c);
            int mode=c.getSharedPreferences("MainActivity",0).getInt("appearance",0);
            night=mode==2||(mode==0&&(c.getResources().getConfiguration().uiMode&48)==32);
            ink=night?0xfffffcfd:0xff211b22;tint=p.accent(night);muted=night?0xffd5cbd2:0xff655e66;
            r=new RemoteViews(c.getPackageName(),R.layout.dump_widget);
            r.setImageViewBitmap(backdrop,card(k==0||k==2));
            // Reapplying RemoteViews does not restore XML defaults. Clear optional
            // state on every render, including empty -> populated -> empty.
            r.setViewVisibility(detail,View.GONE);
            r.setTextViewText(detail,"");
            r.removeAllViews(lines);
            int inset=dp(w<190?12:17);
            r.setViewPadding(stack,inset,0,dp(w<190?7:12),0);
            r.setOnClickPendingIntent(android.R.id.background,intent(new String[]{"quick","quick","event","home","home","month","month"}[k],0));
            String today=date.toString();
            if(k==0){
                r.setViewVisibility(stack,View.GONE);symbol(quick_add,"추가","빠른 기록","quick",Color.WHITE);
            }else if(k==1){
                title("빠른 기록",16,ink);symbol(left,"추가","글로 기록","quick",tint);symbol(right,"마이크","음성 기록","voice",tint);
            }else if(k==2){
                List<Item> events=db.read("saved=0 AND type=1 AND done=0 AND (day>? OR (day=? AND time>=?))","day,time,id LIMIT 1",today,today,LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT)));
                // Prefer a timed event today, but do not skip all-day records for a future day.
                if(events.isEmpty()||!events.get(0).day.equals(date)){
                    List<Item> allDay=db.read("saved=0 AND type=1 AND done=0 AND day=? AND time=''","id LIMIT 1",today);
                    if(!allDay.isEmpty())events=allDay;
                }
                if(events.isEmpty()){title("일정 추가",15,Color.WHITE);return;}
                Item i=events.get(0);String when=i.day.equals(date)?"":i.day.equals(date.plusDays(1))?"내일 ":i.day.getMonthValue()+"/"+i.day.getDayOfMonth()+" ";
                title(when+(i.time.isEmpty()?"종일":i.time),when.isEmpty()?20:15,Color.WHITE);sub(i.displayTitle(),13,Color.WHITE);
                r.setOnClickPendingIntent(android.R.id.background,intent("edit",i.id));
            }else if(k==4){
                List<Item> all=db.read("saved=0 AND type=3 AND day=?","id DESC",today);long total=0;
                for(Item i:all)total+=i.cost;
                title("오늘 지출",13,tint);symbol(right,"추가","지출 추가","cost",tint);
                sub(won(total),total>999999?15:19,ink);
                if(!all.isEmpty()&&h>=107){
                    Item i=all.get(0);i.time="최근";entry(i,false);
                }
            }else if(k==6){
                title(date.getMonthValue()+"월",w<220?17:21,ink);symbol(right,"추가","일정 추가","event",tint);calendar();
            }else{
                boolean task=k==3;
                List<Item> list=db.read("saved=0 AND type="+(task?TASK:EVENT)+" AND day=?","done,time,id",today);
                int capacity=Math.min(8,Math.max(1,(h-39)/37)),remaining=Math.max(0,list.size()-capacity);
                title((task?"할 일":"오늘 일정")+(remaining>0?"  +"+remaining:""),15,tint);
                symbol(right,"추가",task?"할 일 추가":"일정 추가",task?"task":"event",tint);
                if(list.isEmpty())sub(task?"할 일이 없어요":"일정이 없어요",14,muted);
                for(int j=0;j<Math.min(capacity,list.size());j++)entry(list.get(j),task);
            }
        }
        void calendar(){
            LocalDate start=date.withDayOfMonth(1);
            Set<LocalDate> marked=db.recordedDays(start,start.plusMonths(1));
            int offset=start.getDayOfWeek().getValue()%7,nRows=(offset+start.lengthOfMonth()+6)/7;
            MonthLayout layout=new MonthLayout(w,h,nRows);
            // Align header and grid symmetrically; fill the measured available area
            // instead of stretching a fixed-aspect 700px illustration.
            r.setViewPadding(stack,dp(layout.inset),dp(layout.vertical),dp(layout.inset),dp(layout.vertical));
            r.setViewPadding(heading,dp(9),0,0,0);
            float scale=Math.min(3f,720f/Math.max(layout.gridW,layout.gridH));
            Bitmap bm=Bitmap.createBitmap(Math.max(1,Math.round(layout.gridW*scale)),
                Math.max(1,Math.round(layout.gridH*scale)),Bitmap.Config.ARGB_8888);
            Canvas g=new Canvas(bm);g.scale(scale,scale);
            Paint q=new Paint(Paint.ANTI_ALIAS_FLAG);q.setTextAlign(Paint.Align.CENTER);q.setTextSize(layout.weekFont);
            Paint.FontMetrics fm=q.getFontMetrics();float weekBase=layout.y0+layout.weekH*.5f-(fm.ascent+fm.descent)*.5f;
            for(int d=0;d<7;d++){
                q.setColor(d==0?tint:muted);g.drawText("일월화수목금토".substring(d,d+1),layout.x(d),weekBase,q);
            }
            q.setTextSize(layout.dayFont);q.setTypeface(Typeface.DEFAULT_BOLD);
            fm=q.getFontMetrics();float baseOffset=-(fm.ascent+fm.descent)*.5f;
            for(int i=0;i<start.lengthOfMonth();i++){
                int pos=offset+i,col=pos%7,row=pos/7;
                float x=layout.x(col),y=layout.center(row);
                boolean on=i+1==date.getDayOfMonth();
                if(on){q.setColor(p.solid(night));g.drawRoundRect(x-layout.todayHalfW,y-layout.radius,x+layout.todayHalfW,y+layout.radius,layout.radius,layout.radius,q);}
                q.setColor(on?Color.WHITE:col==0?tint:ink);
                String number=Integer.toString(i+1);
                if(on){
                    // Optical centering of the painted glyphs, not the font's
                    // larger ascent/descent box, keeps the number inside the pill.
                    Rect bounds=new Rect();q.setTextAlign(Paint.Align.LEFT);
                    q.getTextBounds(number,0,number.length(),bounds);
                    g.drawText(number,x-(bounds.left+bounds.right)*.5f,y-(bounds.top+bounds.bottom)*.5f,q);
                    q.setTextAlign(Paint.Align.CENTER);
                }else g.drawText(number,x,y+baseOffset,q);
                if(marked.contains(start.plusDays(i))){q.setColor(tint);g.drawCircle(x,layout.dot(row),layout.dotRadius,q);}
            }
            r.setViewVisibility(grid,View.VISIBLE);r.setImageViewBitmap(grid,bm);r.setContentDescription(grid,date.getMonthValue()+"월 달력 열기");
        }
    }
}
