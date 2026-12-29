package app.isol.dump;
import java.time.LocalDate;
class ParserTest {
    static LocalDate base=LocalDate.of(2026,12,27);
    static Parser parse(String s){return new Parser(s,base);}
    public static void main(String[] args){
        assert parse("오늘 4500짜리 커피 샀어").cost==4500;
        assert parse("오늘 4500짜리 커피 샀어").title.equals("커피");
        assert parse("10시에 애니 봐야해").type==Parser.EVENT;
        assert parse("10시에 애니 봐야해").title.equals("애니 보기");
        assert parse("10시에 서류 봐야 해").type==Parser.TASK;
        assert parse("할 일: 10시에 애니 봐야해").type==Parser.TASK;
        assert parse("4500짜리 보조배터리 규격").type!=Parser.COST;
        assert parse("4500짜리 커피 사야 해").type==Parser.TASK;
        assert parse("4500짜리 커피 안 샀어").type!=Parser.COST;
        Parser p=parse("내일 오후 3시 팀플 회의");
        assert p.type==1&&p.title.equals("팀플 회의")&&p.date.equals(base.plusDays(1))&&p.time.equals("15:00");
        assert parse("일본어 단어 복습").type==2;
        assert parse("할 일: 책 찾기").title.equals("책 찾기");
        // Task titles are short action phrases, without losing their amounts or qualifiers.
        String[][] tasks={
            {"나 강아지 보러가야해","강아지 보러 가기"},
            {"나는 강아지 보러 가야 해","강아지 보러 가기"},
            {"내일 오후 3시까지 과제 제출해야 해","과제 제출하기"},
            {"내일 커피 4500원짜리 사야 해","커피 4500원짜리 사기"},
            {"친구한테 3만원 보내야 돼","친구한테 3만원 보내기"},
            {"할 일: 서류 봐야 해","서류 보기"},
            {"아침 아홉 시에 약 먹어야 해","약 먹기"},
            {"책 읽어야 돼","책 읽기"},
            {"병원 예약해야겠다","병원 예약하기"},
            {"일본어 단어 복습","일본어 단어 복습하기"},
            {"할 일: 약은 먹지 말아야 해","약은 먹지 말아야 해"},
            {"할 일: 나를 위한 시간","나를 위한 시간"}
        };
        for(String[] row:tasks){
            Parser task=parse(row[0]);
            assert task.type==Parser.TASK&&task.title.equals(row[1]):row[0]+" -> "+task.title;
        }
        Parser deadline=parse("내일 오후 3시까지 과제 제출해야 해");
        assert deadline.date.equals(base.plusDays(1))&&deadline.time.equals("15:00");
        // Existing-record editing and manually selected task classification share the same title rule.
        assert Parser.taskEditorTitle("나 강아지 보러가야해",parse("나 강아지 보러가야해"),false,base).equals("강아지 보러 가기");
        Parser unclassified=parse("나 영화 볼 거야");
        assert unclassified.type==Parser.NOTE;
        assert Parser.taskEditorTitle("나 영화 볼 거야",unclassified,true,base).equals("영화 보기");
        assert Parser.taskEditorTitle("나를 위한 시간",parse("나를 위한 시간"),false,base).equals("나를 위한 시간");
        assert Parser.taskEditorTitle("",parse(""),true,base).isEmpty();
        assert parse("메모: 나 강아지 보러가야해").title.equals("나 강아지 보러가야해");
        assert parse("커피 4,500원").cost==4500;
        assert parse("점심 1.5만원").cost==15000;
        assert parse("메모 내일 10시").type==0;
        assert parse("다음 주 월요일 오전 12시 반 미팅").time.equals("00:30");
        assert parse("다음 주 월요일 오전 12시 반 미팅").date.equals(base.plusDays(1));
        assert parse("1월 2일 09:05 시험").date.getYear()==2027;
        assert parse("2027-03-11 발표").date.equals(LocalDate.of(2027,3,11));
        assert parse("아이디어").type==0;
        assert Parser.amount("4500")==4500;
        for(String txt:new String[]{"1시 5시에 돌보러 가야하고 다시 와야해","한 시 다섯 시에 돌보러 가야 하고 돌아와야 해","1시에 돌보러 가고 5시에 돌아와야 해","1시 5시에 돌보러 가야하고 돌아와야한다고"}){
            Parser.Pair pair=parse(txt).pair;
            assert pair!=null : txt;
            assert pair.titles[0].equals("돌보러 가기")&&pair.titles[1].equals("돌아오기"):String.join("/",pair.titles);
            assert pair.ambiguous[0]&&pair.ambiguous[1];
        }
        LocalDate first=LocalDate.of(2026,12,28);
        for(String raw:new String[]{"12월 31일까지 강아지보러 가야해 1시랑 5시에","12월 31일 까지 강아지 보러 가야 해 한 시랑 다섯 시에","강아지보러 가야해 1시와 5시에 12월 31일까지","12월 31일까지 1시랑 5시에 강아지 보러 가야 해","12월 31일까지 강아지 1시랑 5시에 보러 가야해"}){
            Parser x=new Parser(raw,first);
            assert x.type==Parser.EVENT&&x.pair!=null&&x.pair.until&&x.date.equals(first.plusDays(3)):raw+" -> "+x.title;
            assert x.pair.titles[0].equals("강아지 보러 가기")&&x.pair.titles[1].equals(x.pair.titles[0]):raw+" -> "+String.join("/",x.pair.titles);
            assert x.pair.display(0).equals("1시")&&x.pair.display(1).equals("5시"):raw;
            assert Batch.parse(raw,first).isEmpty():raw;
        }
        Parser.Pair mixed=parse("내일까지 매일 강아지보러 가야해 오전 1시랑 오후 5시에").pair;
        assert mixed.daily&&mixed.times[0].equals("01:00")&&mixed.times[1].equals("17:00")&&!mixed.ambiguous[1];
        assert parse("내일 약 먹기 1시 반이랑 5시 20분에").pair.times[0].equals("01:30");
        assert parse("오늘 회의 1시부터 5시까지").pair==null;
        assert parse("내일 5시까지 과제 제출해야 해").pair==null;
        System.out.println("Trailing and leading clock list checks passed");
        Parser.Pair restored=Parser.recover("01:00","5시에 돌보러 가야하고 다시 와야해");
        assert restored!=null&&restored.titles[1].equals("돌아오기");
        assert parse("1시부터 5시까지 공부").pair==null;
        assert parse("2시간 운동").time.isEmpty();
        assert parse("내일 오후 1시 진료, 오후 5시 귀가").pair.times[1].equals("17:00");
        assert parse("메모 1시 5시 미정").pair==null;
        assert parse("내일 1시 모레 5시 병원").pair==null;
        String[][] spending={
            {"오늘 커피 4500원짜리 먹었어","커피","4500"},
            {"오늘 커피 4500원짜리 먹었어라고 했어","커피","4500"},
            {"오늘 카페에서 아이스 아메리카노 한 잔에 4,500원을 썼어","아이스 아메리카노","4500"},
            {"오늘 오후 세 시에 커피 4500원 짜리 마셨어","커피","4500"},
            {"커피 4500원짜리 한 잔 마셨어","커피","4500"},
            {"커피 4500원 카드 결제","커피","4500"},
            {"어제 카페에서 사천오백 원짜리 커피 샀어","커피","4500"},
            {"오늘 저녁에 편의점에서 삼각김밥을 1500원에 샀어","삼각김밥","1500"},
            {"어제 택시를 타고 만 오천 원 썼어","택시","15000"},
            {"점심 1.5 만원","점심","15000"},
            {"택시비 1만 2천500원 결제했어","택시비","12500"},
            {"커피값으로 4천5백 원 냈어","커피","4500"},
            {"지출: 책 12,000","책","12000"},
            {"교통비 ₩1,400","교통비","1400"},
            {"오늘 점심으로 돈까스 12000원 먹음","돈까스","12000"},
            {"커피 마셨는데 4500원 나왔어","커피","4500"},
            {"오늘 4500원 썼어","기타 지출","4500"}
        };
        for(String[] row:spending){
            Parser item=parse(row[0]);
            assert item.type==Parser.COST&&item.title.equals(row[1])&&item.cost==Long.parseLong(row[2])&&item.time.isEmpty()
                : row[0]+" -> "+item.title+" "+item.cost+" "+item.type;
        }
        for(String raw:new String[]{"내일 커피 4500원짜리 사야 해","내일 2시에 5000원짜리 책 살 거야","오늘 오후 세 시까지 과제 제출해야 해","친구한테 3만원 보내야 돼","택시비 15000원 결제하기","내일 병원 예약해야겠다","할 일: 3시 회의 자료 찾기","아침 아홉 시에 약 먹기"}){
            assert parse(raw).type==Parser.TASK:raw;
        }
        for(String raw:new String[]{"커피 4500원인데 비싸네","오늘은 날씨가 좋다","오늘 3시에 밥 먹었어","내일 비 온대","이번 달 예산 30만원","5000원 환불받았어","오늘 5만원 입금됐어","커피 4500원과 빵 3000원 샀어","인증번호 123456","메모: 내일 2시 회의 3000원","오늘 커피 4500원 안 샀어","4500원짜리 커피 살까?","오늘 3만원 썼어?"}){
            assert parse(raw).type==Parser.NOTE:raw;
        }
        assert parse("메모: 커피 4500원").title.equals("커피 4500원");
        assert parse("오늘 커피 4500원짜리 먹었어").date.equals(base);
        assert parse("어제 택시 10000원").date.equals(base.minusDays(1));
        assert parse("모레 오후 세 시 반 미팅").time.equals("15:30");
        assert parse("다음주 화요일 오전 열한시에 수업 있어").title.equals("수업");
        assert parse("내일 정오에 팀플 회의가 있어").time.equals("12:00");
        assert parse("내일 정오에 팀플 회의가 있어").title.equals("팀플 회의");
        assert parse("일정: 내일 오후 네시 공부").type==Parser.EVENT;
        assert parse("내일 오후 3시까지 과제 제출").time.equals("15:00");
        assert parse("이번 주 금요일 발표").date.equals(base.minusDays(2));
        assert parse("아침 회의").type==Parser.EVENT;
        assert parse("1시부터 5시까지 공부").title.contains("1시부터 5시까지");
        assert parse("아르바이트 2시간").time.isEmpty();
        assert Expense.legacy("커피 짜리 먹었어").equals("커피");
        assert Expense.legacy("커피 짜리 세트").equals("커피 짜리 세트");
        assert Parser.amount("1억 2천만 3천 원")==120003000;
        assert Parser.amount("0원")==0&&Parser.amount("12,34원")==0&&Parser.amount("0.1원")==0;
        System.out.println("Parser checks passed including "+spending.length+" exact expense titles and amounts");
    }
}
