package app.isol.dump;

import android.app.job.*;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.*;
import android.provider.CalendarContract;
import android.provider.CalendarContract.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import app.isol.dump.Records.Item;

/** Sync only events explicitly linked to Dump. A calendar is identified by
 * its provider id AND owning account. No Google tokens are handled here. */
public final class CalendarLink extends JobService {
    static final String READ="android.permission.READ_CALENDAR",WRITE="android.permission.WRITE_CALENDAR";
    static final int WATCH=1701,PERIOD=1702;
    static final ScheduledExecutorService queue=Executors.newSingleThreadScheduledExecutor();
    static final Handler ui=new Handler(Looper.getMainLooper());
    static final String DONE="app.isol.dump.SYNCED";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("calendarLink",0);}
    static boolean allowed(Context c){return c.checkSelfPermission(READ)==0&&c.checkSelfPermission(WRITE)==0;}
    static boolean active(Context c){return !prefs(c).getString("target","").isEmpty()&&allowed(c);}
    static boolean externalAlarm(Context c,long id){
        SharedPreferences p=prefs(c);
        return active(c)&&p.getBoolean("alarms",false)&&p.getBoolean("linked."+p.getString("target","")+"."+id,false);
    }
    static class Target {
        final long id;final String title,account,key;
        Target(Cursor q){
            id=q.getLong(0);title=q.getString(1);account=q.getString(2);
            key=id+"|"+q.getString(3)+"|"+account;
        }
    }
    static List<Target> targets(Context c){
        ArrayList<Target> list=new ArrayList<>();
        if(allowed(c))try(Cursor q=c.getContentResolver().query(Calendars.CONTENT_URI,
            new String[]{Calendars._ID,Calendars.CALENDAR_DISPLAY_NAME,Calendars.ACCOUNT_NAME,Calendars.ACCOUNT_TYPE},
            Calendars.CALENDAR_ACCESS_LEVEL+">=? AND "+Calendars.SYNC_EVENTS+"=1",
            new String[]{""+Calendars.CAL_ACCESS_CONTRIBUTOR},Calendars.CALENDAR_DISPLAY_NAME)){
            if(q!=null)while(q.moveToNext())list.add(new Target(q));
        }catch(RuntimeException ignored){}
        return list;
    }
    static void watch(Context c){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(!active(c)){js.cancel(WATCH);js.cancel(PERIOD);return;}
        ComponentName cn=new ComponentName(c,CalendarLink.class);
        if(js.getPendingJob(PERIOD)==null)js.schedule(new JobInfo.Builder(PERIOD,cn).setPeriodic(3600000).setPersisted(true).build());
        if(js.getPendingJob(WATCH)==null)trigger(js,cn);
    }
    static void trigger(JobScheduler js,ComponentName cn){
        js.schedule(new JobInfo.Builder(WATCH,cn).addTriggerContentUri(new JobInfo.TriggerContentUri(
            Uri.parse("content://com.android.calendar"),JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS))
            .setTriggerContentUpdateDelay(1800).setTriggerContentMaxDelay(8000).build());
    }
    public boolean onStartJob(JobParameters params){
        if(!active(this))return false;
        run(this,()->{
            if(params.getJobId()==WATCH&&active(this))trigger(getSystemService(JobScheduler.class),new ComponentName(this,CalendarLink.class));
            jobFinished(params,false);
        });
        return true;
    }
    public boolean onStopJob(JobParameters params){return true;}
    static void changed(Context c){
        if(active(c))run(c,null);
    }
    static void run(Context c,Runnable callback){
        Context app=c.getApplicationContext();
        queue.execute(()->{
            try {
                if(active(app))try(Records db=new Records(app)){new Session(app,db).sync();}
            }catch(RuntimeException ex){prefs(app).edit().putString("error","동기화가 중단됐어요. 권한과 계정을 확인해 주세요.").apply();}
            finally{if(callback!=null)ui.post(callback);}
        });
    }
    static String stamp(Item i){return i.day+"|"+i.time+"|"+i.title;}
    static final class Event {
        long id,start,end;String name;boolean all,complex;
        Event(long id){this.id=id;}
        Event(Cursor q){
            id=q.getLong(0);name=q.getString(1);start=q.getLong(2);end=q.getLong(3);all=q.getInt(4)!=0;
            complex=q.getString(5)!=null||q.getString(6)!=null||q.getInt(7)!=0||q.getString(8)!=null;
        }
        String state(){return start+"|"+all+"|"+name;}
        void copy(Item i){
            ZonedDateTime when=Instant.ofEpochMilli(start).atZone(all?ZoneOffset.UTC:ZoneId.systemDefault());
            i.day=when.toLocalDate();i.time=all?"":when.format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT));
            i.title=name==null||name.trim().isEmpty()?"제목 없는 일정":name;
        }
    }
    static final class Session {
        final Context c;final Records db;final SharedPreferences p;final ContentResolver cr;
        final String key;final boolean two,tasks,calendarAlarm;final long cutoff;
        final SQLiteDatabase sql;Target target;boolean localChanged,rebuild;int skipped;
        final Set<Long> linked=new HashSet<>();
        final Map<Long,Event> remote=new HashMap<>();
        final Set<String> existing=new HashSet<>();
        Session(Context c,Records db){
            this.c=c;this.db=db;p=prefs(c);cr=c.getContentResolver();sql=db.getWritableDatabase();
            key=p.getString("target","");two=p.getBoolean("two",true);tasks=p.getBoolean("tasks",false);
            calendarAlarm=p.getBoolean("alarms",false);cutoff=p.getLong("cutoff",0);
        }
        void check(){if(!key.equals(p.getString("target",""))||key.isEmpty())throw new IllegalStateException();}
        void sync(){
            for(Target t:targets(c))if(t.key.equals(key))target=t;
            if(target==null){p.edit().putString("error","연결한 캘린더를 찾을 수 없어요.").apply();return;}
            sql.execSQL("CREATE TABLE IF NOT EXISTS links(account TEXT,note INTEGER,event INTEGER,local TEXT,external TEXT,alarm INTEGER,PRIMARY KEY(account,note),UNIQUE(account,event))");
            String[] fields={Events._ID,Events.TITLE,Events.DTSTART,Events.DTEND,Events.ALL_DAY,Events.RRULE,Events.RDATE,Events.HAS_ATTENDEE_DATA,Events.ORIGINAL_ID};
            try(Cursor q=cr.query(Events.CONTENT_URI,fields,Events.CALENDAR_ID+"=? AND "+Events.DELETED+"=0",new String[]{""+target.id},null)){
                if(q==null)throw new IllegalStateException();
                while(q.moveToNext()){
                    Event e=new Event(q);remote.put(e.id,e);
                    Item temp=new Item();e.copy(temp);existing.add(stamp(temp));
                }
            }
            List<Link> links=new ArrayList<>();
            try(Cursor q=sql.rawQuery("SELECT note,event,local,external,alarm FROM links WHERE account=?",new String[]{key})){
                while(q.moveToNext())links.add(new Link(q));
            }
            try{
                for(Link link:links){check();linked.add(link.id);syncOne(link);}
                for(Item i:db.read("saved=0 AND id>? AND type IN (1,2)","id",""+cutoff)){
                    if(linked.contains(i.id)||i.type==Parser.TASK&&!tasks||i.done)continue;
                    check();
                    if(existing.contains(stamp(i))){skipped++;continue;}
                    Event e=put(i,null);existing.add(stamp(i));remember(i,e,false);if(calendarAlarm&&!e.all)alarm(i,e,true);
                }
                check();
                p.edit().putLong("last",System.currentTimeMillis()).putString("error",skipped==0?"":skipped+"개는 중복 또는 변경 충돌로 건너뛰었어요.").apply();
            }finally{
                if(localChanged||rebuild)Alerts.refresh(db,true);
                if(localChanged){Widgets.refresh(c);c.sendBroadcast(new Intent(DONE).setPackage(c.getPackageName()));}
            }
        }
        static class Link {
            long id,event;String before,external;boolean alarm;
            Link(Cursor q){id=q.getLong(0);event=q.getLong(1);before=q.getString(2);external=q.getString(3);alarm=q.getInt(4)!=0;}
        }
        void forget(long id){
            sql.delete("links","account=? AND note=?",new String[]{key,""+id});
            p.edit().remove("linked."+key+"."+id).apply();rebuild=true;
        }
        void remember(Item i,Event e,boolean alarm){
            sql.execSQL("INSERT OR REPLACE INTO links VALUES (?,?,?,?,?,?)",new Object[]{key,i.id,e.id,stamp(i),e.state(),alarm?1:0});
            p.edit().putBoolean("linked."+key+"."+i.id,alarm).apply();
        }
        void syncOne(Link l){
            Item i=db.find(l.id);Event e=remote.get(l.event);
            if(i!=null&&(i.saved||i.type==Parser.TASK&&!tasks))return;
            if(e!=null&&e.complex){skipped++;return;}
            boolean changedOutside=e!=null&&!l.external.equals(e.state());
            String pending="missing."+key+"."+l.id;
            if(i==null||i.type!=Parser.EVENT&&i.type!=Parser.TASK){
                if(e!=null&&!changedOutside){
                    // Wait past the six-second undo bar, then re-read both sides.
                    long now=System.currentTimeMillis(),first=p.getLong(pending,0);
                    if(first==0||now<first){
                        p.edit().putLong(pending,now).apply();
                        queue.schedule(()->changed(c),8,TimeUnit.SECONDS);return;
                    }
                    if(now-first<7500)return;
                    if(cr.delete(ContentUris.withAppendedId(Events.CONTENT_URI,e.id),null,null)!=1)return;
                }
                p.edit().remove(pending).apply();forget(l.id);return;
            }
            if(p.contains(pending))p.edit().remove(pending).apply();
            boolean edited=!stamp(i).equals(l.before);
            if(e==null){
                if(!two){if(edited){forget(i.id);linked.remove(i.id);}return;}
                if(edited){skipped++;return;}
                i.saved=true;
                if(storeIfCurrent(i,l.before))forget(i.id);
                return;
            }
            if(changedOutside&&two){
                Item updated=new Item();e.copy(updated);
                if(edited&&!stamp(updated).equals(stamp(i))){skipped++;return;}
                e.copy(i);if(!edited&&!storeIfCurrent(i,l.before))return;
                remember(i,e,l.alarm);
            }else if(edited){
                if(changedOutside){skipped++;return;}
                e=put(i,e);remember(i,e,l.alarm);
            }
            boolean needs=calendarAlarm&&!e.all&&!i.done;
            if(l.alarm!=needs)alarm(i,e,needs);
        }
        boolean storeIfCurrent(Item i,String expected){
            sql.beginTransaction();
            try{
                Item latest=db.find(i.id);
                if(latest==null||!expected.equals(stamp(latest))||latest.saved||latest.type!=i.type)return false;
                latest.day=i.day;latest.time=i.time;latest.title=i.title;latest.saved=i.saved;
                latest.refreshSummary();
                db.store(latest);sql.setTransactionSuccessful();localChanged=true;
            }finally{sql.endTransaction();}
            Alerts.clear(c,i.id);return true;
        }
        Event put(Item i,Event old){
            boolean all=i.time.isEmpty();
            ZoneId zone=all?ZoneId.of("UTC"):ZoneId.systemDefault();
            long start=i.day.atTime(all?LocalTime.MIDNIGHT:LocalTime.parse(i.time)).atZone(zone).toInstant().toEpochMilli();
            long duration=old!=null&&old.all==all&&old.end>old.start?old.end-old.start:all?86400000L:3600000L;
            ContentValues v=new ContentValues();
            v.put(Events.TITLE,i.title);v.put(Events.DTSTART,start);v.put(Events.DTEND,start+duration);
            v.put(Events.ALL_DAY,all?1:0);v.put(Events.EVENT_TIMEZONE,zone.getId());
            if(old==null){
                v.put(Events.CALENDAR_ID,target.id);
                Uri uri=cr.insert(Events.CONTENT_URI,v);
                if(uri==null)throw new IllegalStateException();
                old=new Event(ContentUris.parseId(uri));
            }else if(cr.update(ContentUris.withAppendedId(Events.CONTENT_URI,old.id),v,null,null)!=1)throw new IllegalStateException();
            old.name=i.title;old.start=start;old.end=start+duration;old.all=all;
            return old;
        }
        void alarm(Item i,Event e,boolean enable){
            String own="reminder."+key+"."+e.id;
            if(enable){
                try(Cursor q=cr.query(Reminders.CONTENT_URI,new String[]{Reminders._ID},Reminders.EVENT_ID+"=?",new String[]{""+e.id},null)){
                    if(q==null)throw new IllegalStateException();
                    if(!q.moveToFirst()){
                        ContentValues v=new ContentValues();v.put(Reminders.EVENT_ID,e.id);v.put(Reminders.MINUTES,0);v.put(Reminders.METHOD,Reminders.METHOD_ALERT);
                        Uri uri=cr.insert(Reminders.CONTENT_URI,v);
                        if(uri==null)throw new IllegalStateException();
                        p.edit().putLong(own,ContentUris.parseId(uri)).apply();
                    }
                }
            }else if(p.contains(own)){
                cr.delete(Reminders.CONTENT_URI,Reminders._ID+"=? AND "+Reminders.EVENT_ID+"=? AND "+Reminders.MINUTES+"=0",new String[]{""+p.getLong(own,-1),""+e.id});
                p.edit().remove(own).apply();
            }
            remember(i,e,enable);rebuild=true;
        }
    }
}
