package app.isol.dump;

import java.time.*;
import java.time.temporal.ChronoUnit;

final class Reminder {
    static final String[] modes={"조용히","일반","팝업","전체 화면"};
    static final String[] repeats={"한 번","매일","평일","매주","매월"};
    boolean enabled=true,atTime=true,sound=true,hidden=true;
    int lead=0,repeat=0,style=2,vibration=1,snooze=10;
    String fullSound="";
    int fullVolume=100;
    Reminder(){}
    Reminder(String raw){
        if(raw==null||raw.isEmpty())return;
        String[] v=raw.split(",",10);
        enabled=v[0].equals("1");lead=Integer.parseInt(v[1]);atTime=v[2].equals("1");
        repeat=Integer.parseInt(v[3]);style=Integer.parseInt(v[4]);sound=v[5].equals("1");
        vibration=Integer.parseInt(v[6]);snooze=Integer.parseInt(v[7]);hidden=v[8].equals("1");
        if(v.length>9){
            String extra=v[9];
            if(extra.startsWith("volume=")&&extra.contains(";")){
                int end=extra.indexOf(';');
                try{fullVolume=Math.max(0,Math.min(100,Integer.parseInt(extra.substring(7,end))));}
                catch(NumberFormatException ignored){}
                fullSound=extra.substring(end+1);
            }else fullSound=extra;
        }
    }
    String encode(){
        return (enabled?1:0)+","+lead+","+(atTime?1:0)+","+repeat+","+style+","+(sound?1:0)+","+vibration+","+snooze+","+(hidden?1:0)+(fullVolume!=100?",volume="+fullVolume+";"+fullSound:fullSound.isEmpty()?"":","+fullSound);
    }
    boolean fullScreen(){return style==3;}
    boolean fullSoundEnabled(){return enabled&&fullScreen()&&sound&&fullVolume>0;}
    enum Presentation { STANDARD, POPUP, FULL_SCREEN, LOCKED_NOTICE }
    // Decide at delivery time, including each lead, due and snoozed occurrence.
    Presentation presentation(boolean interactive,boolean keyguard,boolean canLaunch){
        if(!enabled||!fullScreen())return Presentation.STANDARD;
        if(interactive&&!keyguard)return Presentation.POPUP;
        return canLaunch?Presentation.FULL_SCREEN:Presentation.LOCKED_NOTICE;
    }
    boolean hideContent(boolean locked){return hidden&&locked;}
    String leadLabel(){
        if(lead==0)return "정시";
        return lead%1440==0?lead/1440+"일 전":lead%60==0?lead/60+"시간 전":lead+"분 전";
    }
    String timing(){
        return leadLabel()+(lead>0&&atTime?" + 정시":"");
    }
    String summary(){
        if(!enabled)return "끔";
        return timing()+" · "+modes[style]+(repeat==0?"":" · "+repeats[repeat]);
    }
    // A 24-hour lead has the same wall clock as the event. Check the actual
    // recurrence dates, including month end and time zone transitions.
    boolean isEarly(LocalDate base,String clock,long fire,ZoneId zone){
        if(lead<=0||fire<=0||clock.isEmpty())return false;
        if(!atTime)return true;
        LocalTime time=LocalTime.parse(clock);
        LocalDate day=Instant.ofEpochMilli(fire).atZone(zone).toLocalDate();
        boolean due=day.atTime(time).atZone(zone).toInstant().toEpochMilli()==fire&&!day.isBefore(base)
            &&(repeat==0?day.equals(base):repeat==1?true:repeat==2?day.getDayOfWeek().getValue()<=5:
               repeat==3?day.getDayOfWeek()==base.getDayOfWeek():
               day.equals(base.plusMonths(ChronoUnit.MONTHS.between(YearMonth.from(base),YearMonth.from(day)))));
        return !due;
    }
    // If the OS delayed a lead past the event, deliver the due alert once.
    long effectiveFire(LocalDate base,String clock,long fire,long now,ZoneId zone){
        if(lead>0&&atTime&&fire>0&&fire<=now&&isEarly(base,clock,fire,zone)){
            long due=fire+lead*60000L;
            if(due<=now)return due;
        }
        return fire;
    }
    // Enumerate only dates near the next occurrence. A lead can cross midnight.
    long next(LocalDate base,String clock,long now,ZoneId zone){
        if(!enabled||clock.isEmpty())return 0;
        LocalTime time=LocalTime.parse(clock);
        LocalDate today=Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        LocalDate day=base;
        long month=0;
        if(repeat==1||repeat==2){if(today.isAfter(day))day=today;}
        if(repeat==3)day=base.plusWeeks(Math.max(0,ChronoUnit.DAYS.between(base,today)/7));
        if(repeat==4){
            month=Math.max(0,ChronoUnit.MONTHS.between(YearMonth.from(base),YearMonth.from(today)));
            day=base.plusMonths(month);
        }
        long best=Long.MAX_VALUE;
        for(int n=0;n<12;n++){
            long due=day.atTime(time).atZone(zone).toInstant().toEpochMilli();
            long early=due-lead*60000L;
            if(repeat!=2||day.getDayOfWeek().getValue()<=5){
                if(lead>0&&early>now)best=Math.min(best,early);
                if((lead==0||atTime)&&due>now)best=Math.min(best,due);
            }
            if(repeat==0||early>=best)break;
            if(repeat==4)day=base.plusMonths(++month);
            else day=day.plusDays(repeat==3?7:1);
        }
        return best==Long.MAX_VALUE?0:best;
    }
}
