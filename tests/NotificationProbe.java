package app.isol.dump;

import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.view.View;
import android.view.MotionEvent;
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
    // Only the disposable emulator gets these two solid sample rows.
    private void glass(Context context){
        MainActivity a=(MainActivity)startActivitySync(new Intent(context,MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        waitForIdleSync();
        runOnMainSync(()->{
            check(a.homeFeed.getChildAt(0)==a.homeCard,"schedule must be first below the week");
            check(a.homeCard.getChildAt(1).getBackground() instanceof GlassSurface,"schedule glass overlay");
            // The actual card material must match the current dock's material at rest.
            GlassSurface card=a.surface(24),control=new GlassSurface(a,24,false);
            Bitmap cardImage=Bitmap.createBitmap(240,120,Bitmap.Config.ARGB_8888);
            Bitmap controlImage=Bitmap.createBitmap(240,120,Bitmap.Config.ARGB_8888);
            card.setBounds(0,0,240,120);control.setBounds(0,0,240,120);
            card.draw(new Canvas(cardImage));control.draw(new Canvas(controlImage));
            check(cardImage.sameAs(controlImage),"record cards must share the dock material");
            cardImage.recycle();controlImage.recycle();
            Records.Item sample=new Records.Item();sample.type=Parser.NOTE;
            sample.day=a.selected;sample.title="CI glass agenda";a.db.store(sample);
            android.widget.LinearLayout agenda=a.box(false);
            a.showAgenda(agenda,false);
            check(agenda.getBackground()==null&&agenda.getChildAt(2).getBackground()==null,
                "calendar agenda must remain unboxed, including when populated");
            a.db.remove(sample);a.render(false);
            a.body.removeAllViews();
            for(int color:new int[]{Color.RED,Color.BLUE}){
                View row=new View(a);row.setBackgroundColor(color);
                a.body.addView(row,a.lp(-1,a.scroll.getHeight()));
            }
        });
        waitForIdleSync();
        runOnMainSync(()->{
            GlassDock dock=a.dock;
            int w=dock.getWidth(),h=dock.getHeight(),viewport=a.scroll.getHeight();
            check(w>0&&h>0&&dock.getBottom()==viewport,"dock must overlay the scroll area");
            check(a.indicator.getBackground() instanceof GlassSurface,"missing selection lens");
            check(a.indicator.getWidth()>0&&a.nav.getPaddingLeft()==a.dp(6),"tab inset");
            // Finish only the material animator here to avoid timing assumptions
            // about the emulator or the user animation scale.
            GlassSurface lens=(GlassSurface)a.indicator.getBackground();
            long now=SystemClock.uptimeMillis();
            float tx=a.indicator.getX()+a.indicator.getWidth()*.5f,ty=a.nav.getHeight()*.5f;
            for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_CANCEL}){
                MotionEvent event=MotionEvent.obtain(now,now,action,tx,ty,0);
                a.nav.dispatchTouchEvent(event);event.recycle();
                lens.jumpToCurrentState();
                if(action==MotionEvent.ACTION_DOWN){
                    check(lens.lift()==1&&a.indicator.getScaleY()>1,"no contact lift");
                    float over=(a.indicator.getScaleX()-1)*a.indicator.getWidth()*.5f;
                    check(a.indicator.getX()>=over,"lens crossed navigation edge");
                }else{
                    check(lens.lift()==0&&a.indicator.getScaleY()==1&&a.indicator.getScaleX()==1,"cancel did not restore lens");
                }
            }
            android.view.ViewGroup entry=(android.view.ViewGroup)dock.getChildAt(0);
            View field=entry.getChildAt(0),mic=entry.getChildAt(2);
            check(field.getBackground() instanceof GlassSurface&&mic.getBackground() instanceof GlassSurface,"split glass controls");
            check(mic.getWidth()==mic.getHeight()&&mic.getWidth()>=a.dp(48),"round mic target");
            check(mic.getLeft()-field.getRight()==a.dp(9),"mic gap");
            int gap=(mic.getLeft()+field.getRight())/2,mid=entry.getHeight()/2;
            Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(b);
            for(int i=0;i<2;i++){
                a.scroll.scrollTo(0,viewport*i);
                b.eraseColor(Color.TRANSPARENT);
                dock.draw(c);
                check(Color.alpha(b.getPixel(gap,mid))==0,"gap must expose the scrolling surface");
                int micSample=b.getPixel(mic.getLeft()+a.dp(8),mid);
                check(i==0?Color.red(micSample)>Color.blue(micSample)+25:
                    Color.blue(micSample)>Color.red(micSample)+25,"mic must sample its own background");
                for(int y:new int[]{dock.getChildAt(0).getHeight()/2,a.nav.getTop()+a.nav.getHeight()/2}){
                    int pixel=b.getPixel(w/2,y);
                    int difference=Color.red(pixel)-Color.blue(pixel);
                    check(i==0?difference>25:difference< -25,"backdrop failed to follow scroll");
                }
            }
            a.scroll.scrollTo(0,a.body.getHeight());
            check(a.body.getChildAt(1).getBottom()-a.scroll.getScrollY()<dock.getTop(),"last row covered");
            a.finish();
        });
    }
    public void onStart(){
        Context c=getTargetContext();Bundle result=new Bundle();
        try(Records db=new Records(c)){
            if("glass".equals(scenario)){glass(c);}
            else if("blocked".equals(scenario)){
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
