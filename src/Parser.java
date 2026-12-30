package app.isol.dump;

import java.time.*;
import java.util.regex.*;
import java.text.NumberFormat;
import java.util.Locale;
import java.time.temporal.TemporalAdjusters;

final class Parser {
    static final int NOTE=0, EVENT=1, TASK=2, COST=3;
    static final String[] labels={"메모","일정","할 일","지출"};
    static final Pattern CLOCK=Pattern.compile("(?<![0-9])(?:(오전|오후|저녁|아침|밤|새벽|낮)\\s*)?([01]?\\d|2[0-3])(?::([0-5]\\d)|시(?!간|즌|대|험|장|작)(?:\\s*([0-5]?\\d)분|\\s*(반))?)(?!\\d)");
    static final Pattern DAY=Pattern.compile("(?<![가-힣])(?:내일모레|내일모래|모레|글피|오늘|내일|그제|그저께|어제|금일|익일)|(?:(다음|이번|지난)\\s*주\\s*)?([월화수목금토일])요일|(?<![0-9.vV])(?<!버전 )(?<!버전)(?<!version )(?<!Version )(?:(\\d{4})[./-])?(\\d{1,2})(?:월\\s*|[./-])(\\d{1,2})일?(?![0-9]|[.]\\d|\\s*(?:버전|[vV]ersion|퍼센트|%|[kK][gG]|[cC][mM]|[kK][mM]|[mM][mM]|[mM][lL]|리터|그램|[mMgGlL](?![a-zA-Z])|배속|원|만\\s*원|천\\s*원|억\\s*원))");
    static final Pattern PREFIX=Pattern.compile("^(메모|노트|할\\s*일|체크|todo|일정|약속|지출|가계부)(?:\\s*[:：]\\s*|\\s+|$)",Pattern.CASE_INSENSITIVE);
    static final Pattern SCHEDULE=Pattern.compile("^(일정|약속)(?:\\s*[:：]\\s*|\\s+|$)");
    static final Pattern OBLIGATION=Pattern.compile("(?:[가-힣]야\\s*(?:하(?:는데|지|고|는|니|죠|자|겠|다)|해|돼|되|함|할|겠)|해야지|해야겠|해야만|해야$|잊지\\s*말|잊으면\\s*안|잊지\\s*않|꼭\\s*하기|알려\\s*줘|리마인드|기억해\\s*줘|(?:사|구매하|결제하|납부하|송금하|내|챙기|제출하|예약하|읽|쓰|먹|마시|연락하)기로|(?:살|낼|보낼|구매할|결제할|납부할|먹을|할)\\s*(?:예정|계획|거야|거예요|거임))");
    static final Pattern ACTION=Pattern.compile("(?:하기|사기|내기|제출|결제하기|복습|공부|청소|읽기|쓰기|보기|먹기|마시기|가기|전화하기|준비|챙기기|보내기|받기|예약하기|신청하기|확인하기|주문하기|납부하기|끝내기|운동하기|만들기|찾기|연락하기|장보기|정리|구매|하기로|해두기|하자|사자|가자|해야지|잊지 말기|할 것|할일)$");
    private static final Pattern WATCH=Pattern.compile("^(.*?)(?:을|를)?\\s*(?:봐야|보아야)\\s*(?:해|돼|함|한다|되는데|해요|돼요|겠어)[.!~]*$");
    static final Pattern MEETING=Pattern.compile("(?:회의|미팅|면접|약속|시험|강의|수업|면담|세미나|진료|검진|회식|모임|워크숍|콘서트|발표회|생일|기념일|결혼식|상담|예약)(?:[이가]?\\s*(?:있어(?:요)?|있다|있음|예정(?:이야|이에요|임)?|잡혔어(?:요)?|확정(?:됐어|이야)?|이야|야))?$");
    static final Pattern JOURNAL=Pattern.compile("(?:취소됐어|취소되었어|취소됐어요|취소되었어요|연기됐어|했어|했다|했음|먹었어|먹었다|갔어|갔다|왔어|왔다|끝났어|좋았어|좋았다|피곤해|피곤했어|였어|였음|재밌었어|즐거웠어|예뻤어|행복했어|좋아|좋다|좋네|좋았네|싫다|힘들었어|맛있었어|맛있다|추워|덥다|흐리다|온다|올까|더라|같아|온대|이래|완료|취소|아니야|싶어|어땠어|기억해둘 것|미정|했어요|했습니다|다녀왔어|마셨어|하지 마|않았어|[?？])$");
    static final Pattern INFO=Pattern.compile("^(?:아이디어|일기|생각|참고|주소|비밀번호|인증번호|주문번호|전화번호|계좌번호)(?:\\s|[:：]|$)");
    static String won(long n){return NumberFormat.getIntegerInstance(Locale.KOREA).format(n)+"원";}
    static long amount(String s){return Expense.amount(s);}
    // Keep the two proposed events separate from the original until the user confirms.
    static final class Pair {
        final String[] titles=new String[2], times=new String[2];
        final boolean[] ambiguous=new boolean[2];
        boolean until,daily;
        String display(int n){
            if(!ambiguous[n])return times[n];
            LocalTime t=LocalTime.parse(times[n]);
            return t.getHour()+"시"+(t.getMinute()==0?"":" "+t.getMinute()+"분");
        }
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
        if(m.group(1)!=null&&h<=12){
            String period=m.group(1);
            boolean am=period.equals("오전")||period.equals("아침")||period.equals("새벽")||period.equals("밤")&&h==12;
            h=h%12+(am?0:12);
        }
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
        t=t.replaceFirst("(?<=[가-힣])(돌보러|(?<!돌)보러|만나러|데리러|찾으러|먹으러)(?=\\s*가)"," $1")
           .replaceFirst("(보러|나러|리러|으러)\\s*가(?=야|기|고)","$1 가")
           .replaceFirst("해야\\s*(?:해|돼|함|한다|해요|돼요)[.!~]*$","하기");
        return t.replaceFirst("가야(?:\\s*하.*|\\s*해.*|\\s*되.*|\\s*돼.*|$)","가기")
                .replaceFirst("가고$","가기").replaceFirst("하고$","").trim();
    }
    // Only normalize recognized conversational task endings. Keep unknown wording,
    // negation, quantities and qualifiers rather than guessing what the user meant.
    private static final String LEGACY_TASK_NOUN="제출|신청|예약|확인|정리|준비|복습|공부|청소|연락|전화|납부|결제|구매|송금|운동|세탁|반납|수정|작성|검토|등록|삭제|설치|업데이트|백업";
    private static final String TASK_NOUN=LEGACY_TASK_NOUN+"|조립|점검|변경|취소|세척|수리|정비|연습|번역|다운로드|분리|포장|운반|이동|정돈|기록|신고|조사|비교|검색|선택|교환|충전|수령";
    private static final String TASK_DUTY="야\\s*(?:해(?:요)?|돼(?:요)?|되(?:어|는데)?|한다(?:고)?|하는데|하다|함|하겠(?:어|다)|겠(?:어|다)|지|만)[.!~。！]*$";
    private static final String TASK_PLAN="\\s*(?:거(?:야|예요|에요|임)|예정(?:이야|이에요)?|계획(?:이야|이에요)?)[.!~。！]*$";
    private static final Pattern TASK_NOUN_END=Pattern.compile("("+TASK_NOUN+")\\s*(?:해"+TASK_DUTY+"|할"+TASK_PLAN+")");
    private static final String[] TASK_STEMS={"옮겨","들어","고쳐","닦아","열어","닫아","치워","놓아","버려","빌려","돌아가","돌아와","들어가","나가","다녀와","보내","챙겨","찾아","먹어","마셔","읽어","받아","만나","기다려","봐","보아","가","와","사","내","써","해"};
    private static final String[] TASK_FORMS={"옮기기","듣기","고치기","닦기","열기","닫기","치우기","놓기","버리기","빌리기","돌아가기","돌아오기","들어가기","나가기","다녀오기","보내기","챙기기","찾기","먹기","마시기","읽기","받기","만나기","기다리기","보기","보기","가기","오기","사기","내기","쓰기","하기"};
    private static final String[] TASK_FUTURE={"옮길","들을","고칠","닦을","열","닫을","치울","놓을","버릴","빌릴","보낼","챙길","찾을","먹을","마실","읽을","받을","만날","갈","올","볼","살","낼","쓸","할"};
    private static final String[] TASK_FUTURE_FORMS={"옮기기","듣기","고치기","닦기","열기","닫기","치우기","놓기","버리기","빌리기","보내기","챙기기","찾기","먹기","마시기","읽기","받기","만나기","가기","오기","보기","사기","내기","쓰기","하기"};
    private static final Pattern TASK_DUTY_END=Pattern.compile("("+String.join("|",TASK_STEMS)+")"+TASK_DUTY);
    private static final Pattern TASK_PLAN_END=Pattern.compile("("+String.join("|",TASK_FUTURE)+")"+TASK_PLAN);
    // Notes keep the 1.9.3 normalization fallback even as record titles evolve.
    private static final String LEGACY_DUTY=TASK_DUTY.replace("한다(?:고)?|하는데","한다");
    private static final Pattern LEGACY_NOUN_END=Pattern.compile("("+LEGACY_TASK_NOUN+")\\s*(?:해"+LEGACY_DUTY+"|할"+TASK_PLAN+")");
    private static final Pattern LEGACY_DUTY_END=Pattern.compile("("+String.join("|",java.util.Arrays.copyOfRange(TASK_STEMS,10,TASK_STEMS.length))+")"+LEGACY_DUTY);
    private static final Pattern LEGACY_PLAN_END=Pattern.compile("("+String.join("|",java.util.Arrays.copyOfRange(TASK_FUTURE,10,TASK_FUTURE.length))+")"+TASK_PLAN);
    static String noteTaskTitle(String raw){return taskTitle(raw,true);}
    static String taskTitle(String raw){return taskTitle(raw,false);}
    private static String taskTitle(String raw,boolean legacy){
        String original=raw.trim();
        if(original.isEmpty())return original;
        // Never turn an explicit prohibition or negation into a positive action.
        if(original.matches(".*(?:지\\s*말|지\\s*않|안\\s+|못\\s+).*"))return original;
        String text=original.replaceFirst("^(?:나|나는|내가|저|저는|제가)\\s+","");
        Matcher noun=(legacy?LEGACY_NOUN_END:TASK_NOUN_END).matcher(text);
        if(noun.find())return compactTask(text.substring(0,noun.start()),noun.group(1)+(legacy?"":"하기"),legacy);
        Matcher duty=(legacy?LEGACY_DUTY_END:TASK_DUTY_END).matcher(text);
        if(duty.find())return compactTask(text.substring(0,duty.start()),TASK_FORMS[java.util.Arrays.asList(TASK_STEMS).indexOf(duty.group(1))],legacy);
        Matcher plan=(legacy?LEGACY_PLAN_END:TASK_PLAN_END).matcher(text);
        if(plan.find())return compactTask(text.substring(0,plan.start()),TASK_FUTURE_FORMS[java.util.Arrays.asList(TASK_FUTURE).indexOf(plan.group(1))],legacy);
        Matcher bare=Pattern.compile("(?<![가-힣])("+TASK_NOUN+")$").matcher(text);
        if(!legacy&&bare.find())return text+"하기";
        return ACTION.matcher(text).find()?text:original;
    }
    private static String compactTask(String before,String action,boolean legacy){
        String prefix=before.trim()
            .replaceFirst("(?<=[가-힣])(돌보러|(?<!돌)보러|만나러|데리러|찾으러|먹으러)$"," $1");
        // Remove a simple object marker only when it is followed by 보러.
        prefix=prefix.replaceFirst("([가-힣]+)[을를]\\s+보러$","$1 보러");
        // Strip grammatical object particles only if their final consonant agrees.
        if(!legacy&&prefix.length()>=2 && (prefix.endsWith("을")||prefix.endsWith("를"))){
            char last=prefix.charAt(prefix.length()-2);
            if(last>='가'&&last<='힣'&&(((last-'가')%28!=0)==prefix.endsWith("을")))
                prefix=prefix.substring(0,prefix.length()-1);
        }
        return (prefix.isEmpty()?action:prefix+" "+action).trim();
    }
    static boolean taskNoun(String text){
        return text.matches(".*(?:^|\\s)(?:"+TASK_NOUN+")$");
    }
    private static final Pattern APPOINTMENT=Pattern.compile("^(.*?)(진료|검진|상담)\\s*받기로\\s*(?:했어|했어요|했다|했습니다|했음|함)$");
    static String eventTitle(String text){
        Matcher appt=APPOINTMENT.matcher(text);
        if(appt.matches()){
            String where=appt.group(1).trim().replaceFirst("에서$","").trim();
            return (where+" "+appt.group(2)).trim();
        }
        if(TASK_PLAN_END.matcher(text).find()||TASK_NOUN_END.matcher(text).find()||TASK_DUTY_END.matcher(text).find())
            return taskTitle(text);
        if(MEETING.matcher(text).find())return text.replaceFirst("\\s*(?:[이가]?\\s*(?:있어(?:요)?|있음|있다|잡혔어(?:요)?|예정(?:이야|이에요|임)?|확정(?:됐어|이야)?)|이야)$","").trim();
        return text;
    }
    static Parser forCategory(String raw,int type,LocalDate base){
        return new Parser(labels[type]+": "+PREFIX.matcher(raw.trim()).replaceFirst(""),base);
    }
    static String taskEditorTitle(String raw,Parser parsed,boolean fresh,LocalDate base){
        if(raw.trim().isEmpty())return "";
        if(!fresh)return taskTitle(raw);
        if(parsed.type==TASK)return parsed.title;
        // A user-selected task overrides classification without discarding the
        // existing date/time parsing used by the editor.
        return forCategory(raw,TASK,base).title;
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
        if(mid.matches("(?:와|과|이?랑|하고|그리고|및|에|,|·|/)?")){
            // The action can precede the entire list of times, or straddle it.
            if(!before.isEmpty()&&!tail.matches(".*(?:가야\\s*(?:하고|되고)|가고|그리고|후에|한 뒤).*")){
                String shared=activity((before+" "+tail).trim());
                if(!shared.isEmpty()&&!JOURNAL.matcher(shared).find()&&Expense.find(shared,false)==null)
                    return new Pair(a,b,shared,shared);
            }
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
        text=text.replaceAll("(오전|오후|저녁|아침|밤|낮|새벽)(?=[한두세네다여일열아])","$1 ")
            .replaceAll("(?<![가-힣])정오(?=에|\\s|$)","12:00").replaceAll("(?<![가-힣])자정(?=에|\\s|$)","00:00");
        Matcher m=Pattern.compile("(?<![가-힣])((?:열\\s*)?[한두]|세|네|다섯|여섯|일곱|여덟|아홉|열)\\s*시(?!간|적|험|작|장|대|설|청|즌)").matcher(text);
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
    private static int prefix(Matcher m){
        String label=m.group(1);
        if(label.equals("메모")||label.equals("노트"))return NOTE;
        if(label.equals("일정")||label.equals("약속"))return EVENT;
        if(label.equals("지출")||label.equals("가계부"))return COST;
        return TASK;
    }
    static LocalDate resolveDay(Matcher d,LocalDate base){
        if(d.group(2)!=null){
            DayOfWeek dow=DayOfWeek.of("월화수목금토일".indexOf(d.group(2))+1);
            if(d.group(1)==null)return base.with(TemporalAdjusters.nextOrSame(dow));
            int week=d.group(1).equals("다음")?1:d.group(1).equals("지난")?-1:0;
            return base.plusWeeks(week).with(dow);
        }
        if(d.group(4)!=null){
            int y=d.group(3)==null?base.getYear():Integer.parseInt(d.group(3));
            LocalDate value=LocalDate.of(y,Integer.parseInt(d.group(4)),Integer.parseInt(d.group(5)));
            return d.group(3)==null&&value.isBefore(base)?value.plusYears(1):value;
        }
        switch(d.group()){
            case "내일":case "익일":return base.plusDays(1);
            case "모레":case "내일모레":case "내일모래":return base.plusDays(2);
            case "글피":return base.plusDays(3);
            case "어제":return base.minusDays(1);
            case "그제":case "그저께":return base.minusDays(2);
            default:return base;
        }
    }
    private static String without(String s,Matcher m){
        String tail=s.substring(m.end()).replaceFirst("^(?:에는|까지는|까지|에도|에|엔|은|는)(?=\\s|$)","");
        return Expense.tidy(s.substring(0,m.start())+" "+tail);
    }
    private void note(String s,LocalDate base){
        type=NOTE;title=s;date=base;time="";pair=null;cost=0;
    }
    Parser(String raw,LocalDate base){
        String original=raw.trim(),s=original.replaceAll("\\s+"," ");
        date=base;
        int forced=-1;
        Matcher marker=PREFIX.matcher(s);
        if(marker.find()){
            forced=prefix(marker);
            if(forced==NOTE){note(PREFIX.matcher(original).replaceFirst(""),base);return;}
            s=s.substring(marker.end());
        }
        if(forced<0&&(INFO.matcher(s).find()||s.endsWith("?")||s.endsWith("？")||s.matches(".*(?:있나|있나요|할까|할까요|되나|되나요)[.!~]*$"))){note(original,base);return;}
        Matcher d=DAY.matcher(s);
        boolean dated=false,until=false;
        if(d.find()){
            try{
                date=resolveDay(d,base);dated=true;
                String rest=s.substring(d.end());
                until=rest.matches("^\\s*까지.*");
                if(until)s=Expense.tidy(s.substring(0,d.start())+" "+rest.replaceFirst("^\\s*까지(?:는)?\\s*",""));
                else s=without(s,d);
            }catch(DateTimeException invalid){/* Keep an invalid date in the title. */}
        }
        s=spoken(s);
        if(forced<0||forced==EVENT){
            boolean daily=until&&s.matches(".*(?:매일|날마다).*");
            pair=pairOf(daily?s.replaceFirst("매일|날마다","").trim():s);
            if(pair!=null){pair.until=until;pair.daily=daily;}
            if(pair!=null){type=EVENT;title=pair.titles[0];time=pair.times[0];return;}
        }
        Matcher clock=CLOCK.matcher(s);
        boolean hasTime=clock.find();
        if(hasTime){
            time=clockText(clock);
            boolean range=s.substring(clock.end()).matches("^\\s*(?:부터|~|–|—|-).*");
            if(!range)s=without(s,clock);
        }
        String text=Expense.priceTags(Expense.tidy(s));
        Expense money=Expense.find(text,forced==COST);
        if(money!=null&&!money.multiple)cost=money.value;
        // A viewing plan at a fixed time is an event. Explicit task prefixes,
        // deadlines and requests to check something still keep task priority.
        Matcher watch=WATCH.matcher(text);
        if(hasTime&&money==null&&!original.contains("까지")&&(forced<0||forced==EVENT)&&watch.matches()
                &&watch.group(1).trim().matches(".*(?:애니|애니메이션|영화|드라마|시리즈|영상|유튜브|방송|공연|야구|축구|경기|티비|TV|티브이|예능|뉴스|넷플릭스|연극|뮤지컬|콘서트|만화|강의|[0-9]+화)")){
            title=watch.group(1).trim()+" 보기";type=EVENT;return;
        }
        boolean obligation=OBLIGATION.matcher(text).find();
        boolean action=ACTION.matcher(text).find()||taskNoun(text);
        boolean past=JOURNAL.matcher(text).find();
        boolean future=date.isAfter(base);
        if(forced>=0)type=forced;
        else if(money!=null&&money.multiple){note(original,base);return;}
        else if(hasTime && money==null && !original.contains("까지") &&
                (APPOINTMENT.matcher(text).matches() ||
                 text.matches(".*(?:공부|운동|연습|복습|회의)할"+TASK_PLAN) || !obligation &&
                (MEETING.matcher(text).find() || TASK_PLAN_END.matcher(text).find() ||
                 TASK_NOUN_END.matcher(text).find() && text.matches(".*할"+TASK_PLAN))))
            type=EVENT;
        else if(obligation)type=TASK;
        else if(money!=null&&Expense.informational(text)){note(original,base);return;}
        else if(action&&(money==null||!Expense.spent(text)||future||text.endsWith("하기")))type=TASK;
        else if(money!=null){
            if(future&&!Expense.spent(text)){note(original,base);return;}
            type=COST;
        }else if(past||text.endsWith("?")||text.endsWith("？")){note(original,base);return;}
        else if(hasTime||dated||MEETING.matcher(text).find())type=EVENT;
        else{note(original,base);return;}
        if(type==COST){
            time="";
            title=money!=null&&!money.multiple?money.title():text;
        }else{
            title=type==TASK?taskTitle(text):eventTitle(text);
            cost=0;
        }
        if(title.isEmpty())title=original;
    }
}
