package app.isol.dump;

import java.time.*;
import java.util.*;
import java.util.regex.*;
import static app.isol.dump.Parser.*;

/** Split before single-record extraction so one clause cannot consume another's time or price. */
final class Batch {
    private static final Pattern JOIN=Pattern.compile(
        "(?:\\s*(?:[;；，\\n]|,(?!\\d{3}(?!\\d))|[.!。](?=\\s))\\s*|\\s+(?:그리고|그다음에?|그후에?|이어서|또|후에?|한 뒤|그 뒤에?)\\s+"
        +"|(?<=원)(?:과|이랑|하고|에다|에다가|도)?\\s+(?!짜리|어치|정도|결제|썼|지출|구입|사용|구매|지불|주고|내고|들여)(?=\\S+\\s+[0-9,]+\\s*원)"
        +"|(?<=고)\\s+(?=\\S)|(?<=고)(?=(?:오전|오후|내일|오늘|\\d{1,2}시))"
        +"|(?<=원)(?:과|이랑|하고)\\s*|(?<=원)\\s+(?=(?:오전|오후|오늘|내일|모레|\\d{1,2}시)))");
    private static final Pattern CONTINUE=Pattern.compile("(?:이고|거고|예정이고|내고|사고|샀고|먹고|마시고|하고|가고|보고|타고|쓰고|냈고|였고|했고|썼고|끝나고|해야 하고|가야 하고)$");
    private static final Pattern FUTURE=Pattern.compile("(볼|갈|할|먹을|마실|만날|들을|읽을|공부할|운동할|살|쉴|잘|챙길|제출할|보낼|예약할|낼)\\s*(?:거(?:야|예요|에요|임|라고(?:\\s*했(?:어|다|는데|어요))?)?|예정(?:이야|이에요)?|계획(?:이야)?|건데|건데요|거든|래|게)[.!~]*$");
    private static final String[] stems={"볼","갈","할","먹을","마실","만날","들을","읽을","공부할","운동할","살","쉴","잘","챙길","제출할","보낼","예약할","낼"};
    private static final String[] forms={"보기","가기","하기","먹기","마시기","만나기","듣기","읽기","공부하기","운동하기","사기","쉬기","자기","챙기기","제출하기","보내기","예약하기","내기"};
    static final class Part {
        final int type;
        final String title,time;
        final long cost;
        final LocalDate date;
        final boolean ambiguous;
        Part(int type,String title,LocalDate date,String time,long cost,boolean ambiguous){
            this.type=type;this.title=title;this.date=date;this.time=time;this.cost=cost;this.ambiguous=ambiguous;
        }
        String displayTime(){
            if(!ambiguous)return time;
            LocalTime t=LocalTime.parse(time);
            return t.getHour()+"시"+(t.getMinute()==0?"":" "+t.getMinute()+"분");
        }
    }
    private static String clause(String raw){
        String s=raw.trim().replaceFirst("^(?:그리고|그다음에?|이어서)\\s+","");
        s=s.replaceFirst("거라고\\s*했(?:어요|어|다|는데)[.!~]*$","거야")
            .replaceFirst("거고$","거야").replaceFirst("이고$","")
            .replaceFirst("만나기로\\s*했(?:어|다|어요)$","만날 예정");
        s=Expense.priceTags(s);
        if(s.contains("원"))s=s.replaceFirst("사\\s*(?:먹고|마시고)$"," 샀어");
        if(s.contains("원")&&s.matches(".*(?:구매|결제|구입|지불|주문|지출|예매)하고$"))
            return s.substring(0,s.length()-2)+"했어";
        if(s.endsWith("사고")&&!s.endsWith("교통사고")&&s.contains("원"))
            return s.substring(0,s.length()-2).trim()+" 샀어";
        if(s.endsWith("내고")&&!s.contains("원"))return s.substring(0,s.length()-2)+"내기";
        return s.replaceFirst("샀고$","샀어").replaceFirst("썼고$","썼어").replaceFirst("냈고$","냈어")
            .replaceFirst("했고$","했어").replaceFirst("보고$","보기").replaceFirst("가고$","가기")
            .replaceFirst("해야\\s*하고$","해야 해").replaceFirst("하고$","").replaceFirst("끝나고$","").trim();
    }
    private static String plannedTitle(String text){
        Matcher m=FUTURE.matcher(text);
        if(!m.find())return text;
        int i=Arrays.asList(stems).indexOf(m.group(1));
        String prefix=text.substring(0,m.start()).replaceFirst("(?:을|를|는|은)\\s+$"," ").trim();
        return (prefix+(i==2?"":" ")+forms[i]).trim();
    }
    static List<Part> parse(String raw,LocalDate base){
        final List<Part> none=Collections.emptyList();
        String s=raw.trim();
        if(s.length()<4||s.length()>1800||s.endsWith("?")||s.endsWith("？")||INFO.matcher(s).find()
            ||s.matches("(?s)^(?:메모|노트)(?:\\s|[:：]).*"))return none;
        Matcher m=JOIN.matcher(s);
        List<String> chunks=new ArrayList<>();
        int start=0;
        while(m.find()){
            String left=s.substring(start,m.start()).trim();
            if(left.isEmpty())continue;
            if(left.endsWith("고")&&m.group().trim().isEmpty()&&s.substring(m.end()).matches("^(?:왔어|왔다|싶어|싶다|싶은데|나서|있어|있다)(?:\\s.*|[.!~]*)$"))continue;
            if(m.group().trim().isEmpty()&&left.endsWith("고")&&!CONTINUE.matcher(left).find())continue;
            if(left.matches(".*(?:부터|~|–|-)$"))continue;
            if(left.matches(".*(?:하고|가야\\s*하고)$")&&s.substring(m.end()).matches("^(?:다시\\s*)?(?:돌아)?와야.*"))continue;
            chunks.add(left);start=m.end();
            if(chunks.size()>15)return none;
        }
        if(chunks.isEmpty()||start>=s.length())return none;
        chunks.add(s.substring(start).trim());
        List<Part> result=new ArrayList<>();
        LocalDate inherited=base;
        for(String chunk:chunks){
            String text=clause(chunk);
            if(text.isEmpty())return none;
            boolean hasDate=DAY.matcher(text).find();
            Parser p=new Parser(text,hasDate?base:inherited);
            if(hasDate)inherited=p.date;
            if(!hasDate && p.type==COST && inherited.isAfter(base) && Expense.spent(text))p.date=base;
            Matcher clock=CLOCK.matcher(spoken(text));
            boolean hasClock=clock.find();
            boolean forced=PREFIX.matcher(text).find();
            boolean planned=FUTURE.matcher(text).find();
            if(p.pair!=null){
                if(Expense.find(text,false)!=null)return none;
                for(int i=0;i<2;i++)result.add(new Part(EVENT,p.pair.titles[i],p.date,p.pair.times[i],0,p.pair.ambiguous[i]));
                continue;
            }
            int type=p.type;
            String title=p.title;
            if(type==NOTE&&!forced&&!INFO.matcher(text).find()){
                if(!planned||hasClock||Expense.find(text,false)!=null)return none;
                type=TASK;
            }
            if(type==COST&&p.cost<=0)return none;
            if(type==COST&&planned&&!forced)return none;
            if(type!=COST&&type!=NOTE){
                if(!forced&&hasClock&&planned&&!text.contains("까지")&&Expense.find(text,false)==null)type=EVENT;
                if(!forced&&hasClock&&title.matches(".*(?:보기|가기)")&&chunk.matches(".*(?:보고|가고)$"))type=EVENT;
                if(planned)title=plannedTitle(title);
                if(hasClock&&type==EVENT)title=title.replaceFirst("먹고$","먹기").replaceFirst("마시고$","마시기");
            }
            if(title.trim().isEmpty()||(!forced&&hasClock&&title.equals(text)&&type!=COST))return none;
            boolean ambiguous=hasClock&&!p.time.isEmpty()&&clock.group(1)==null&&clock.group(3)==null
                &&!clock.group(2).startsWith("0")&&Integer.parseInt(clock.group(2))<=12;
            result.add(new Part(type,title,p.date,p.time,type==COST?p.cost:0,ambiguous));
        }
        return result.size()>=2?result:none;
    }
}
