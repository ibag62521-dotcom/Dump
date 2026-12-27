package app.isol.dump;

import java.time.*;
import java.util.regex.*;
import java.text.NumberFormat;
import java.util.Locale;

final class Parser {
    static final int NOTE=0, EVENT=1, TASK=2, COST=3;
    static final String[] labels={"메모","일정","할 일","지출"};
    static final Pattern MONEY=Pattern.compile("(?<![0-9.,])([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+(?:[.][0-9]+)?)\\s*(만|천)?\\s*원");
    static final Pattern CLOCK=Pattern.compile("(?<!\\d)(오전|오후|저녁|아침|밤)?\\s*([01]?\\d|2[0-3])(?::([0-5]\\d)|시(?!간)(?:\\s*([0-5]?\\d)분|\\s*(반))?)(?!\\d)");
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
    // Keep the two proposed events separate from the original until the user confirms.
    static final class Pair {
        final String[] titles=new String[2], times=new String[2];
        final boolean[] ambiguous=new boolean[2];
        Pair(MatchResult first,MatchResult second,String a,String b){
            titles[0]=a;titles[1]=b;
            for(int i=0;i<2;i++){
                MatchResult m=i==0?first:second;
                times[i]=clockText(m);
                int h=Integer.parseInt(m.group(2));
                ambiguous[i]=m.group(1)==null&&m.group(3)==null&&h>=1&&h<=12&&!m.group(2).startsWith("0");
            }
        }
    }
    static String clockText(MatchResult m){
        int h=Integer.parseInt(m.group(2));
        if(m.group(1)!=null&&h<=12)h=h%12+("오전".equals(m.group(1))||"아침".equals(m.group(1))?0:12);
        int min=m.group(3)!=null?Integer.parseInt(m.group(3)):m.group(4)!=null?Integer.parseInt(m.group(4)):m.group(5)!=null?30:0;
        return String.format(Locale.ROOT,"%02d:%02d",h,min);
    }
    static String clean(String s){
        return s.trim().replaceFirst("^(?:에는|에|엔)\\s*","").replaceFirst("^[,，·\\s]+","")
            .replaceFirst("[,，.。!\\s]+$","").replaceFirst("\\s*(?:그리고|그다음|이후)$","").trim();
    }
    static String activity(String s){
        String t=clean(s);
        if(t.matches("(?:다시\\s*)?(?:돌아|다시\\s*)?(?:와|오)(?:야.*|기|면.*|자|고|는.*|$)"))return "돌아오기";
        if(t.matches("돌아가(?:야.*|기|자|고|는.*|$)"))return "돌아가기";
        return t.replaceFirst("가야(?:\\s*하.*|\\s*해.*|\\s*되.*|\\s*돼.*|$)","가기")
                .replaceFirst("가고$","가기").replaceFirst("하고$","").trim();
    }
    static Pair pairOf(String s){
        Matcher c=CLOCK.matcher(s);
        if(!c.find())return null;
        MatchResult a=c.toMatchResult();
        if(!c.find())return null;
        MatchResult b=c.toMatchResult();
        if(c.find()||DAY.matcher(s).find())return null;
        String before=SCHEDULE.matcher(s.substring(0,a.start()).trim()).replaceFirst("");
        String mid=clean(s.substring(a.end(),b.start()));
        String tail=clean(s.substring(b.end()));
        if(mid.matches(".*(?:부터|~|–|—|-)$")||tail.startsWith("까지"))return null;
        if(mid.matches("(?:와|과|랑|하고|그리고|및|에|,|·|/)?")){
            String[] parts=tail.split("(?:가야\\s*(?:하고|되고)|가고|(?:하고|그리고|,|후에|한 뒤)\\s*)",2);
            Matcher joint=Pattern.compile("가야\\s*(?:하고|되고)|가고|하고|그리고|,|후에|한 뒤").matcher(tail);
            if(parts.length==2&&joint.find()){
                mid=parts[0]+(joint.group().startsWith("가")?"가기":"");
                tail=parts[1];
            }else mid=tail;
        }
        String one=activity((before+" "+mid).trim()),two=activity(tail);
        if(one.isEmpty()||two.isEmpty())return null;
        return new Pair(a,b,one,two);
    }
    static Pair recover(String clock,String title){
        if(clock.isEmpty()||!CLOCK.matcher(title).find())return null;
        LocalTime t=LocalTime.parse(clock);
        String prefix=t.getHour()>0&&t.getHour()<=12?t.getHour()+"시 "+(t.getMinute()==0?"":t.getMinute()+"분 "):clock+" ";
        return pairOf(prefix+title);
    }
    static String spoken(String text){
        Matcher m=Pattern.compile("(?<![가-힣])((?:열\\s*)?[한두]|세|네|다섯|여섯|일곱|여덟|아홉|열)\\s*시(?!간)").matcher(text);
        StringBuffer out=new StringBuffer();
        while(m.find()){
            int h=java.util.Arrays.asList("","한","두","세","네","다섯","여섯","일곱","여덟","아홉","열","열한","열두").indexOf(m.group(1).replaceAll("\\s",""));
            m.appendReplacement(out,h+"시");
        }
        return m.appendTail(out).toString();
    }
    Pair pair;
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
            s=spoken(s);
            pair=pairOf(s);
            if(pair!=null){type=EVENT;title=pair.titles[0];time=pair.times[0];return;}
            Matcher clock=CLOCK.matcher(s);
            if(clock.find()){
                time=clockText(clock);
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
