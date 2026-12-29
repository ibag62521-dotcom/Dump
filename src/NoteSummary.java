package app.isol.dump;

import java.time.*;
import java.util.regex.*;
import java.util.StringJoiner;

/** A reversible display form for a single note. Do not parse prices or remove times. */
final class NoteSummary {
    final LocalDate date;
    final String text;
    private NoteSummary(LocalDate date,String text){this.date=date;this.text=text;}

    private static final Pattern DATE=Pattern.compile(
        "(?<![가-힣a-zA-Z0-9./-])(?:(\\d{4})년\\s*(\\d{1,2})월\\s*(\\d{1,2})일|"
        +Parser.DAY.pattern()+")(?:에는|에도|까지는|까지|에|엔|은|는)?(?=$|[\\s,，·]|아침|새벽|오전|오후|저녁|밤)");
    private static final Pattern NEGATIVE=Pattern.compile("(?:지\\s*(?:말|마|않|못)|(?:^|\\s)(?:안|못)\\s|않아|말아|금지|안\\s*돼)");
    private static final String ACTION="조립|설치|정리|확인|청소|공부|복습|신청|제출|준비|구매|운동|세탁|예약|작업|수리|결제|납부|연락|작성|수정|검토|백업|교체|등록|포장|분리|반납|충전|출력|저장|출발|방문|수령|전화|전송|송금|이체|이동|출근|퇴근|연습|신고|취소|반품|교환|검사|인쇄|완료|요청|신청서 작성";
    private static final String END="(?:야\\s*(?:해요?|돼요?|하(?:다|는데|겠어)|한다|함|되(?:는데|겠다)|지)|야겠(?:어|다)|야지|자|기로\\s*했(?:다|어)|려고\\s*해)[.!~。！]*$";
    private static final String[][] VERBS={
        {"옮겨","옮기기"},{"보내","보내기"},{"챙겨","챙기기"},{"치워","치우기"},{"갈아","갈기"},
        {"꺼내","꺼내기"},{"찾아","찾기"},{"읽어","읽기"},{"가져와","가져오기"},
        {"가져가","가져가기"},{"넣어","넣기"},{"돌려줘","돌려주기"},{"받아","받기"},{"만들어","만들기"},
        {"바꿔","바꾸기"},{"적어","적기"},{"사","사기"},{"만나","만나기"},{"먹어","먹기"},{"마셔","마시기"},
        {"다녀와","다녀오기"},{"써","쓰기"},{"봐","보기"},{"해","하기"},{"가","가기"}
    };
    private static final Pattern VERB_END;
    static {
        StringJoiner alternatives=new StringJoiner("|");
        for(String[] pair:VERBS)alternatives.add(pair[0]);
        VERB_END=Pattern.compile("(?<![가-힣])("+alternatives+")"+END);
    }
    private static final Pattern OBJECT=Pattern.compile("(?<![가-힣A-Za-z0-9])([가-힣A-Za-z0-9]{1,40})[을를]\\s+(?=(?:"+ACTION+")|(?:옮기|보내|챙기|치우|꺼내|찾|읽|넣|받|만들|바꾸|사|먹|마시|쓰)기)");
    private static final Pattern SEQUENCE=Pattern.compile("("+ACTION+")\\s*(?:하고(?:\\s*나서)?|한\\s*뒤(?:에)?|한\\s*후에?)\\s+");
    private static final Pattern DUTY=Pattern.compile("("+ACTION+")\\s*(?:해"+END+"|하(?:자|기로\\s*했(?:다|어)|려고\\s*해)[.!~]*$|할\\s*(?:예정|거야|거예요)[.!~]*$)");
    private static final Pattern PLAN=Pattern.compile("("+ACTION+")\\s*해야\\s*(?:지|겠어|겠다|되겠어|된다)[.!~]*$");

    // Only detach a date when the whole note has a single unambiguous calendar day.
    static NoteSummary make(String raw,LocalDate today,LocalDate fallback,boolean pinned){
        String source=raw.trim();
        String body=source.replaceFirst("^(?:메모|노트)(?:\\s*[:：]\\s*|\\s+)","").trim();
        if(body.isEmpty())body=source;
        LocalDate found=null;
        StringBuffer rest=new StringBuffer();
        Matcher m=DATE.matcher(body);
        boolean ambiguous=false;
        while(m.find()){
            try{
                LocalDate day;
                if(m.group(1)!=null)day=LocalDate.of(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)));
                else{
                    Matcher d=Parser.DAY.matcher(m.group());
                    if(!d.lookingAt())throw new DateTimeException("date");
                    day=Parser.resolveDay(d,today);
                }
                if((found!=null&&!day.equals(found))||(pinned&&!day.equals(fallback))){ambiguous=true;break;}
                found=day;m.appendReplacement(rest," ");
            }catch(DateTimeException invalid){ambiguous=true;break;}
        }
        LocalDate date=fallback;
        if(!ambiguous&&found!=null){
            m.appendTail(rest);
            String clean=rest.toString().replaceAll("[ \\t]+"," ").trim().replaceFirst("^[,，·]\\s*","");
            if(!clean.isEmpty()){body=clean;date=found;}
        }
        String[] lines=body.split("\\r?\\n",-1);
        for(int n=0;n<lines.length;n++)lines[n]=compact(lines[n].trim());
        return new NoteSummary(date,String.join("\n",lines));
    }

    private static String compact(String s){
        if(s.isEmpty()||s.length()>2000||NEGATIVE.matcher(s).find()||s.endsWith("?")||s.endsWith("？")||s.contains("://"))return s;
        String t=DUTY.matcher(s).replaceFirst("$1하기");
        t=PLAN.matcher(t).replaceFirst("$1하기");
        if(t.equals(s)){
            Matcher verb=VERB_END.matcher(s);
            if(verb.find())for(String[] pair:VERBS){
                if(pair[0].equals(verb.group(1))){t=s.substring(0,verb.start())+pair[1];break;}
            }
        }
        if(t.equals(s))t=Parser.noteTaskTitle(s);
        if(!t.endsWith("기")&&!t.matches(".*(?:"+ACTION+")$"))return s;
        t=t.replaceFirst("^(?:나|나는|내가|저는|제가)\\s+","")
           .replaceAll("((?:아침|새벽|오전|오후|저녁|밤)에?\\s*)일어나면\\s+","$1일어나서 ")
           .replaceAll("(선생님|교수님|부모님|부장님|팀장님)(?:한테|에게)\\s+","$1께 ")
           .replaceAll("(도서관|학교|카페|연구실|헬스장|사무실|스터디룸|독서실)(?:에)?\\s*가서\\s+","$1에서 ");
        t=SEQUENCE.matcher(t).replaceAll("$1 후 ");
        t=OBJECT.matcher(t).replaceAll("$1 ");
        // Keep the source noun when condensing a relocation, e.g. 기존 서랍에서 물건 옮기기.
        t=t.replaceAll("(?:현재|기존)\\s+([가-힣]+)에서\\s+(?=\\S+ 옮기기$)","$1 ");
        return t.trim().isEmpty()?s:t.trim();
    }
}
