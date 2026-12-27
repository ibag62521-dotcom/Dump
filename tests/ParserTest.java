package app.isol.dump;
import java.time.LocalDate;
class ParserTest {
    static LocalDate base=LocalDate.of(2026,12,27);
    static Parser parse(String s){return new Parser(s,base);}
    public static void main(String[] args){
        Parser p=parse("내일 오후 3시 팀플 회의");
        assert p.type==1&&p.title.equals("팀플 회의")&&p.date.equals(base.plusDays(1))&&p.time.equals("15:00");
        assert parse("일본어 단어 복습").type==2;
        assert parse("할 일: 책 찾기").title.equals("책 찾기");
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
        Parser.Pair restored=Parser.recover("01:00","5시에 돌보러 가야하고 다시 와야해");
        assert restored!=null&&restored.titles[1].equals("돌아오기");
        assert parse("1시부터 5시까지 공부").pair==null;
        assert parse("2시간 운동").time.isEmpty();
        assert parse("내일 오후 1시 진료, 오후 5시 귀가").pair.times[1].equals("17:00");
        assert parse("메모 1시 5시 미정").pair==null;
        assert parse("내일 1시 모레 5시 병원").pair==null;
        System.out.println("Parser checks passed");
    }
}
