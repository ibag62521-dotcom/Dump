package app.isol.dump;

import java.time.*;
import java.util.regex.*;
import java.text.NumberFormat;
import java.util.Locale;

final class Parser {
    static final int NOTE=0, EVENT=1, TASK=2, COST=3;
    static final String[] labels={"메모","일정","할 일","지출"};
    static final Pattern MONEY=Pattern.compile("(?<![0-9.,])([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+(?:[.][0-9]+)?)\\s*(만|천)?\\s*원");
    static final Pattern CLOCK=Pattern.compile("(?<!\\d)(오전|오후|저녁|아침|밤)?\\s*([01]?\\d|2[0-3])(?::([0-5]\\d)|시(?:\\s*([0-5]?\\d)분|\\s*(반))?)(?!\\d)");
    static final Pattern DAY=Pattern.compile("오늘|내일|모레|어제|(?:(다음|이번)\\s*주\\s*)?([월화수목금토일])요일|(?:(\\d{4})[./-])?(\\d{1,2})(?:월\\s*|[./-])(\\d{1,2})일?(?![0-9원만천])");
    static final Pattern TODO=Pattern.compile("^(?:할\\s*일|체크|todo)\\s*[:：]?\\s*",Pattern.CASE_INSENSITIVE);
    static final Pattern SCHEDULE=Pattern.compile("^(일정|약속)\\s*[:：]?\\s*");
    static final Pattern PAY=Pattern.compile("^지출\\s*[:：]?\\s*");
    static String won(long n){return NumberFormat.getIntegerInstance(Locale.KOREA).format(n)+"원";}
    static long amount(String s){
        Matcher m=MONEY.matcher(s.trim().replaceFirst("원$","")+"원");
        if(!m.matches())return 0;
        try{
            long n=new java.math.BigDecimal(m.group(1).replace(",","")).multiply(java.math.BigDecimal.valueOf("만".equals(m.group(2))?10000:"천".equals(m.group(2))?1000:1)).longValueExact();
            return n>0&&n<=999999999999L?n:0;
        }catch(ArithmeticException e){return 0;}
    }
    int type;
    String title, time="";
    long cost;
    LocalDate date;
    Parser(String raw,LocalDate base){
        String s=raw.trim();
        date=base;
        if(s.startsWith("메모 ")){title=s.substring(3).trim();return;}
        Matcher d=DAY.matcher(s);
        boolean dated=d.find();
        if(dated){
            try{
                String day=d.group();
                if(d.group(2)!=null){
                    int diff="월화수목금토일".indexOf(d.group(2))+1-base.getDayOfWeek().getValue();
                    date=base.plusDays("다음".equals(d.group(1))?diff+7:diff<0&&d.group(1)==null?diff+7:diff);
                }else if(d.group(4)!=null){
                    date=LocalDate.of(d.group(3)==null?base.getYear():Integer.parseInt(d.group(3)),Integer.parseInt(d.group(4)),Integer.parseInt(d.group(5)));
                    if(d.group(3)==null&&date.isBefore(base))date=date.plusYears(1);
                }else date=base.plusDays(day.equals("내일")?1:day.equals("모레")?2:day.equals("어제")?-1:0);
                s=d.replaceFirst("").trim();
            }catch(DateTimeException e){dated=false;}
        }
        Matcher money=MONEY.matcher(s);
        if(money.find()&&(cost=amount(money.group()))>0){
            type=COST;s=PAY.matcher(money.replaceFirst("").trim()).replaceFirst("");
        }else{
            Matcher clock=CLOCK.matcher(s);
            if(clock.find()){
                int h=Integer.parseInt(clock.group(2));
                if(clock.group(1)!=null&&h<=12)h=h%12+("오전".equals(clock.group(1))||"아침".equals(clock.group(1))?0:12);
                int min=clock.group(3)!=null?Integer.parseInt(clock.group(3)):clock.group(4)!=null?Integer.parseInt(clock.group(4)):clock.group(5)!=null?30:0;
                time=String.format(Locale.ROOT,"%02d:%02d",h,min);
                s=clock.replaceFirst(" ").trim().replaceFirst("^에\\s+","");
            }
            if(TODO.matcher(s).find()||s.matches(".*(하기|해야지|복습|구매|제출|공부|청소|읽기|챙기기)$")){
                type=TASK;s=TODO.matcher(s).replaceFirst("");
            }else if(!time.isEmpty()||dated||SCHEDULE.matcher(s).find()){
                type=EVENT;s=SCHEDULE.matcher(s).replaceFirst("");
            }else if(PAY.matcher(s).find()){type=COST;s=PAY.matcher(s).replaceFirst("");}
        }
        title=s.isEmpty()?raw.trim():s.replaceAll("[ \\t]+"," ");
    }
}
