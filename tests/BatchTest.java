package app.isol.dump;
import java.time.*;
import java.util.*;
import static app.isol.dump.Parser.*;
final class BatchTest {
    static LocalDate now=LocalDate.of(2026,12,28);
    static int tests;
    static void check(String raw,String expected){
        StringJoiner j=new StringJoiner("/");
        for(Batch.Part p:Batch.parse(raw,now)){
            j.add(labels[p.type]+" "+p.title+" "+(p.cost>0?""+p.cost:p.time)+(p.ambiguous?"?":"")+"@"+(p.date.toEpochDay()-now.toEpochDay()));
        }
        assert expected.equals(j.toString()):raw+" -> "+j;
        tests++;
    }
    public static void main(String[] args){
        for(String s:new String[]{"오늘 1만원짜리 커피사고 1시에 애니 볼거라고 했는데","오늘 1만원짜리 커피사고 1시에 애니 볼거야","오늘 만원짜리 커피 사고 한 시에 애니 볼 거라고","오늘 10,000원짜리 커피를 사고 1시에 애니를 볼 예정이야","오늘 커피 1만원 결제하고 1시에 애니 볼거야","오늘 1만원짜리 커피사고1시에 애니 볼거야"})
            check(s,"지출 커피 10000@0/일정 애니 보기 01:00?@0");
        check("오늘 커피 4,500원, 내일 오후 2시 팀플 회의","지출 커피 4500@0/일정 팀플 회의 14:00@1");
        check("오늘 커피 4500원과 빵 3000원 샀어","지출 커피 4500@0/지출 빵 3000@0");
        check("커피 4500원, 빵 3000원, 택시비 1.2만원","지출 커피 4500@0/지출 빵 3000@0/지출 택시비 12000@0");
        check("오늘 13:00 회의하고 커피 3500원 샀어","일정 회의 13:00@0/지출 커피 3500@0");
        check("어제 커피 4000원 사고 빵 3000원 샀어. 내일 오후 세 시 반 진료","지출 커피 4000@-1/지출 빵 3000@-1/일정 진료 15:30@1");
        check("커피 4500원 그리고 내일 3시까지 과제 제출해야 해","지출 커피 4500@0/할 일 과제 제출해야 해 03:00?@1");
        check("오후 2시 수업\n할 일: 책 반납\n메모: 수업 자료","일정 수업 14:00@0/할 일 책 반납 @0/메모 수업 자료 @0");
        for(String raw:new String[]{"오늘 1시에 1만원짜리 커피 샀어","커피 4,500원짜리 한 잔 마셨어","1시부터 5시까지 공부","1시 5시에 돌보러 가야하고 다시 와야해","오늘 커피 4500원 먹고 왔어","메모: 커피 4500원, 1시 회의","커피 1만원 사고 2시 회의 갈까?","카드로 1만원 결제하고 취소했어","오늘 커피 4500원 짜리 먹었어","오늘 오후 1시, 회의","택시 1만 2천500원 결제","오늘 커피 1만원 주고 샀어"})check(raw,"");
        System.out.println("Batch checks passed: "+tests);
    }
}
