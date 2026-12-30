package app.isol.dump;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.time.*;
import java.util.*;

final class Records extends SQLiteOpenHelper {
    static final class Item {
        long id,cost,fire,later;
        String title="",time="",rule="",iconKey="",noteSummary="";
        LocalDate day=LocalDate.now();
        int type;
        boolean done,saved;
        Item(){}
        Item(Item i){
            id=i.id;title=i.title;type=i.type;day=i.day;time=i.time;cost=i.cost;
            done=i.done;saved=i.saved;rule=i.rule;fire=i.fire;later=i.later;iconKey=i.iconKey;noteSummary=i.noteSummary;
        }
        boolean matches(Item other){
            return other!=null&&id==other.id&&type==other.type&&day.equals(other.day)&&time.equals(other.time)
                &&title.equals(other.title)&&cost==other.cost&&done==other.done&&saved==other.saved
                &&rule.equals(other.rule)&&iconKey.equals(other.iconKey)&&noteSummary.equals(other.noteSummary);
        }
        Item(Cursor c){
            id=c.getLong(0);title=c.getString(1);type=c.getInt(2);day=LocalDate.parse(c.getString(3));
            time=c.getString(4);cost=c.getLong(5);done=c.getInt(6)!=0;saved=c.getInt(7)!=0;
            rule=c.getString(8);fire=c.getLong(9);later=c.getLong(10);iconKey=c.getString(11);noteSummary=c.getString(12);
            // Refresh stale no-op summaries from earlier releases without moving a relative date.
            if(type==Parser.NOTE&&organized()&&noteSummary.equals(title.trim()))
                noteSummary=NoteSummary.organize(title,LocalDate.now(),day,true,type,time,cost).text;
        }
        ExpenseIcons icon(){return ExpenseIcons.resolve(displayTitle(),iconKey);}
        String category(){return type==Parser.COST?icon().group:Parser.labels[type];}
        boolean timed(){return !saved&&!done&&!time.isEmpty()&&(type==Parser.EVENT||type==Parser.TASK);}
        boolean organized(){return !noteSummary.isEmpty();}
        void refreshSummary(){
            if(organized())noteSummary=NoteSummary.organize(title,LocalDate.now(),day,true,type,time,cost).text;
        }
        String displayTitle(){return organized()?noteSummary:type==Parser.COST?Expense.legacy(title):title;}
        String subtitle(){
            String info=type==Parser.COST?Parser.won(cost):time.isEmpty()?"":time;
            return Parser.labels[type]+"  ·  "+day.toString().replace('-','.')+(info.isEmpty()?"":"  ·  "+info);
        }
    }
    final Context context;
    Records(Context context){super(context,"dump.db",null,4);this.context=context.getApplicationContext();}
    public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,type INTEGER,day TEXT,time TEXT,cost INTEGER,done INTEGER,saved INTEGER)");
        db.execSQL("CREATE INDEX by_day ON notes(saved,day,time)");
        onUpgrade(db,1,4);
    }
    public void onUpgrade(SQLiteDatabase db,int from,int to){
        if(from<2)upgradeReminders(db);
        if(from<3)db.execSQL("ALTER TABLE notes ADD COLUMN icon TEXT NOT NULL DEFAULT ''");
        if(from<4)db.execSQL("ALTER TABLE notes ADD COLUMN note_summary TEXT NOT NULL DEFAULT ''");
    }
    private void upgradeReminders(SQLiteDatabase db){
        db.execSQL("ALTER TABLE notes ADD COLUMN rule TEXT NOT NULL DEFAULT ''");
        db.execSQL("ALTER TABLE notes ADD COLUMN fire INTEGER NOT NULL DEFAULT 0");
        db.execSQL("ALTER TABLE notes ADD COLUMN later INTEGER NOT NULL DEFAULT 0");
        db.execSQL("CREATE INDEX next_fire ON notes(fire)");
        db.execSQL("CREATE INDEX next_later ON notes(later)");
        db.execSQL("UPDATE notes SET fire=-1 WHERE saved=0 AND done=0 AND type IN (1,2) AND time<>''");
    }
    List<Item> read(String where,String order,String... args){
        ArrayList<Item> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().query("notes",null,where,args,null,null,order)){
            while(c.moveToNext())result.add(new Item(c));
        }
        return result;
    }
    Set<LocalDate> recordedDays(LocalDate from,LocalDate until){
        Set<LocalDate> days=new HashSet<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT DISTINCT day FROM notes WHERE saved=0 AND day>=? AND day<?",new String[]{from.toString(),until.toString()})){
            while(c.moveToNext())days.add(LocalDate.parse(c.getString(0)));
        }
        return days;
    }
    Item find(long id){
        List<Item> rows=read("id=?","id",Long.toString(id));
        return rows.isEmpty()?null:rows.get(0);
    }
    void store(Item i){
        ContentValues v=new ContentValues();
        if(i.id!=0)v.put("id",i.id);
        v.put("title",i.title);v.put("day",i.day.toString());v.put("time",i.time);v.put("type",i.type);
        v.put("note_summary",i.noteSummary);
        v.put("icon",i.type==Parser.COST?i.iconKey:"");
        v.put("cost",i.cost);v.put("done",i.done);v.put("saved",i.saved);v.put("rule",i.rule);
        i.fire=Alerts.next(context,i,System.currentTimeMillis());
        i.later=0;v.put("fire",i.fire);v.put("later",0);
        i.id=getWritableDatabase().replaceOrThrow("notes",null,v);
    }
    void times(Item i){
        ContentValues v=new ContentValues();v.put("fire",i.fire);v.put("later",i.later);
        getWritableDatabase().update("notes",v,"id=?",new String[]{Long.toString(i.id)});
    }
    void changed(){Widgets.refresh(context);CalendarLink.changed(context);}
    void write(Item i){store(i);Alerts.clear(context,i.id);Alerts.arm(this);changed();}
    void saveAll(Item... items){
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try{for(Item item:items)store(item);db.setTransactionSuccessful();}
        finally{db.endTransaction();}
        for(Item item:items)Alerts.clear(context,item.id);
        Alerts.arm(this);changed();
    }
    static final class Changes {
        final List<Item> before=new ArrayList<>(),after=new ArrayList<>();
    }
    // Validate all edited rows in one transaction, including on undo. A newer calendar
    // edit or a deletion must never be silently overwritten by an old selection.
    Changes editSelected(List<Item> rows,BulkEdit edit){
        return updateSelected(rows,edit,null);
    }
    boolean undoSelected(Changes changes){
        return updateSelected(changes.after,null,changes.before)!=null;
    }
    private Changes updateSelected(List<Item> rows,BulkEdit edit,List<Item> restore){
        Changes result=new Changes();
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try{
            for(int n=0;n<rows.size();n++){
                Item expected=rows.get(n),current=find(expected.id);
                if(!expected.matches(current))return null;
                Item next=restore==null?edit.project(current):new Item(restore.get(n));
                if(current.matches(next))continue;
                long fire=next.fire,later=next.later;
                store(next);
                if(restore!=null){next.fire=fire;next.later=later;times(next);}
                result.before.add(current);result.after.add(next);
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        if(!result.after.isEmpty()){
            for(Item item:result.before)if(item.timed())Alerts.clear(context,item.id);
            Alerts.refresh(this,false);changed();
        }
        return result;
    }
    // Read the latest reminder and snooze values inside the same transaction.
    List<Item> removeSelected(Collection<Long> ids){
        List<Item> removed=new ArrayList<>();
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try{
            for(long id:ids){
                Item item=find(id);
                if(item!=null&&db.delete("notes","id=?",new String[]{Long.toString(id)})==1)
                    removed.add(item);
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        for(Item item:removed)if(item.type==Parser.EVENT||item.type==Parser.TASK)Alerts.clear(context,item.id);
        Alerts.arm(this);changed();
        return removed;
    }
    void restoreSelected(List<Item> removed){
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try{
            for(Item item:removed){
                long fire=item.fire,later=item.later;
                store(item);
                item.fire=fire;item.later=later;times(item);
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        Alerts.refresh(this,false);changed();
    }
    void remove(Item i){
        getWritableDatabase().delete("notes","id=?",new String[]{Long.toString(i.id)});
        Alerts.clear(context,i.id);Alerts.arm(this);changed();
    }
}
