package app.isol.dump;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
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
    static void clear(Context c,long id){c.getSystemService(NotificationManager.class).cancel("dump."+id,1);}
    static String channel(Context c,Reminder r){
        boolean sound=r.style!=0&&r.sound;
        int vibrate=r.style==0?0:r.vibration;
        String id="reminder."+r.style+"."+(sound?1:0)+"."+vibrate;
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm.getNotificationChannel(id)!=null)return id;
        String name=Reminder.modes[r.style]+(sound?" · 소리":" · 무음")+(vibrate==0?"":vibrate==1?" · 짧은 진동":" · 긴 진동");
        int importance=r.style==0?NotificationManager.IMPORTANCE_LOW:r.style==1?NotificationManager.IMPORTANCE_DEFAULT:NotificationManager.IMPORTANCE_HIGH;
        NotificationChannel ch=new NotificationChannel(id,name,importance);
        ch.setDescription("Dump 일정과 할 일 알림");
        ch.setSound(sound?Settings.System.DEFAULT_NOTIFICATION_URI:null,new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        if(vibrate>0)ch.setVibrationPattern(vibrate==1?new long[]{0,180}:new long[]{0,340,140,420,140,340});
        ch.enableVibration(vibrate!=0);
        nm.createNotificationChannel(ch);
        return id;
    }
    // Two device alarms cover the entire queue. The inexact one survives exact access revocation.
    static void arm(Records db){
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
    static void refresh(Records db,boolean rebuild){
        Context c=db.context;
        long now=System.currentTimeMillis();
        String t=Long.toString(now);
        String query=rebuild?"time<>'' AND type IN (1,2)":"(fire<>0 AND fire<="+t+") OR (later>0 AND later<="+t+")";
        for(Item i:db.read(query,"id")){
            boolean snoozed=i.later>0&&i.later<=now;
            boolean ringing=i.fire>0&&i.fire<=now;
            boolean recent=(ringing&&now-i.fire<=3600000)||(snoozed&&now-i.later<=3600000);
            Reminder r=rule(c,i.rule);
            if(i.timed()&&r.enabled&&recent&&allowed(c)&&!CalendarLink.externalAlarm(c,i.id))show(c,i,r,snoozed);
            if(snoozed||!r.enabled||!i.timed())i.later=0;
            if(ringing||rebuild||i.fire<0)i.fire=next(c,i,now);
            db.times(i);
        }
        arm(db);
    }
    static PendingIntent action(Context c,String name,long id){
        Intent in=new Intent(c,Alerts.class).setAction(name).setData(Uri.parse("dump://record/"+id)).putExtra("note",id);
        return PendingIntent.getBroadcast(c,2,in,FLAGS);
    }
    static void show(Context c,Item i,Reminder r,boolean snoozed){
        if(!allowed(c))return;
        boolean demo=i.id==0;
        String detail=demo?"알림이 이렇게 표시돼요":Parser.labels[i.type]+"  ·  "+i.time+(snoozed?"  ·  다시 알림":"");
        if(!demo&&!snoozed&&r.lead>0){
            ZonedDateTime when=Instant.ofEpochMilli(i.fire).atZone(ZoneId.systemDefault());
            if(!when.toLocalTime().equals(LocalTime.parse(i.time))){
                detail=when.plusMinutes(r.lead).format(DateTimeFormatter.ofPattern("M월 d일 HH:mm",Locale.KOREAN))+"  ·  미리 알림";
            }
        }
        Intent open=new Intent(c,MainActivity.class).setAction(OPEN).setData(Uri.parse("dump://record/"+i.id))
            .putExtra("note",i.id).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        Notification.Builder b=new Notification.Builder(c,channel(c,r)).setSmallIcon(R.drawable.bell)
            .setColor(Palette.current(c).fill).setContentTitle(i.title).setContentText(detail)
            .setCategory(Notification.CATEGORY_REMINDER).setAutoCancel(true).setShowWhen(true)
            .setVisibility(r.hidden?Notification.VISIBILITY_SECRET:Notification.VISIBILITY_PUBLIC)
            .setContentIntent(PendingIntent.getActivity(c,0,open,FLAGS));
        if(!demo){
            b.addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,r.snooze+"분 후 다시",action(c,DELAY,i.id)).build());
            b.addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,
                i.type==Parser.TASK&&r.repeat==0?"완료":"확인",action(c,DONE,i.id)).build());
        }else b.setTimeoutAfter(15000);
        try{c.getSystemService(NotificationManager.class).notify("dump."+i.id,1,b.build());}
        catch(SecurityException denied){/* Permission changed after the check. */}
    }
    public void onReceive(Context c,Intent in){
        String a=in.getAction();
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
                refresh(db,Intent.ACTION_TIMEZONE_CHANGED.equals(a)||Intent.ACTION_TIME_CHANGED.equals(a)||Intent.ACTION_BOOT_COMPLETED.equals(a));
                if(!FIRE.equals(a)){CalendarLink.watch(c);CalendarLink.changed(c);Widgets.refresh(c);}
            }
        }
    }
}
