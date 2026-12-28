package app.isol.dump;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.media.AudioAttributes;
import java.nio.charset.StandardCharsets;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;
import android.provider.Settings;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import android.util.Log;
import app.isol.dump.Records.Item;

public final class Alerts extends BroadcastReceiver {
    static final String FIRE="app.isol.dump.FIRE",DELAY="app.isol.dump.DELAY",DONE="app.isol.dump.DONE",OPEN="app.isol.dump.OPEN";
    static final int FLAGS=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("reminders",0);}
    static Reminder rule(Context c,String raw){
        return new Reminder(raw.isEmpty()?prefs(c).getString("defaults",""):raw);
    }
    static long next(Context c,Item item,long now){
        return item.timed()&&!CalendarLink.externalAlarm(c,item.id)?rule(c,item.rule).next(item.day,item.time,now,ZoneId.systemDefault()):0;
    }
    static boolean allowed(Context c){return c.getSystemService(NotificationManager.class).areNotificationsEnabled();}
    static boolean exact(Context c){
        return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static boolean fullScreenAllowed(Context c){
        return Build.VERSION.SDK_INT<34||c.getSystemService(NotificationManager.class).canUseFullScreenIntent();
    }
    static Uri fullSound(Reminder r){
        if(!r.fullSound.isEmpty()){
            Uri uri=Uri.parse(r.fullSound);
            if("content".equals(uri.getScheme())||"android.resource".equals(uri.getScheme()))return uri;
        }
        return Settings.System.DEFAULT_ALARM_ALERT_URI;
    }
    static final FullSoundGate fullSoundGate=new FullSoundGate();
    static final NotificationTestGate tests=new NotificationTestGate();
    static final Handler main=new Handler(Looper.getMainLooper());
    static final Map<Long,Runnable> soundFallbacks=new ConcurrentHashMap<>();
    static void clear(Context c,long id){
        fullSoundGate.cancel(id);soundFallbacks.remove(id);
        if(id==0)clearTest(c,tests.current());
        c.getSystemService(NotificationManager.class).cancel("dump."+id,1);
    }
    static void clearTest(Context c,String tag){
        if(tag==null)return;
        tests.clear(tag);c.getSystemService(NotificationManager.class).cancel(tag,1);
    }
    static boolean channelEnabled(Context c,Reminder r){
        NotificationChannel ch=c.getSystemService(NotificationManager.class).getNotificationChannel(channel(c,r));
        return ch!=null&&ch.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    static boolean popupEnabled(Context c,Reminder r){
        NotificationChannel ch=c.getSystemService(NotificationManager.class).getNotificationChannel(channel(c,r));
        return ch!=null&&ch.getImportance()>=NotificationManager.IMPORTANCE_HIGH;
    }
    static boolean active(NotificationManager nm,String tag){
        for(StatusBarNotification n:nm.getActiveNotifications())if(tag.equals(n.getTag())&&n.getId()==1)return true;
        return false;
    }
    static void test(Context context,Reminder r,Consumer<String> status){
        Context c=context.getApplicationContext();
        if(!allowed(c)){status.accept("앱 알림 권한을 먼저 허용해 주세요.");return;}
        if(!channelEnabled(c,r)){status.accept("선택한 알림 카테고리가 꺼져 있어요. 기기 알림 설정에서 허용해 주세요.");return;}
        String previous=tests.current(),tag=tests.begin(SystemClock.elapsedRealtime());
        if(tag==null){status.accept("연속 알림이 제한될 수 있어요. 잠시 후 다시 테스트해 주세요.");return;}
        boolean popupAllowed=r.style<2||popupEnabled(c,r);
        Item demo=new Item();demo.title="Dump  ·  "+Reminder.modes[r.style];
        boolean posted=show(c,demo,r,false,false,tag);
        if(!posted){tests.clear(tag);status.accept("알림을 보내지 못했어요. 기기 알림 설정을 확인해 주세요.");return;}
        if(previous!=null)c.getSystemService(NotificationManager.class).cancel(previous,1);
        status.accept("테스트 알림 전송 요청 완료");
        main.postDelayed(()->{
            if(!tag.equals(tests.current()))return;
            NotificationManager nm=c.getSystemService(NotificationManager.class);
            if(!active(nm,tag)){status.accept("알림창에서 표시 여부를 확인해 주세요.");return;}
            if(!popupAllowed)status.accept("알림창에 전송됨 · 팝업 카테고리 설정을 확인해 주세요.");
            else if(r.style>=2)status.accept("알림창에 전송됨 · 팝업 표시는 기기 설정과 연속 알림 제한을 따라요.");
            else status.accept("알림창에 전송됨");
        },650);
    }
    static void soundFailed(long id,long token){
        if(fullSoundGate.take(id,token)){Runnable backup=soundFallbacks.remove(id);if(backup!=null)backup.run();}
    }
    static void soundOpened(long id,long token){
        if(fullSoundGate.take(id,token))soundFallbacks.remove(id);
    }
    static boolean soundPending(long id,long token){return token!=0&&fullSoundGate.contains(id,token)&&soundFallbacks.containsKey(id);}

    static String channel(Context c,Reminder r){return channel(c,r,false);}
    static String channel(Context c,Reminder r,boolean screenPlayer){
        boolean sound=r.style!=0&&r.sound&&(!r.fullScreen()||r.fullVolume>0)&&!screenPlayer;
        int vibrate=r.style==0?0:r.vibration;
        Uri tone=r.fullScreen()?fullSound(r):Settings.System.DEFAULT_NOTIFICATION_URI;
        // NotificationChannel sound is immutable; separate the fullscreen channel
        // by selected URI so changing this sound never changes ordinary alerts.
        String id="reminder."+r.style+"."+(sound?1:0)+"."+vibrate;
        if(r.fullScreen()&&sound)id+="."+UUID.nameUUIDFromBytes(tone.toString().getBytes(StandardCharsets.UTF_8));
        if(screenPlayer)id+=".app-volume";
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm.getNotificationChannel(id)!=null)return id;
        String name=Reminder.modes[r.style]+(screenPlayer?" · 앱 음량":sound?" · 소리":" · 무음")+(vibrate==0?"":vibrate==1?" · 짧은 진동":" · 긴 진동");
        int importance=r.style==0?NotificationManager.IMPORTANCE_LOW:r.style==1?NotificationManager.IMPORTANCE_DEFAULT:NotificationManager.IMPORTANCE_HIGH;
        NotificationChannel ch=new NotificationChannel(id,name,importance);
        ch.setDescription("Dump 일정과 할 일 알림");
        ch.setSound(sound?tone:null,new AudioAttributes.Builder()
            .setUsage(r.fullScreen()?AudioAttributes.USAGE_ALARM:AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        if(vibrate>0)ch.setVibrationPattern(vibrate==1?new long[]{0,180}:new long[]{0,340,140,420,140,340});
        ch.enableVibration(vibrate!=0);
        nm.createNotificationChannel(ch);
        return id;
    }
    // Two device alarms cover the entire queue. The inexact one survives exact access revocation.
    static synchronized void arm(Records db){
        Context c=db.context;
        AlarmManager am=c.getSystemService(AlarmManager.class);
        Intent intent=new Intent(c,Alerts.class).setAction(FIRE);
        PendingIntent backup=PendingIntent.getBroadcast(c,0,intent,FLAGS);
        PendingIntent precise=PendingIntent.getBroadcast(c,1,intent,FLAGS);
        long first=0;
        try(Cursor cur=db.getReadableDatabase().rawQuery("SELECT MIN(t) FROM (SELECT MIN(fire) t FROM notes WHERE fire>0 UNION ALL SELECT MIN(later) t FROM notes WHERE later>0)",null)){
            if(cur.moveToFirst())first=cur.getLong(0);
        }
        if(first<=0||!allowed(c)){am.cancel(backup);am.cancel(precise);return;}
        boolean access=exact(c);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,first+(access?60000:0),backup);
        if(access){
            try{am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,first,precise);}
            catch(SecurityException denied){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,first,backup);}
        }
    }
    static void refresh(Records db,boolean rebuild){refresh(db,rebuild,false);}
    static synchronized boolean refresh(Records db,boolean rebuild,boolean receiver){
        boolean deferred=false;
        Context c=db.context;
        long now=System.currentTimeMillis();
        String t=Long.toString(now);
        String query=rebuild?"time<>'' AND type IN (1,2)":"(fire<>0 AND fire<="+t+") OR (later>0 AND later<="+t+")";
        for(Item i:db.read(query,"id")){
            boolean snoozed=i.later>0&&i.later<=now;
            boolean ringing=i.fire>0&&i.fire<=now;
            boolean recent=(ringing&&now-i.fire<=3600000)||(snoozed&&now-i.later<=3600000);
            Reminder r=rule(c,i.rule);
            if(i.timed()&&r.enabled&&recent&&allowed(c)&&!CalendarLink.externalAlarm(c,i.id))deferred|=show(c,i,r,snoozed,receiver);
            if(snoozed||!r.enabled||!i.timed())i.later=0;
            if(ringing||rebuild||i.fire<0)i.fire=next(c,i,now);
            db.times(i);
        }
        arm(db);return deferred;
    }
    static PendingIntent action(Context c,String name,long id){
        Intent in=new Intent(c,Alerts.class).setAction(name).setData(Uri.parse("dump://record/"+id)).putExtra("note",id);
        return PendingIntent.getBroadcast(c,2,in,FLAGS);
    }
    static void show(Context c,Item i,Reminder r,boolean snoozed){show(c,i,r,snoozed,false);}
    static boolean show(Context c,Item i,Reminder r,boolean snoozed,boolean receiver){
        return show(c,i,r,snoozed,receiver,null);
    }
    // With a distinct test tag, return whether posting succeeded. For scheduled
    // records, keep the original return meaning: a deferred sound fallback.
    private static boolean show(Context c,Item i,Reminder r,boolean snoozed,boolean receiver,String testTag){
        if(!allowed(c)||!channelEnabled(c,r))return false;
        boolean demo=i.id==0;
        String detail=demo?"알림이 이렇게 표시돼요":Parser.labels[i.type]+"  ·  "+i.time+(snoozed?"  ·  다시 알림":"");
        boolean early=false;
        if(!demo&&!snoozed&&r.lead>0){
            ZonedDateTime when=Instant.ofEpochMilli(i.fire).atZone(ZoneId.systemDefault());
            if(!when.toLocalTime().equals(LocalTime.parse(i.time))){
                early=true;
                detail=when.plusMinutes(r.lead).format(DateTimeFormatter.ofPattern("M월 d일 HH:mm",Locale.KOREAN))+"  ·  미리 알림";
            }
        }
        Intent open=new Intent(c,MainActivity.class).setAction(OPEN).setData(Uri.parse("dump://record/"+i.id))
            .putExtra("note",i.id).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        boolean full=r.fullScreen();
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        String normalChannel=channel(c,r);
        NotificationChannel normal=nm.getNotificationChannel(normalChannel);
        boolean locked=c.getSystemService(KeyguardManager.class).isKeyguardLocked()
            ||!c.getSystemService(PowerManager.class).isInteractive();
        boolean usePlayer=receiver&&locked&&r.fullSoundEnabled()&&fullScreenAllowed(c)
            &&normal!=null&&normal.getImportance()>=NotificationManager.IMPORTANCE_HIGH&&normal.getSound()!=null;
        String selectedChannel=usePlayer?channel(c,r,true):normalChannel;
        if(usePlayer&&(nm.getNotificationChannel(selectedChannel).getSound()!=null||nm.getNotificationChannel(selectedChannel).getImportance()<NotificationManager.IMPORTANCE_HIGH)){
            // A user may override a channel in Android settings; don't play twice.
            usePlayer=false;selectedChannel=normalChannel;
        }
        final long token=usePlayer?SystemClock.elapsedRealtimeNanos():0;
        PendingIntent openAlert=null;
        if(full){
            Intent alarm=new Intent(c,FullScreenAlert.class).setAction("app.isol.dump.FULL_SCREEN")
                .setData(Uri.parse("dump://alert/"+i.id+(testTag==null?"":"/"+testTag))).putExtra("note",i.id)
                .putExtra("demo",demo).putExtra("snoozed",snoozed).putExtra("early",early).putExtra("soundToken",token)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            if(demo)alarm.putExtra("rule",r.encode()).putExtra("testTag",testTag);
            openAlert=PendingIntent.getActivity(c,3,alarm,FLAGS);
        }
        Notification.Builder b=new Notification.Builder(c,selectedChannel).setSmallIcon(R.drawable.bell)
            .setColor(Palette.current(c).fill).setContentTitle(i.title).setContentText(detail)
            .setCategory(full?Notification.CATEGORY_ALARM:Notification.CATEGORY_REMINDER).setAutoCancel(true).setShowWhen(true)
            .setVisibility(r.hidden?(full?Notification.VISIBILITY_PRIVATE:Notification.VISIBILITY_SECRET):Notification.VISIBILITY_PUBLIC)
            .setContentIntent(full?openAlert:PendingIntent.getActivity(c,0,open,FLAGS));
        if(full&&r.hidden){
            b.setPublicVersion(new Notification.Builder(c,selectedChannel).setSmallIcon(R.drawable.bell)
                .setContentTitle("Dump 알림").setContentText("예약한 알림 시간이에요").setVisibility(Notification.VISIBILITY_PUBLIC).build());
        }
        if(r.useFullScreen(fullScreenAllowed(c)))b.setFullScreenIntent(openAlert,true);
        if(!demo){
            b.addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,r.snooze+"분 후 다시",action(c,DELAY,i.id)).build());
            b.addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,
                i.type==Parser.TASK&&r.repeat==0?"완료":"확인",action(c,DONE,i.id)).build());
        }else b.setTimeoutAfter(full?45000:15000);
        final String tag=testTag==null?"dump."+i.id:testTag;
        if(usePlayer){
            fullSoundGate.register(i.id,token);
            soundFallbacks.put(i.id,()->{
                boolean active=false;
                for(StatusBarNotification event:nm.getActiveNotifications())
                    if(tag.equals(event.getTag())&&event.getId()==1){active=true;break;}
                if(!active||!allowed(c))return;
                try{
                    nm.cancel(tag,1);
                    b.setChannelId(normalChannel).setFullScreenIntent(null,false);
                    if(r.hidden)b.setPublicVersion(new Notification.Builder(c,normalChannel).setSmallIcon(R.drawable.bell)
                        .setContentTitle("Dump 알림").setContentText("예약한 알림 시간이에요").setVisibility(Notification.VISIBILITY_PUBLIC).build());
                    nm.notify(tag,1,b.build());
                }catch(SecurityException ignored){}
            });
        }
        try{
            nm.notify(tag,1,b.build());
            if(testTag!=null)return true;
            Log.i("DumpAlerts","Scheduled notification posted id="+i.id+" channel="+selectedChannel);
            if(usePlayer){
                // If Android declines to show the activity or the player can't
                // start, the same alert receives its ordinary channel sound.
                main.postDelayed(()->soundFailed(i.id,token),4000);
                return true;
            }
        }catch(SecurityException denied){
            if(usePlayer){fullSoundGate.cancel(i.id);soundFallbacks.remove(i.id);}
            if(full&&allowed(c))try{
                b.setChannelId(normalChannel).setFullScreenIntent(null,false);nm.notify(tag,1,b.build());if(testTag!=null)return true;
            }catch(SecurityException ignored){}
        }
        return false;
    }
    public void onReceive(Context c,Intent in){
        String a=in.getAction();boolean deferred=false;
        try(Records db=new Records(c)){
            if(DELAY.equals(a)||DONE.equals(a)){
                Item i=db.find(in.getLongExtra("note",0));
                if(i==null||!i.timed())return;
                Reminder r=rule(c,i.rule);
                clear(c,i.id);
                if(!r.enabled)return;
                if(DELAY.equals(a)){
                    i.later=System.currentTimeMillis()+60000L*r.snooze;
                    db.times(i);arm(db);
                }else if(i.type==Parser.TASK&&r.repeat==0){i.done=true;db.write(i);}
                else{i.later=0;db.times(i);arm(db);}
            }else {
                deferred=refresh(db,Intent.ACTION_TIMEZONE_CHANGED.equals(a)||Intent.ACTION_TIME_CHANGED.equals(a)||Intent.ACTION_BOOT_COMPLETED.equals(a),true);
                if(!FIRE.equals(a)){CalendarLink.watch(c);CalendarLink.changed(c);Widgets.refresh(c);}
            }
        }
        if(deferred){PendingResult pending=goAsync();main.postDelayed(pending::finish,5300);}
    }
}
