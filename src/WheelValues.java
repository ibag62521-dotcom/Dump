package app.isol.dump;
import java.time.LocalTime;
import java.util.Locale;

final class WheelValues {
    static LocalTime clock(int meridiem,int hour,int minute){
        return LocalTime.of(hour%12+12*meridiem,minute);
    }
    static String clockText(LocalTime t){return String.format(Locale.ROOT,"%02d:%02d",t.getHour(),t.getMinute());}
    static LocalTime parseClock(String raw){
        String s=raw.trim();
        if(s.matches("[0-9]{4}"))s=s.substring(0,2)+":"+s.substring(2);
        if(!s.matches("[0-9]{1,2}:[0-9]{2}"))return null;
        String[] parts=s.split(":");
        int h=Integer.parseInt(parts[0]),m=Integer.parseInt(parts[1]);
        return h<24&&m<60?LocalTime.of(h,m):null;
    }
    static Integer parseMinutes(String raw,boolean lead){
        String s=raw.trim();
        if(!s.matches("[0-9]{1,4}"))return null;
        int n=Integer.parseInt(s);
        return n>=(lead?0:1)&&n<=1440?n:null;
    }
    static int duration(int hour,int minute,boolean lead){return Math.max(lead?0:1,Math.min(1440,hour*60+minute));}
    static int move(int value,int min,int max,int delta,boolean wrap){
        return wrap?min+Math.floorMod(value-min+delta,max-min+1):Math.max(min,Math.min(max,value+delta));
    }
}
