package app.isol.dump;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.os.Build;
import android.provider.Settings;

import android.view.*;
import android.widget.*;
import java.util.function.*;
import static app.isol.dump.MainActivity.*;

final class AlertSheet {
    final MainActivity a;
    final boolean global;
    final LinearLayout list,fields;
    LinearLayout section;
    final Dialog dialog;
    final Consumer<String> save;
    TextView allow,exact,deviceStatus,testResult;
    String testMessage="";
    Reminder r;
    TextView fullAccess,fullHint;
    final FullSoundPlayer soundPreview=new FullSoundPlayer();
    static final int PICK_FULL_SOUND=31;
    String moving;
    int previous;
    AlertSheet(MainActivity host,Dialog parent,String current,Consumer<String> callback){
        a=host;global=parent==null;save=callback;
        r=Alerts.rule(a,current);
        list=a.box(false);
        LinearLayout top=a.box(true);
        top.addView(a.text(global?"알림 기본 설정":"알림 설정",22,a.INK,true),a.flex());
        list.addView(top,a.lp(MATCH,WRAP));
        if(parent==null)dialog=a.sheet(list);
        else{dialog=new MotionSheet(a,list);dialog.show();}
        top.addView(a.icon("닫기",a.MUTED,22,dialog::dismiss),a.lp(a.dp(44),a.dp(44)));
        if(parent!=null)parent.getWindow().getDecorView().setAlpha(0);
        dialog.setOnDismissListener(d->{
            soundPreview.stop();
            if(a.alertSheet==this)a.alertSheet=null;
            if(parent!=null&&parent.isShowing())a.returnToSheet(parent.getWindow().getDecorView());
        });
        fields=a.box(false);list.addView(fields,a.lp(MATCH,WRAP));
        draw();
    }
    boolean needsPermission(){
        return !Alerts.allowed(a)||!Alerts.exact(a)||(r.fullScreen()&&!Alerts.fullScreenAllowed(a))||
            (r.enabled&&(!Alerts.channelEnabled(a,r)||(r.style>=2&&!Alerts.popupEnabled(a,r))));
    }
    void status(){
        boolean on=Alerts.allowed(a);
        if(deviceStatus!=null)deviceStatus.setText(needsPermission()?"설정 필요":"허용됨");
        if(allow!=null)allow.setText(on?"앱 알림 권한 관리 · 허용됨":"알림 권한 허용하기");
        if(exact!=null)exact.setText(Alerts.exact(a)?"정확한 알림 · 허용됨":"정확한 알림 권한 허용");
        if(fullAccess!=null)fullAccess.setText(Alerts.fullScreenAllowed(a)?"전체 화면 알림 · 허용됨":"전체 화면 알림 권한 허용");
        fullStatus();
    }
    void fullStatus(){
        if(fullHint==null)return;
        boolean granted=Alerts.fullScreenAllowed(a);
        fullHint.setText(granted?"미리 알림과 정시 알림을 잠금 화면과 Dump 안에서 전체 화면으로 열어요. 다른 앱 사용 중에는 팝업으로 표시될 수 있어요."
            :"잠금 화면에 표시하려면 기기 알림 설정에서 전체 화면 권한을 허용해 주세요. 테스트는 바로 열려요.");
    }
    void deviceSettings(){
        GlassPrompt p=new GlassPrompt(a,"알림 설정","기기 알림 설정",false);
        allow=a.action("",a.ACCENT,this::permission);
        exact=a.action("",a.ACCENT,()->{
            if(Build.VERSION.SDK_INT>=31)launch(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+a.getPackageName())));
        });
        allow.setBackground(a.round(a.FIELD,17));exact.setBackground(a.round(a.FIELD,17));
        p.stack.addView(allow,a.lp(MATCH,WRAP));a.gap(p.stack,7);
        p.stack.addView(exact,a.lp(MATCH,WRAP));a.gap(p.stack,7);
        if(r.fullScreen()){
            fullAccess=a.action("",a.ACCENT,this::fullPermission);fullAccess.setBackground(a.round(a.FIELD,17));
            p.stack.addView(fullAccess,a.lp(MATCH,WRAP));a.gap(p.stack,7);
        }
        String state=!Alerts.channelEnabled(a,r)?" · 꺼짐":r.style>=2&&!Alerts.popupEnabled(a,r)?" · 팝업 꺼짐":"";
        TextView channel=a.action("소리와 배너"+state,a.ACCENT,()->launch(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,Alerts.channel(a,r))));
        channel.setBackground(a.round(a.FIELD,17));p.stack.addView(channel,a.lp(MATCH,WRAP));
        p.dialog.setOnDismissListener(d->{allow=null;exact=null;fullAccess=null;status();});
        status();p.dialog.show();
    }
    void fullPermission(){
        if(Build.VERSION.SDK_INT>=34)launch(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+a.getPackageName())));
    }
    String fullSoundName(){
        if(r.fullSound.isEmpty()||Alerts.fullSound(r).equals(Settings.System.DEFAULT_ALARM_ALERT_URI))return "기본 알람음";
        try{
            Ringtone tone=RingtoneManager.getRingtone(a,Alerts.fullSound(r));
            if(tone!=null)return tone.getTitle(a);
        }catch(RuntimeException ignored){}
        return "선택한 알림음";
    }
    void pickFullSound(){
        soundPreview.stop();
        Intent pick=new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,RingtoneManager.TYPE_ALARM)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT,true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI,Settings.System.DEFAULT_ALARM_ALERT_URI)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,Alerts.fullSound(r))
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE,"전체 화면 전용 알림음");
        try{a.startActivityForResult(pick,PICK_FULL_SOUND);}catch(ActivityNotFoundException e){a.toast("이 기기에서 알림음 선택 화면을 열 수 없어요.");}
    }
    void soundPicked(Intent data){
        if(data==null)return;
        Uri tone=data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
        if(tone==null)return;
        if(tone.equals(Settings.System.DEFAULT_ALARM_ALERT_URI))r.fullSound="";
        else if("content".equals(tone.getScheme())||"android.resource".equals(tone.getScheme()))r.fullSound=tone.toString();
        draw();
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
        LinearLayout heading=a.box(true);a.pad(heading,5,4);
        String icon=title.equals("시간")?"시간":title.equals("반복")?"다시":title.equals("표시 방식")?"분류":
            title.equals("소리")?"소리":title.equals("진동")?"진동":"잠금";
        heading.addView(new Art.Symbol(a,icon,a.ACCENT),a.lp(a.dp(16),a.dp(16)));
        heading.addView(new Space(a),a.lp(a.dp(6),1));
        heading.addView(a.text(title,14,a.MUTED,true),a.flex());
        fields.addView(heading,a.lp(MATCH,WRAP));a.gap(fields,3);
    }
    void choices(String[] labels,int selected,IntConsumer fn){
        LinearLayout line=new LensLabels(a);
        FrameLayout base=new FrameLayout(a);
        base.setBackground(a.round(a.dark?a.colors.tint(0x8c1f1015):a.colors.tint(0x94faddde),23));
        a.pad(base,3,3);base.setClipToOutline(true);
        View pill=new View(a);pill.setBackground(a.round(a.FILL,21));
        base.addView(pill,new FrameLayout.LayoutParams(1,MATCH));
        base.addView(line,new FrameLayout.LayoutParams(MATCH,WRAP));
        boolean animate=labels[0].equals(moving);
        int old=previous;
        for(int k=0;k<labels.length;k++){
            int n=k;
            TextView v=a.action(labels[k],a.MUTED,()->{
                if(n==selected)return;
                previous=selected;moving=labels[0];fn.accept(n);draw();moving=null;
            });
            v.setTextSize(14);a.pad(v,1,4);v.setMinHeight(a.dp(41));v.setSelected(k==selected);
            line.addView(v,a.flex());
        }
        line.addOnLayoutChangeListener((v,l,t,right,b,ol,ot,or,ob)->{
            if(right-l==or-ol)return;
            View target=line.getChildAt(selected);
            pill.getLayoutParams().width=target.getWidth();pill.requestLayout();
            if(animate&&or==ol){
                pill.setTranslationX(line.getChildAt(old).getLeft());
                a.slideLens(pill,line,target.getLeft(),line.getWidth()-target.getWidth());
            }else{pill.setTranslationX(target.getLeft());line.invalidate();}
        });
        (section==null?fields:section).addView(base,a.lp(MATCH,WRAP));
    }
    void minutes(boolean lead){
        GlassPrompt.minutes(a,lead,lead?r.lead:r.snooze,n->setMinutes(lead,n));
    }
    void setMinutes(boolean lead,int m){
        if(lead){r.lead=m;if(m==0)r.atTime=true;}else r.snooze=m;
        draw();
    }
    TextView row(String title,String value,Runnable click){
        LinearLayout l=a.box(true);a.pad(l,section==null?13:6,2);
        if(section==null)l.setBackground(a.surface(18));
        if(title.equals("알림 시점")||title.equals("다시 알림")){
            l.addView(new Art.Symbol(a,title.equals("알림 시점")?"시간":"다시",a.ACCENT),a.lp(a.dp(20),a.dp(20)));
            l.addView(new Space(a),a.lp(a.dp(9),1));
        }
        l.addView(a.text(title,15,a.INK,true),a.flex());
        TextView t=a.text(value,15,a.ACCENT,true);a.pad(t,5,10);
        t.setSingleLine(true);t.setMaxWidth(a.dp(142));t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        l.addView(t);l.addView(new Art.Symbol(a,"다음",a.MUTED),a.lp(a.dp(16),a.dp(16)));
        a.tap(l,click);l.setMinimumHeight(a.dp(48));(section==null?fields:section).addView(l,a.lp(MATCH,WRAP));return t;
    }
    void volumeControl(){
        LinearLayout card=a.box(false);a.pad(card,6,7);
        LinearLayout header=a.box(true);header.addView(a.text("전체 화면 음량",15,a.INK,true),a.flex());
        TextView percentage=a.text(r.fullVolume+"%",15,a.ACCENT,true);header.addView(percentage);
        card.addView(header,a.lp(MATCH,WRAP));
        SeekBar gain=new SeekBar(a);gain.setMax(100);gain.setProgress(r.fullVolume);
        gain.setContentDescription("전체 화면 음량");
        gain.setProgressTintList(android.content.res.ColorStateList.valueOf(a.ACCENT));
        gain.setThumbTintList(android.content.res.ColorStateList.valueOf(a.FILL));
        gain.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(a.PALE));
        card.addView(gain,a.lp(MATCH,a.dp(44)));
        gain.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int value,boolean fromUser){r.fullVolume=value;percentage.setText(value+"%");soundPreview.stop();}
            public void onStartTrackingTouch(SeekBar bar){soundPreview.stop();}
            public void onStopTrackingTouch(SeekBar bar){}
        });
        TextView sample=a.action("미리 듣기",a.ACCENT,()->{
            if(r.fullVolume==0){a.toast("음량이 0%예요.");return;}
            soundPreview.play(a,r,3500,()->a.toast("알림음을 재생할 수 없어요."));
        });
        sample.setTextSize(14);card.addView(sample,a.lp(MATCH,WRAP));
        TextView hint=a.text("Dump 전체 화면에만 적용돼요. 팝업은 기기 알림 음량을 따라요.",12,a.MUTED,false);
        card.addView(hint,a.lp(MATCH,WRAP));section.addView(card,a.lp(MATCH,WRAP));
    }
    void draw(){
        soundPreview.stop();fields.removeAllViews();
        fullHint=null;deviceStatus=null;testResult=null;testMessage="";
        a.gap(fields,8);
        choices(new String[]{"끔","켬"},r.enabled?1:0,n->r.enabled=n==1);
        if(r.enabled){
            label("시간");
            section=a.group(fields);
            row("알림 시점",r.leadLabel(),()->minutes(true));
            if(r.lead>0){
                choices(new String[]{"미리만 알림","정시에도 알림"},r.atTime?1:0,n->r.atTime=n==1);
                a.gap(section,6);
            }else a.line(section);
            row("다시 알림",r.snooze+"분 후",()->minutes(false));
            section=null;
            if(!global){
                label("반복");
                choices(Reminder.repeats,r.repeat,n->r.repeat=n);
            }
            label("표시 방식");
            choices(Reminder.modes,r.style,n->r.style=n);
            String hint=r.style==0?"소리와 진동 없이 알림창에만 표시해요.":r.style==1?"상단 배너 없이 알림창에 표시해요.":"상단 배너는 기기 설정에 따라 달라져요.";
            TextView info=a.text(hint,13,a.MUTED,false);a.pad(info,6,6);fields.addView(info,a.lp(MATCH,WRAP));
            if(r.fullScreen()){
                fullHint=info;
                fullStatus();
            }
            if(r.style!=0){
                label("소리");
                choices(new String[]{"무음","소리 켬"},r.sound?1:0,n->r.sound=n==1);
                if(r.fullScreen()&&r.sound){
                    a.gap(fields,8);section=a.group(fields);
                    row("전체 화면 전용 알림음",fullSoundName(),this::pickFullSound);
                    a.line(section);volumeControl();section=null;
                }
                label("진동");
                choices(new String[]{"없음","짧게","길게"},r.vibration,n->r.vibration=n);
            }
            label("잠금 화면");
            choices(new String[]{"숨기기","내용 표시"},r.hidden?0:1,n->r.hidden=n==0);
            a.gap(fields,9);
            TextView sample=a.action("테스트 알림 보내기",a.ACCENT,()->{
                if(!r.fullScreen()&&!Alerts.allowed(a)){permission();return;}
                soundPreview.stop();
                final TextView result=testResult;
                Alerts.test(a,new Reminder(r.encode()),message->{
                    if(testResult!=result||!dialog.isShowing())return;
                    testMessage=message;result.setText(message);result.setVisibility(View.VISIBLE);
                });
            });
            fields.addView(sample,a.lp(MATCH,WRAP));
            testResult=a.text(testMessage,12,a.MUTED,false);a.pad(testResult,7,5);
            testResult.setVisibility(View.GONE);fields.addView(testResult,a.lp(MATCH,WRAP));
        }
        a.gap(fields,8);
        deviceStatus=row("기기 알림 설정",needsPermission()?"설정 필요":"허용됨",this::deviceSettings);
        if(global){
            TextView tip=a.text("시간이 있는 일정과 할 일에 적용해요. 개별 설정은 유지됩니다.",13,a.MUTED,false);
            a.pad(tip,5,9);fields.addView(tip,a.lp(MATCH,WRAP));
        }else fields.addView(a.action("기본 설정 따르기",a.ACCENT,()->{save.accept("");dialog.dismiss();}),a.lp(MATCH,WRAP));
        a.gap(fields,6);
        TextView done=a.action(global?"저장":"적용",WHITE,()->{
            save.accept(r.encode());dialog.dismiss();
        });
        done.setBackground(a.round(a.FILL,26));fields.addView(done,a.lp(MATCH,a.dp(52)));
    }
}
