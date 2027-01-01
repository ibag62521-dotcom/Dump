package app.isol.dump;

import java.time.*;
import java.util.regex.*;
import java.util.StringJoiner;

/** Display-only normalization. The original and all structured fields stay separate. */
final class NoteSummary {
    final LocalDate date;
    final String text;
    private NoteSummary(LocalDate date,String text){this.date=date;this.text=text;}
    // The parser still extracts titles/fields for every category; only the visible toggle is scoped.
    static boolean supportsToggle(int type){return type==Parser.NOTE||type==Parser.TASK;}

    private static final Pattern DATE=Pattern.compile(
        "(?<![가-힣a-zA-Z0-9./-])(?:(\\d{4})년\\s*(\\d{1,2})월\\s*(\\d{1,2})일|"
        +Parser.DAY.pattern()+")(?:에는|에도|까지는|까지|에|엔|은|는)?(?=$|[\\s,，·]|아침|새벽|오전|오후|저녁|밤)");
    private static final Pattern NEGATIVE=Pattern.compile("(?:지\\s*(?:말|마|않|못)|(?:^|\\s)(?:안|못)\\s|않아|말아|금지|하지마|안됨|취소됐|취소되|보류|안\\s*돼)");
    private static final String ACTION="조립|설치|정리|확인|청소|공부|복습|신청|제출|준비|구매|운동|세탁|예약|작업|수리|결제|납부|연락|작성|수정|검토|백업|교체|등록|포장|분리|반납|충전|출력|저장|출발|방문|수령|부탁|보관|전달|정돈|산책|양치|다림질|설거지|분리수거|세척|점검|정비|반송|통화|구입|주문|다운로드|업데이트|제거|처리|완성|발송|문의|신청서 제출|전화|전송|송금|이체|이동|출근|퇴근|연습|신고|취소|반품|교환|검사|인쇄|완료|요청|신청서 작성";
    private static final String END="(?:야\\s*(?:해(?:요)?|돼(?:요)?|하(?:다|는데|겠어)|합니다|한다|함|되(?:는데|겠다|네|죠|지|는거야)|됩니다|된다|지)|야겠(?:어|다)|야지|자|기로\\s*했(?:다|어)|려고\\s*해)[.!~。！]*$";
    private static final String[][] VERBS={
        {"끝내","끝내기"},{"꺼내둬","꺼내 두기"},{"내려놔","내려놓기"},{"옮겨둬","옮겨 두기"},{"챙겨둬","챙겨 두기"},{"넣어둬","넣어 두기"},{"사둬","사 두기"},
        {"가져다둬","가져다 두기"},{"사와","사 오기"},{"놓고와","놓고 오기"},{"갖다놔","갖다 놓기"},
        {"둬","두기"},{"두어","두기"},{"놔","놓기"},{"놓아","놓기"},{"버려","버리기"},
        {"가져다줘","가져다주기"},{"다녀와","다녀오기"},{"고쳐","고치기"},{"닦아","닦기"},
        {"비워","비우기"},{"꺼","끄기"},{"켜","켜기"},{"돌려","돌리기"},{"치워둬","치워 두기"},
        {"기다려","기다리기"},{"들러","들르기"},{"옮겨","옮기기"},{"보내","보내기"},{"챙겨","챙기기"},{"치워","치우기"},{"갈아","갈기"},
        {"꺼내","꺼내기"},{"찾아","찾기"},{"읽어","읽기"},{"가져와","가져오기"},
        {"가져가","가져가기"},{"넣어","넣기"},{"돌려줘","돌려주기"},{"받아","받기"},{"만들어","만들기"},
        {"바꿔","바꾸기"},{"적어","적기"},{"사","사기"},{"만나","만나기"},{"먹어","먹기"},{"마셔","마시기"},
        {"써","쓰기"},{"봐","보기"},{"해","하기"},{"가","가기"}
    };
    private static final Pattern VERB_END,JOINED;
    static {
        StringJoiner alternatives=new StringJoiner("|");
        for(String[] pair:VERBS)alternatives.add(pair[0]);
        JOINED=Pattern.compile("(?<![가-힣])("+alternatives+")야\\s*(?:하고|되고|하며|되며)[,，]?\\s+");
        VERB_END=Pattern.compile("(?<![가-힣])("+alternatives+")"+END);
    }
    private static final Pattern OBJECT=Pattern.compile("(?<![가-힣A-Za-z0-9])([가-힣A-Za-z0-9]{1,40})[을를]\\s+(?=(?:"+ACTION+")|(?:옮기|보내|챙기|치우|꺼내|찾|읽|넣|받|만들|바꾸|사|먹|마시|쓰|끄|켜|두|놓|버리|고치|닫|열|끝내)기)");
    private static final Pattern SEQUENCE=Pattern.compile("("+ACTION+")\\s*(?:하고(?:\\s*나서)?|한\\s*뒤(?:에)?|한\\s*후에?)\\s+");
    private static final Pattern DUTY=Pattern.compile("("+ACTION+")\\s*(?:해"+END+"|하(?:자|기로\\s*했(?:다|어)|려고\\s*해)[.!~]*$|할\\s*(?:예정|거야|거예요)[.!~]*$)");
    private static final Pattern PLAN=Pattern.compile("("+ACTION+")\\s*해야\\s*(?:지|겠어|겠다|되겠어|된다)[.!~]*$");

    // Only detach a date when the whole note has a single unambiguous calendar day.
    static NoteSummary make(String raw,LocalDate today,LocalDate fallback,boolean pinned){
        return organize(raw,today,fallback,pinned,Parser.NOTE,"",0);
    }
    static NoteSummary organize(String raw,LocalDate today,LocalDate fallback,boolean pinned,
                                int type,String clock,long amount){
        String source=raw.trim();
        String body=source.replaceFirst("^(?:메모|노트)(?:\\s*[:：]\\s*|\\s+)","").trim();
        if(type!=Parser.NOTE)body=source.replaceFirst("^(?:지출|할\\s*일|일정|가계부|약속|체크|todo|메모|노트)\\s*[:：]\\s*","").trim();
        if(body.isEmpty())body=source;
        if(source.length()>8000||body.contains("://")||Parser.INFO.matcher(body).find())
            return new NoteSummary(fallback,body);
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
                if((found!=null&&!day.equals(found))||((pinned||type!=Parser.NOTE)&&!day.equals(fallback))){ambiguous=true;break;}
                found=day;
                // A deadline is not interchangeable with a date label.
                if(m.group().contains("까지")||body.substring(m.end()).matches("(?s)^\\s*(?:까지|부터|이후|이전|말고|제외|전날|다음 날|대신).*"))continue;
                m.appendReplacement(rest," ");
            }catch(DateTimeException invalid){ambiguous=true;break;}
        }
        LocalDate date=fallback;
        if(!ambiguous&&found!=null){
            m.appendTail(rest);
            String clean=rest.toString().replaceAll("[ \\t]+"," ").trim().replaceFirst("^[,，·]\\s*","");
            if(!clean.isEmpty()){body=clean;date=found;}
        }
        if(type==Parser.COST){
            // Never drop a second, conflicting or informational amount.
            Expense money=Expense.find(Expense.priceTags(body),true);
            if(!ambiguous&&money!=null&&!money.multiple&&money.value==amount&&!Expense.informational(body)
                    &&!NEGATIVE.matcher(body).find()&&!body.contains("\n")&&!body.contains("제외")){
                String purpose=money.title();
                if(!purpose.isEmpty()&&!purpose.equals("기타 지출"))return new NoteSummary(date,purpose);
            }else if(money==null&&!Expense.informational(body)&&!NEGATIVE.matcher(body).find()){
                String purpose=body.replaceFirst("\\s*(?:을|를)?\\s*(?:(?:구매|결제|주문|구입|지출)했|샀|(?:사\\s*)?먹었|(?:사\\s*)?마셨|썼)(?:어|다|어요|습니다|음)[.!~]*$","").trim();
                if(!purpose.isEmpty())return new NoteSummary(date,purpose);
            }
            return new NoteSummary(date,body);
        }
        if((type==Parser.EVENT||type==Parser.TASK)&&!clock.isEmpty()){
            Matcher time=Parser.CLOCK.matcher(body);
            if(time.find()&&clock.equals(Parser.clockText(time))){
                String tail=body.substring(time.end());
                if(!Parser.CLOCK.matcher(tail).find()&&!tail.matches("(?s)^\\s*(?:부터|까지|~|–|—|-|전|후|쯤|경).*")){
                    String restText=(body.substring(0,time.start()).trim()+" "+tail.replaceFirst("^(?:에는|에|엔)(?=\\s|$)","").trim()).trim();
                    if(!restText.isEmpty())body=restText;
                }
            }
        }
        String[] lines=body.split("\\r?\\n",-1);
        for(int n=0;n<lines.length;n++){
            String line=lines[n].trim();
            if(line.length()>2000)continue;
            String[] parts=line.split("(?<=[.!?。！？])\\s+(?![0-9]+[.])");
            for(int j=0;j<parts.length;j++){
                String part=parts[j];
                if(part.isEmpty()||NEGATIVE.matcher(part).find()||part.contains("?")||part.contains("？"))continue;
                String t=compact(part);
                if(type==Parser.EVENT&&t.equals(part)&&!part.contains("제외")){
                    String plain=part.replaceFirst("[.!~。]+$","");
                    String event=Parser.eventTitle(plain.replaceFirst("(회의|모임|약속|세미나|수업|미팅|면담|상담)[이가]?\\s*있을\\s*예정(?:이야|입니다|이에요)?$","$1"));
                    if(!event.equals(plain))t=event;
                }
                if(t.isEmpty())t=part;
                if(j+1<parts.length&&!t.matches(".*[.!?。！？]$"))t+=".";
                parts[j]=t;
            }
            lines[n]=String.join(" ",parts);
        }
        return new NoteSummary(date,String.join("\n",lines));
    }

    private static String obligations(String text){
        Matcher action=JOINED.matcher(text);
        StringBuffer out=new StringBuffer();
        while(action.find()){
            for(String[] pair:VERBS)if(pair[0].equals(action.group(1))){
                action.appendReplacement(out,pair[1]+". ");break;
            }
        }
        return action.appendTail(out).toString();
    }
    private static String compact(String s){
        if(s.isEmpty()||s.length()>2000||NEGATIVE.matcher(s).find()||s.endsWith("?")||s.endsWith("？")||s.contains("://"))return s;
        String t=s.replaceFirst("("+ACTION+")\\s*해\\s*(?:줘|주세요|줄래|두자|두세요)[.!~。！]*$","$1하기");
        t=DUTY.matcher(t).replaceFirst("$1하기");
        t=PLAN.matcher(t).replaceFirst("$1하기");
        if(t.equals(s)){
            Matcher verb=VERB_END.matcher(s);
            if(verb.find())for(String[] pair:VERBS){
                if(pair[0].equals(verb.group(1))){t=s.substring(0,verb.start())+pair[1];break;}
            }
        }
        if(t.equals(s))t=Parser.noteTaskTitle(s);
        if(t.equals(s)&&!s.endsWith("기")&&s.matches(".*(?:야\\s*(?:해|돼|함|한다|지|겠다)|(?:을|할|갈|볼|살)\\s*(?:예정|거야))[.!~]*$"))
            t=Parser.taskTitle(s);
        if(!t.endsWith("기")&&!t.matches(".*(?:"+ACTION+")$"))return s;
        t=t.replaceFirst("^(?:나|나는|내가|저는|제가)\\s+","")
           .replaceAll("((?:아침|새벽|오전|오후|저녁|밤)에?\\s*)일어나면\\s+","$1일어나서 ")
           .replaceAll("(선생님|교수님|부모님|부장님|팀장님)(?:한테|에게)\\s+","$1께 ")
           .replaceAll("(도서관|학교|카페|연구실|헬스장|사무실|스터디룸|독서실)(?:에)?\\s*가서\\s+","$1에서 ");
        // Split explicit repeated obligations at the conjunction, keeping the scope
        // of exclusions, conditions and all following objects intact.
        t=obligations(t).replaceAll("("+ACTION+")\\s*해야\\s*(?:하고|되고|하며|되며)[,，]?\\s+","$1하기. ")
           .replaceAll("(?<![가-힣])치우고\\s+(?=.+(?:하기|두기|놓기))","정리 후 ")
           .replaceAll("(?<![가-힣])가져다\\s*두고\\s+","가져다 두고 ");
        t=t.replaceAll("("+ACTION+")(?:을|를)\\s+하기(?=[.]|$)","$1하기");
        t=SEQUENCE.matcher(t).replaceAll("$1 후 ");
        t=OBJECT.matcher(t).replaceAll("$1 ");
        // Keep the source noun when condensing a relocation, e.g. 기존 서랍에서 물건 옮기기.
        t=t.replaceAll("(?:현재|기존)\\s+([가-힣]+)에서\\s+(?=\\S+ 옮기기$)","$1 ");
        return t.trim().isEmpty()?s:t.trim();
    }
}
