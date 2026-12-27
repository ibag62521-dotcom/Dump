package app.isol.dump;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.time.LocalDate;
import java.util.*;

final class Records extends SQLiteOpenHelper {
    static final class Item {
        long id, cost;
        String title="",time="";
        LocalDate day=LocalDate.now();
        int type;
        boolean done, saved;
        Item(){}
        Item(Cursor c){
            id=c.getLong(0);title=c.getString(1);type=c.getInt(2);day=LocalDate.parse(c.getString(3));
            time=c.getString(4);cost=c.getLong(5);done=c.getInt(6)!=0;saved=c.getInt(7)!=0;
        }
        String subtitle(){
            String info=type==Parser.COST?Parser.won(cost):time.isEmpty()?"":time;
            return Parser.labels[type]+"  ·  "+day.toString().replace('-','.')+(info.isEmpty()?"":"  ·  "+info);
        }
    }
    Records(Context context){super(context,"dump.db",null,1);}
    public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,type INTEGER,day TEXT,time TEXT,cost INTEGER,done INTEGER,saved INTEGER)");
        db.execSQL("CREATE INDEX by_day ON notes(saved,day,time)");
    }
    public void onUpgrade(SQLiteDatabase db,int from,int to){
        throw new IllegalStateException("Missing migration "+from+" to "+to);
    }
    List<Item> read(String where,String order,String... args){
        ArrayList<Item> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().query("notes",null,where,args,null,null,order)){
            while(c.moveToNext())result.add(new Item(c));
        }
        return result;
    }
    void write(Item i){
        ContentValues v=new ContentValues();
        if(i.id!=0)v.put("id",i.id);
        v.put("title",i.title);v.put("day",i.day.toString());v.put("time",i.time);v.put("type",i.type);
        v.put("cost",i.cost);v.put("done",i.done);v.put("saved",i.saved);
        i.id=getWritableDatabase().replaceOrThrow("notes",null,v);
    }
    void savePair(Item first,Item second){
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try{write(first);write(second);db.setTransactionSuccessful();}
        finally{db.endTransaction();}
    }
    void remove(Item i){getWritableDatabase().delete("notes","id=?",new String[]{Long.toString(i.id)});}
}
