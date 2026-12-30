package app.isol.dump;

import android.app.*;
import android.content.*;
import android.os.*;
import android.service.notification.StatusBarNotification;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Separate instrumentation APK, signed with the CI-only throwaway key. */
public final class NotificationProbe extends Instrumentation {
    String scenario;
    public void onCreate(Bundle args){super.onCreate(args);scenario=args.getString("scenario","modes");start();}
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    Notification posted(Context c,long id){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        for(int attempt=0;attempt<100;attempt++){
            for(StatusBarNotification n:nm.getActiveNotifications())
                if(("dump."+id).equals(n.getTag()))return n.getNotification();
            SystemClock.sleep(150);
        }
        throw new AssertionError("No notification for "+id);
    }
    Records.Item fixture(Records db,int style,int lead){
        Reminder r=new Reminder();r.style=style;r.lead=lead;r.hidden=false;r.atTime=true;
        Records.Item i=new Records.Item();i.type=style%2==0?Parser.TASK:Parser.EVENT;
        i.rule=r.encode();i.title="Mode "+style;
        ZonedDateTime due=ZonedDateTime.now().plusSeconds(lead==0?5:12).withNano(0).plusMinutes(lead);
        i.day=due.toLocalDate();i.time=due.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm:ss",Locale.ROOT));
        db.store(i);check(i.fire>System.currentTimeMillis(),"not scheduled");
        Alerts.arm(db);return i;
    }
    public void onStart(){
        Context c=getTargetContext();Bundle result=new Bundle();
        try(Records db=new Records(c)){
            if("blocked".equals(scenario)){
                check(!Alerts.allowed(c),"expected denied permission");
                Records.Item i=fixture(db,1,0);
                SystemClock.sleep(6200);
                Alerts.refresh(db,false);
                check(db.find(i.id).fire==i.fire,"blocked delivery was consumed");
            }else if("restore".equals(scenario)){
                check(Alerts.allowed(c),"expected grant");
                Records.Item i=db.read("title='Mode 1'","id").get(0);
                Alerts.refresh(db,false);
                posted(c,i.id);check(db.find(i.id).fire==0,"replayed delivery not consumed");
                db.remove(i);
            }else if("locked".equals(scenario)){
                check(Alerts.exact(c)&&Alerts.fullScreenAllowed(c),"alarm/fullscreen access");
                fixture(db,3,10);
            }else{
                check(Alerts.allowed(c)&&Alerts.exact(c),"missing access");
                check(c.getSystemService(PowerManager.class).isInteractive()
                    &&!c.getSystemService(KeyguardManager.class).isKeyguardLocked(),"expected unlocked screen");
                for(int mode=0;mode<4;mode++){
                    Records.Item i=fixture(db,mode,0);
                    Notification n=posted(c,i.id);
                    check(n.getChannelId().startsWith("reminder."+mode+"."),"wrong mode");
                    check(n.contentIntent!=null&&n.actions.length==2,"missing controls");
                    check(n.fullScreenIntent==null,"unexpected full-screen intent while using phone");
                    if(mode==3){
                        check(Notification.CATEGORY_REMINDER.equals(n.category),"unlocked popup category");
                        check(!n.getChannelId().endsWith(".app-volume"),"popup needs channel sound");
                    }
                    NotificationChannel ch=c.getSystemService(NotificationManager.class).getNotificationChannel(n.getChannelId());
                    check(ch.getImportance()==(mode==0?2:mode==1?3:4),"importance");
                    if(mode==0)check(!ch.shouldVibrate()&&ch.getSound()==null,"silent");
                    if(mode==1){
                        n.actions[0].actionIntent.send();
                        for(int k=0;k<40&&db.find(i.id).later==0;k++)SystemClock.sleep(100);
                        Records.Item later=db.find(i.id);check(later.later>System.currentTimeMillis(),"snooze missing");
                        later.later=System.currentTimeMillis()+3000;db.times(later);Alerts.arm(db);
                        check(posted(c,i.id).extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("다시 알림"),"snooze not delivered");
                    }
                    db.remove(i);SystemClock.sleep(500);
                }
            }
            result.putString("stream","DUMP_PROBE_OK "+scenario+"\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable error){result.putString("stream",android.util.Log.getStackTraceString(error));finish(Activity.RESULT_CANCELED,result);}
    }
}
