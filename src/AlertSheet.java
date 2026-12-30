package app.isol.dump;

import android.animation.*;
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
    final LinearLayout list,options,fields;
    private ValueAnimator resize;
    LinearLayout section;
    final MotionSheet dialog;
    final AlertControls.Card[] cards=new AlertControls.Card[3];
    final LinearLayout test;
    int expanded=0;
    int previewId;
    static final String[] VIBRATION={"없음","짧게","길게"};
    final Consumer<String> save;
    TextView allow,exact,deviceStatus,testResult;
    Art.Symbol statusIcon;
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
        top.addView(new AlertControls.Toggle(a,"알림 사용",r.enabled,this::setEnabled),
            a.lp(a.dp(56),a.dp(48)));
        top.addView(a.icon("닫기",a.INK,23,dialog::dismiss),a.lp(a.dp(40),a.dp(48)));
        if(parent!=null)parent.getWindow().getDecorView().setAlpha(0);
        dialog.setOnDismissListener(d->{
            stopResize();soundPreview.stop();
            if(a.alertSheet==this)a.alertSheet=null;
            if(parent!=null&&parent.isShowing())a.returnToSheet(parent.getWindow().getDecorView());
        });
        options=a.box(false);list.addView(options,a.lp(MATCH,WRAP));a.gap(options,12);
        options.addView(new AlertControls.Modes(a,r.style,this::setMode),a.lp(MATCH,WRAP));
        fields=a.box(false);options.addView(fields,a.lp(MATCH,WRAP));
        list.setPadding(a.dp(17),0,a.dp(17),0);
        LinearLayout footer=a.box(false);
        test=a.box(true);test.setGravity(Gravity.CENTER);test.setMinimumHeight(a.dp(48));
        test.addView(new Art.Symbol(a,"알림 설정",a.ACCENT),a.lp(a.dp(22),a.dp(22)));
        test.addView(new Space(a),a.lp(a.dp(9),1));
        test.addView(a.text("테스트 알림 보내기",16,a.INK,true));
        test.setBackground(a.track());a.tap(test,this::preview);
        footer.addView(test,a.lp(MATCH,WRAP));
        testResult=a.text("",13,a.MUTED,false);testResult.setGravity(Gravity.CENTER);
        testResult.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        footer.addView(testResult,a.lp(MATCH,WRAP));a.gap(footer,5);
        TextView done=a.action(global?"저장":"적용",WHITE,()->{
            save.accept(r.encode());dialog.dismiss();
        });
        done.setBackground(a.tintedGlass(a.FILL,26));done.setMinHeight(a.dp(52));
        footer.addView(done,a.lp(MATCH,WRAP));dialog.footer(footer);
        device();
        if(global){
            TextView tip=a.text("시간이 있는 일정과 할 일에 적용해요. 개별 설정은 유지됩니다.",13,a.MUTED,false);
            a.pad(tip,7,5);list.addView(tip,a.lp(MATCH,WRAP));
        }else list.addView(a.action("기본 설정 따르기",a.ACCENT,()->{save.accept("");dialog.dismiss();}),a.lp(MATCH,WRAP));
        draw();
    }
    private void setEnabled(boolean on){
        r.enabled=on;
        if(!on){
            soundPreview.stop();previewId++;
            // A previous test can occupy several lines. Keep its measured
            // space while clearing stale feedback and ignoring late callbacks.
            if(testResult.getVisibility()==View.VISIBLE)testResult.setVisibility(View.INVISIBLE);
        }
        availability(true);
        if(on)status();
    }
    private void availability(boolean animate){
        AlertControls.available(options,r.enabled,animate);
        AlertControls.available(test,r.enabled,animate);
    }
    private void setMode(int mode){
        if(!r.enabled||r.style==mode)return;
        int oldHeight=fields.getHeight();
        r.style=mode;
        if(mode==0&&expanded==1)expanded=0;
        draw();
        // Some modes have an extra hint or omit sound. Ease the height change
        // instead of jumping the bottom-anchored sheet under the moving pill.
        if(oldHeight<=0||fields.getWidth()<=0||!ValueAnimator.areAnimatorsEnabled())return;
        fields.measure(View.MeasureSpec.makeMeasureSpec(fields.getWidth(),View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        int height=fields.getMeasuredHeight();
        if(oldHeight==height)return;
        resize=ValueAnimator.ofInt(oldHeight,height);
        resize.setDuration(270);resize.setInterpolator(ease);
        resize.addUpdateListener(v->{
            fields.getLayoutParams().height=(int)v.getAnimatedValue();fields.requestLayout();
        });
        resize.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator animation){
                resize=null;fields.getLayoutParams().height=WRAP;fields.requestLayout();
            }
        });
        resize.start();
    }
    private void stopResize(){
        if(resize!=null){resize.cancel();resize=null;}
    }
    boolean needsPermission(){
        return !Alerts.allowed(a)||!Alerts.exact(a)||(r.fullScreen()&&!Alerts.fullScreenAllowed(a))||
            (r.enabled&&(!Alerts.channelEnabled(a,r)||(r.style>=2&&!Alerts.popupEnabled(a,r))));
    }
    void status(){
        boolean on=Alerts.allowed(a);
        if(deviceStatus!=null){
            boolean needed=needsPermission();
            deviceStatus.setText(needed?"설정 필요":"허용됨");
            statusIcon.setVisibility(needed?View.GONE:View.VISIBLE);
        }
        if(allow!=null)allow.setText(on?"앱 알림 권한 관리 · 허용됨":"알림 권한 허용하기");
        if(exact!=null)exact.setText(Alerts.exact(a)?"정확한 알림 · 허용됨":"정확한 알림 권한 허용");
        if(fullAccess!=null)fullAccess.setText(Alerts.fullScreenAllowed(a)?"전체 화면 알림 · 허용됨":"전체 화면 알림 권한 허용");
        fullStatus();
    }
    void fullStatus(){
        if(fullHint==null)return;
        boolean granted=Alerts.fullScreenAllowed(a);
        fullHint.setText(granted?"화면이 꺼져 있거나 잠겨 있으면 전체 화면으로, 휴대폰 사용 중에는 팝업으로 알려 드려요."
            :"잠금 중에는 일반 알림으로, 사용 중에는 팝업으로 알려 드려요. 전체 화면을 쓰려면 기기 알림 설정에서 권한을 허용해 주세요.");
    }
    void deviceSettings(){
        GlassPrompt p=new GlassPrompt(a,"알림 설정","기기 알림 설정",false);
        allow=a.action("",a.ACCENT,this::permission);
        exact=a.action("",a.ACCENT,()->{
            if(Build.VERSION.SDK_INT>=31)launch(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+a.getPackageName())));
        });
        allow.setBackground(a.tintedGlass(a.FIELD,17));exact.setBackground(a.tintedGlass(a.FIELD,17));
        p.stack.addView(allow,a.lp(MATCH,WRAP));a.gap(p.stack,7);
        p.stack.addView(exact,a.lp(MATCH,WRAP));a.gap(p.stack,7);
        if(r.fullScreen()){
            fullAccess=a.action("",a.ACCENT,this::fullPermission);fullAccess.setBackground(a.tintedGlass(a.FIELD,17));
            p.stack.addView(fullAccess,a.lp(MATCH,WRAP));a.gap(p.stack,7);
        }
        String state=!Alerts.channelEnabled(a,r)?" · 꺼짐":r.style>=2&&!Alerts.popupEnabled(a,r)?" · 팝업 꺼짐":"";
        TextView channel=a.action("소리와 배너"+state,a.ACCENT,()->launch(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,Alerts.channel(a,r))));
        channel.setBackground(a.tintedGlass(a.FIELD,17));p.stack.addView(channel,a.lp(MATCH,WRAP));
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
    void choices(String[] labels,int selected,IntConsumer fn){
        LinearLayout line=new LensLabels(a);
        FrameLayout base=new FrameLayout(a);
        base.setBackground(a.track());
        a.pad(base,3,3);base.setClipToOutline(true);
        View pill=new View(a);pill.setBackground(a.selectedGlass(21));
        base.addView(pill,new FrameLayout.LayoutParams(1,1));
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
            if(right-l==or-ol&&b-t==ob-ot)return;
            View target=line.getChildAt(selected);
            pill.getLayoutParams().height=b-t;pill.getLayoutParams().width=target.getWidth();pill.requestLayout();
            if(animate&&or==ol){
                pill.setTranslationX(line.getChildAt(old).getLeft());
                a.slideLens(pill,line,target.getLeft(),line.getWidth()-target.getWidth());
            }else{pill.setTranslationX(target.getLeft());line.invalidate();}
        });
        section.addView(base,a.lp(MATCH,WRAP));
    }
    void minutes(boolean lead){
        GlassPrompt.minutes(a,lead,lead?r.lead:r.snooze,n->setMinutes(lead,n));
    }
    void setMinutes(boolean lead,int m){
        if(lead){r.lead=m;if(m==0)r.atTime=true;}else r.snooze=m;
        draw();
    }
    void row(String title,String value,Runnable click){
        LinearLayout l=a.box(true);l.setMinimumHeight(a.dp(46));
        l.addView(a.text(title,15,a.INK,true),a.flex());
        TextView t=a.text(value,15,a.ACCENT,true);a.pad(t,6,8);
        t.setSingleLine(true);t.setMaxWidth(a.dp(142));t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        l.addView(t);l.addView(new Art.Symbol(a,"다음",a.MUTED),a.lp(a.dp(16),a.dp(16)));
        a.tap(l,click);section.addView(l,a.lp(MATCH,WRAP));
    }
    void toggle(String title,boolean value,Consumer<Boolean> update){
        LinearLayout line=a.box(true);
        AlertControls.Toggle control=new AlertControls.Toggle(a,title,value,update);
        line.addView(a.text(title,15,a.INK,true),a.flex());
        line.addView(control,a.lp(a.dp(54),a.dp(48)));
        line.setOnClickListener(v->control.performClick());
        section.addView(line,a.lp(MATCH,WRAP));
    }
    void repeat(){
        GlassPrompt picker=new GlassPrompt(a,"다시","반복",false);
        LinearLayout group=a.group(picker.stack);
        for(int k=0;k<Reminder.repeats.length;k++){
            final int option=k;
            TextView name=a.action(Reminder.repeats[k],r.repeat==k?a.ACCENT:a.INK,()->{
                r.repeat=option;picker.dialog.dismiss();draw();
            });
            name.setSelected(k==r.repeat);
            if(k==r.repeat)name.setBackground(a.selectedGlass(15));
            group.addView(name,a.lp(MATCH,WRAP));
        }
        picker.dialog.show();
    }
    void card(int index,String icon,String title,String summary){
        cards[index]=new AlertControls.Card(a,fields,icon,title,summary,expanded==index,()->{
            soundPreview.stop();
            int old=expanded;
            expanded=old==index?-1:index;
            if(old>=0&&cards[old]!=null)cards[old].expand(false);
            if(expanded>=0)cards[expanded].expand(true);
        });
        section=cards[index].content;
    }
    void preview(){
        if(!r.enabled)return;
        soundPreview.stop();
        if(!r.fullScreen()&&!Alerts.allowed(a)){permission();return;}
        int id=++previewId;
        Alerts.test(a,new Reminder(r.encode()),message->{
            if(!r.enabled||previewId!=id||!dialog.isShowing())return;
            if(a.getResources().getConfiguration().screenHeightDp<480){a.toast(message);return;}
            testResult.setText(message);testResult.setVisibility(View.VISIBLE);
        });
    }
    void device(){
        LinearLayout line=a.box(true);line.setMinimumHeight(a.dp(48));a.pad(line,7,4);
        statusIcon=new Art.Symbol(a,"허용",a.INK);line.addView(statusIcon,a.lp(a.dp(19),a.dp(19)));
        TextView name=a.text("기기 알림 설정",15,a.INK,true);a.pad(name,8,3);line.addView(name,a.flex());
        deviceStatus=a.text("",14,a.ACCENT,true);a.pad(deviceStatus,6,3);
        line.addView(deviceStatus);line.addView(new Art.Symbol(a,"다음",a.ACCENT),a.lp(a.dp(17),a.dp(17)));
        a.tap(line,this::deviceSettings);a.gap(list,7);list.addView(line,a.lp(MATCH,WRAP));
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
            public void onProgressChanged(SeekBar bar,int value,boolean fromUser){r.fullVolume=value;percentage.setText(value+"%");soundPreview.stop();
                cards[1].detail.setText(soundSummary());}
            public void onStartTrackingTouch(SeekBar bar){soundPreview.stop();}
            public void onStopTrackingTouch(SeekBar bar){status();}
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
        stopResize();soundPreview.stop();previewId++;
        testResult.setVisibility(View.GONE);
        fields.removeAllViews();fullHint=null;
        java.util.Arrays.fill(cards,null);
        if(r.fullScreen()||r.style<2){
            String hint=r.style==0?"소리와 진동 없이 알림창에만 표시해요.":"상단 배너 없이 알림창에 표시해요.";
            TextView info=a.text(hint,13,a.MUTED,false);
            info.setPadding(a.dp(6),a.dp(9),a.dp(6),0);fields.addView(info,a.lp(MATCH,WRAP));
            if(r.fullScreen())fullHint=info;
        }
        String summary=r.timing()+(global?"":" · "+Reminder.repeats[r.repeat]);
        card(0,"시간",global?"시간 설정":"시간과 반복",summary);
        row("알림 시점",r.leadLabel(),()->minutes(true));
        if(r.lead>0)toggle("정시에도 알림",r.atTime,on->{
            r.atTime=on;cards[0].detail.setText(r.timing()+(global?"":" · "+Reminder.repeats[r.repeat]));
        });
        row("다시 알림",r.snooze+"분 후",()->minutes(false));
        if(!global)row("반복",Reminder.repeats[r.repeat],this::repeat);
        if(r.style!=0){
            card(1,"소리","소리와 진동",soundSummary());
            LinearLayout sound=section,extra=a.box(false);
            toggle("소리",r.sound,on->{
                soundPreview.stop();r.sound=on;
                extra.setVisibility(on?View.VISIBLE:View.GONE);
                cards[1].detail.setText(soundSummary());status();
            });
            if(r.fullScreen()){
                sound.addView(extra,a.lp(MATCH,WRAP));
                extra.setVisibility(r.sound?View.VISIBLE:View.GONE);
                section=extra;
                row("전체 화면 전용 알림음",fullSoundName(),this::pickFullSound);
                volumeControl();section=sound;
            }
            TextView vibration=a.text("진동",15,a.INK,true);
            vibration.setPadding(0,a.dp(7),0,a.dp(9));
            section.addView(vibration,a.lp(MATCH,WRAP));
            choices(VIBRATION,r.vibration,n->r.vibration=n);a.gap(section,6);
        }
        card(2,"잠금","잠금 화면",r.hidden?"내용 숨기기":"내용 표시");
        choices(new String[]{"내용 숨기기","내용 표시"},r.hidden?0:1,n->r.hidden=n==0);
        a.gap(section,6);
        availability(false);status();
    }
    String soundSummary(){
        String sound=!r.sound?"무음":r.fullScreen()?"음량 "+r.fullVolume+"%":"소리 켬";
        return sound+" · "+(r.vibration==0?"진동 없음":VIBRATION[r.vibration]);
    }
}
