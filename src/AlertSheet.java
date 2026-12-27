package app.isol.dump;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.function.*;
import static app.isol.dump.MainActivity.*;
import app.isol.dump.Records.Item;

final class AlertSheet {
    final MainActivity a;
    final boolean global;
    final LinearLayout list,fields;
    final Dialog dialog;
    final Consumer<String> save;
    final TextView allow,exact;
    Reminder r;
    AlertSheet(MainActivity host,Dialog parent,String current,Consumer<String> callback){
        a=host;global=parent==null;save=callback;
        r=Alerts.rule(a,current);
        list=a.box(false);
        LinearLayout top=a.box(true);
        top.addView(a.text(global?"알림 기본 설정":"알림 설정",22,a.INK,true),a.flex());
        list.addView(top,a.lp(MATCH,WRAP));
        dialog=a.sheet(list);
        top.addView(a.icon("닫기",a.MUTED,22,dialog::dismiss),a.lp(a.dp(44),a.dp(44)));
        if(parent!=null)parent.getWindow().getDecorView().setAlpha(0);
        dialog.setOnDismissListener(d->{
            if(a.alertSheet==this)a.alertSheet=null;
            if(parent!=null&&parent.isShowing())parent.getWindow().getDecorView().setAlpha(1);
        });
        allow=a.action("",a.BLUE,this::permission);
        exact=a.action("",a.BLUE,()->{
            if(Build.VERSION.SDK_INT>=31)launch(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+a.getPackageName())));
        });
        list.addView(allow,a.lp(MATCH,WRAP));list.addView(exact,a.lp(MATCH,WRAP));
        status();
        fields=a.box(false);list.addView(fields,a.lp(MATCH,WRAP));
        draw();
    }
    void status(){
        boolean on=Alerts.allowed(a);
        allow.setVisibility(!on||global?View.VISIBLE:View.GONE);
        allow.setText(on?"기기 알림 설정 열기":"알림 권한 허용하기");
        exact.setVisibility(Alerts.exact(a)?View.GONE:View.VISIBLE);
        exact.setText("정확한 시간에 울리도록 허용");
        if(!on)allow.setBackground(a.round(a.PALE,22));else allow.setBackground(null);
    }
    void permission(){
        if(!Alerts.allowed(a)&&Build.VERSION.SDK_INT>=33&&(!Alerts.prefs(a).getBoolean("asked",false)||a.shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS"))){
            a.askNotifications();
        }else launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()));
    }
    void launch(Intent i){
        try{a.startActivity(i);}catch(ActivityNotFoundException e){a.toast("기기 설정에서 Dump 알림을 확인해 주세요.");}
    }
    void label(String title){
        a.gap(fields,12);
        TextView t=a.text(title,14,a.MUTED,true);a.pad(t,5,4);fields.addView(t,a.lp(MATCH,WRAP));a.gap(fields,3);
    }
    void choices(String[] labels,int selected,IntConsumer fn){
        LinearLayout line=a.box(true);
        line.setBackground(a.round(a.dark?0x8c0a162e:0x94d4e4fa,23));
        a.pad(line,3,3);
        for(int k=0;k<labels.length;k++){
            int n=k;
            TextView v=a.action(labels[k],selected==k?WHITE:a.MUTED,()->{
                fn.accept(n);draw();
            });
            v.setTextSize(14);a.pad(v,1,4);v.setMinHeight(a.dp(41));v.setSelected(k==selected);
            if(k==selected)v.setBackground(a.round(a.FILL,21));
            line.addView(v,a.flex());
        }
        fields.addView(line,a.lp(MATCH,WRAP));
        if(selected>=0){
            View v=line.getChildAt(selected);
            v.setScaleX(.95f);v.setScaleY(.94f);
            v.animate().scaleX(1).scaleY(1).setInterpolator(spring).setDuration(290).start();
        }
    }
    void minutes(boolean lead){
        int[] values=lead?new int[]{0,5,10,15,30,60,120,1440}:new int[]{5,10,15,30,60};
        String[] names=new String[values.length+1];
        for(int k=0;k<values.length;k++){
            int t=values[k];
            names[k]=t==0?"정시만":t==1440?"하루 전":t+(lead?"분 전":"분 후");
        }
        names[values.length]="직접 입력";
        new AlertDialog.Builder(a).setTitle(lead?"미리 알림":"다시 알림 간격").setItems(names,(d,k)->{
            if(k<values.length){setMinutes(lead,values[k]);return;}
            EditText e=a.field("1~1440분","");e.setInputType(InputType.TYPE_CLASS_NUMBER);
            AlertDialog input=new AlertDialog.Builder(a).setTitle(lead?"몇 분 전에 알릴까요?":"몇 분 후 다시 알릴까요?")
                .setView(e).setPositiveButton("적용",null).setNegativeButton("취소",null).show();
            input.getButton(-1).setOnClickListener(v->{
                int m;
                try{m=Integer.parseInt(e.getText().toString());}catch(Exception err){m=0;}
                if(m<1||m>1440){e.setError("1~1440 사이의 숫자를 입력하세요.");return;}
                setMinutes(lead,m);input.dismiss();
            });
            a.keyboard(e);
        }).show();
    }
    void setMinutes(boolean lead,int m){
        if(lead){r.lead=m;if(m==0)r.atTime=true;}else r.snooze=m;
        draw();
    }
    void row(String title,String value,Runnable click){
        LinearLayout l=a.box(true);a.pad(l,13,2);l.setBackground(a.round(a.FIELD,18));
        l.addView(a.text(title,15,a.INK,true),a.flex());
        TextView t=a.text(value,15,a.BLUE,true);a.pad(t,5,10);
        l.addView(t);l.addView(new Art.Symbol(a,"다음",a.MUTED),a.lp(a.dp(16),a.dp(16)));
        a.tap(l,click);l.setMinimumHeight(a.dp(48));fields.addView(l,a.lp(MATCH,WRAP));a.gap(fields,5);
    }
    void draw(){
        fields.removeAllViews();
        a.gap(fields,8);
        choices(new String[]{"알림 끔","알림 켬"},r.enabled?1:0,n->r.enabled=n==1);
        if(r.enabled){
            a.gap(fields,10);
            row("알림 시점",r.timing(),()->minutes(true));
            if(r.lead>0){
                choices(new String[]{"미리만","정시에도"},r.atTime?1:0,n->r.atTime=n==1);
                a.gap(fields,6);
            }
            row("다시 알림",r.snooze+"분 후",()->minutes(false));
            if(!global){
                label("알림 반복");
                choices(Reminder.repeats,r.repeat,n->r.repeat=n);
            }
            label("표시 방식");
            choices(Reminder.modes,r.style,n->r.style=n);
            String hint=r.style==0?"알림창에 소리와 진동 없이 표시해요.":r.style==1?"상단 배너 없이 알림창에 표시해요.":"화면 위에 배너를 요청해요. 기기 설정에 따라 달라져요.";
            TextView info=a.text(hint,13,a.MUTED,false);a.pad(info,6,6);fields.addView(info,a.lp(MATCH,WRAP));
            if(r.style!=0){
                label("알림 소리");
                choices(new String[]{"무음","소리 켬"},r.sound?1:0,n->r.sound=n==1);
                label("진동");
                choices(new String[]{"없음","짧게","길게"},r.vibration,n->r.vibration=n);
            }
            label("잠금 화면");
            choices(new String[]{"숨기기","내용 표시"},r.hidden?0:1,n->r.hidden=n==0);
            a.gap(fields,9);
            row("기기별 소리와 배너","상세 설정",()->launch(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,Alerts.channel(a,r))));
            TextView sample=a.action("테스트 알림 보내기",a.BLUE,()->{
                if(!Alerts.allowed(a)){permission();return;}
                Item demo=new Item();demo.title="Dump  ·  "+Reminder.modes[r.style];
                Alerts.clear(a,0);Alerts.show(a,demo,r,false);
            });
            fields.addView(sample,a.lp(MATCH,WRAP));
        }
        if(global){
            TextView tip=a.text("시간이 있는 일정과 할 일에 적용해요. 개별 설정은 유지됩니다.",13,a.MUTED,false);
            a.pad(tip,5,9);fields.addView(tip,a.lp(MATCH,WRAP));
        }else fields.addView(a.action("기본 설정 따르기",a.BLUE,()->{save.accept("");dialog.dismiss();}),a.lp(MATCH,WRAP));
        a.gap(fields,6);
        TextView done=a.action(global?"기본 설정 저장":"적용",WHITE,()->{
            save.accept(r.encode());dialog.dismiss();
        });
        done.setBackground(a.round(a.FILL,26));fields.addView(done,a.lp(MATCH,a.dp(52)));
    }
}
