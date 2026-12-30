package app.isol.dump;

import java.time.LocalDate;
import static app.isol.dump.Parser.*;
import app.isol.dump.Records.Item;

/** Null means leave the value alone. Empty strings explicitly clear a time or override. */
final class BulkEdit {
    LocalDate day;
    String clock,rule,expense;
    Integer type;
    Boolean done,saved;

    int target(Item i){return i.type==COST||type==null?i.type:type;}
    boolean schedule(Item i){return target(i)==EVENT||target(i)==TASK;}
    boolean hasTime(Item i){return schedule(i)&&!(clock==null?i.time:clock).isEmpty();}
    Item project(Item source){
        Item i=new Item(source);
        if(day!=null)i.day=day;
        if(saved!=null)i.saved=saved;
        i.type=target(source);
        if(i.type==COST){
            if(expense!=null){
                if(expense.isEmpty())i.iconKey="";
                else if(!ExpenseIcons.ALL.get(expense).group.equals(i.category()))i.iconKey=expense;
            }
        }else{
            if(schedule(source)){
                if(clock!=null)i.time=clock;
                if(rule!=null&&hasTime(source))i.rule=rule;
            }else if(source.type!=NOTE){
                i.time="";i.rule="";
            }
            if(i.type==TASK){if(done!=null)i.done=done;}
            else i.done=false;
        }
        if(i.type!=source.type||!i.day.equals(source.day)||!i.time.equals(source.time))i.refreshSummary();
        return i;
    }
}
