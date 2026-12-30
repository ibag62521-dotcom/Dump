package app.isol.dump;

import android.content.*;
import android.database.DatabaseUtils;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import static app.isol.dump.MainActivity.*;

final class CalendarSettings {
    final MainActivity a;
    final SharedPreferences prefs;
    final MotionSheet dialog;
    final LinearLayout body;
    String target;
    List<CalendarLink.Target> options=Collections.emptyList();
    boolean two,tasks,prior,alarms;
    CalendarSettings(MainActivity a){
        this.a=a;prefs=CalendarLink.prefs(a);
        target=prefs.getString("target","");two=prefs.getBoolean("two",true);
        tasks=prefs.getBoolean("tasks",false);alarms=prefs.getBoolean("alarms",false);
        prior=prefs.getLong("cutoff",-1)==0&&!target.isEmpty();
        LinearLayout outer=a.box(false),top=a.box(true);
        top.addView(a.text("캘린더 연동",23,a.INK,true),a.flex());
        outer.addView(top,a.lp(MATCH,WRAP));body=a.box(false);outer.addView(body,a.lp(MATCH,WRAP));
        dialog=a.sheet(outer);
        top.addView(a.icon("닫기",a.MUTED,23,dialog::dismiss),a.lp(a.dp(44),a.dp(44)));
        if(!CalendarLink.allowed(a)){
            note("선택한 캘린더에 일정을 저장하고 변경 내용을 가져오려면 캘린더 읽기와 쓰기 권한이 필요해요.");
            button("권한 허용",true,()->{dialog.dismiss();a.requestPermissions(new String[]{CalendarLink.READ,CalendarLink.WRITE},170);});
            if(!target.isEmpty())button("연동 해제",false,this::disconnect);
            return;
        }
        note("캘린더를 찾고 있어요…");
        CalendarLink.queue.execute(()->{
            List<CalendarLink.Target> results=CalendarLink.targets(a);
            CalendarLink.ui.post(()->{if(dialog.isShowing()){options=results;draw();}});
        });
    }
    void note(String text){
        TextView t=a.text(text,14,a.MUTED,false);a.pad(t,6,9);t.setLineSpacing(0,1.14f);body.addView(t,a.lp(MATCH,WRAP));
    }
    void button(String text,boolean primary,Runnable run){
        a.gap(body,9);TextView t=a.action(text,primary?WHITE:a.ACCENT,run);
        t.setBackground(a.tintedGlass(primary?a.FILL:a.FIELD,26));body.addView(t,a.lp(MATCH,WRAP));
    }
    void option(LinearLayout list,String name,String value,boolean on,Runnable click){
        LinearLayout row=a.box(true);a.pad(row,14,10);row.setMinimumHeight(a.dp(54));
        String icon=name.equals("양방향 동기화")?"다시":name.equals("할 일 포함")?"할 일":
            name.equals("기존 기록도 보내기")?"인박스":name.equals("캘린더에서 알림 받기")?"알림 설정":"캘린더";
        row.addView(new Art.Symbol(a,icon,on?a.ACCENT:a.MUTED),a.lp(a.dp(19),a.dp(19)));
        row.addView(new Space(a),a.lp(a.dp(9),1));
        LinearLayout title=a.box(false);title.addView(a.text(name,16,a.INK,true),a.lp(MATCH,WRAP));
        if(!value.isEmpty()){a.gap(title,3);title.addView(a.text(value,13,a.MUTED,false),a.lp(MATCH,WRAP));}
        row.addView(title,a.flex());
        FrameLayout check=new FrameLayout(a);
        GradientDrawable bg=a.round(on?a.FILL:0,14);if(!on)bg.setStroke(a.dp(1),a.MUTED);
        check.setBackground(bg);
        if(on)check.addView(new Art.Symbol(a,"완료",WHITE),new FrameLayout.LayoutParams(a.dp(17),a.dp(17),Gravity.CENTER));
        row.addView(check,a.lp(a.dp(24),a.dp(24)));row.setSelected(on);a.tap(row,click);
        if(list.getChildCount()>0)a.line(list);list.addView(row,a.lp(MATCH,WRAP));
    }
    LinearLayout group(){
        LinearLayout l=a.box(false);l.setBackground(a.surface(21));body.addView(l,a.lp(MATCH,WRAP));return l;
    }
    void draw(){
        body.removeAllViews();
        String current=prefs.getString("target","");
        boolean same=!target.isEmpty()&&target.equals(current);
        if(!current.isEmpty()){
            long last=prefs.getLong("last",0);
            String error=prefs.getString("error","");
            note(!error.isEmpty()?error:last==0?"연결 준비 중":"마지막 동기화  ·  "+android.text.format.DateFormat.format("M월 d일 HH:mm",last));
        }else note("저장할 캘린더를 선택하세요. 공유 캘린더라면 다른 사람에게도 일정이 보여요.");
        if(options.isEmpty())note("쓸 수 있는 캘린더가 없어요. 기기 계정에서 캘린더 동기화를 켜 주세요.");
        LinearLayout calendars=group();boolean valid=false;
        for(CalendarLink.Target t:options){
            boolean picked=t.key.equals(target);valid|=picked;
            option(calendars,t.title,t.account,picked,()->{if(!picked){target=t.key;prior=false;draw();}});
        }
        if(valid){
            a.gap(body,14);LinearLayout flags=group();
            option(flags,"양방향 동기화",two?"연결한 일정의 외부 수정·삭제도 반영":"Dump에서 캘린더로만 전송",two,()->{two=!two;draw();});
            option(flags,"할 일 포함","캘린더에 일정으로 표시",tasks,()->{tasks=!tasks;draw();});
            if(!same||prefs.getLong("cutoff",0)>0)option(flags,"기존 기록도 보내기","보관한 기록과 메모·지출은 제외",prior,()->{prior=!prior;draw();});
            option(flags,"캘린더에서 알림 받기",alarms?"시간이 있는 일정에 정시 알림":"Dump의 알림 설정 사용",alarms,()->{alarms=!alarms;draw();});
            note("Dump에서 삭제하면 연결된 일정도 삭제돼요."+(two?" 캘린더에서 삭제하면 Dump 보관함으로 이동해요.":""));
            button(same?"저장하고 지금 동기화":"연동 시작",true,this::apply);
        }
        if(!current.isEmpty())button("연동 해제",false,this::disconnect);
    }
    void disconnect(){
        prefs.edit().remove("target").remove("last").remove("error").apply();
        CalendarLink.watch(a);Alerts.refresh(a.db,true);dialog.dismiss();a.toast("기존 일정은 유지하고 연결을 해제했어요.");
    }
    void apply(){
        long max=DatabaseUtils.longForQuery(a.db.getReadableDatabase(),"SELECT IFNULL(MAX(id),0) FROM notes",null);
        long cut=prior?0:target.equals(prefs.getString("target",""))?prefs.getLong("cutoff",max):max;
        prefs.edit().putString("target",target).putBoolean("two",two).putBoolean("tasks",tasks)
            .putBoolean("alarms",alarms).putLong("cutoff",cut).remove("error").remove("last").apply();
        CalendarLink.watch(a);Alerts.refresh(a.db,true);dialog.dismiss();
        CalendarLink.run(a,()->{
            if(a.isFinishing()||a.isDestroyed())return;
            String message=prefs.getString("error","");
            a.toast(message.isEmpty()?"동기화를 마쳤어요.":message);
        });
    }
}
