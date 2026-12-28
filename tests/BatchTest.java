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
        for(String price:new String[]{"4500짜리","4500 짜리","4,500짜리","4500원짜리","4,500원 짜리"})
        for(String buy:new String[]{"커피 샀고","커피를 샀고","커피 사고","커피사고","커피를 구매하고"})
        for(String plan:new String[]{"애니 봐야해","애니를 봐야 해","애니 봐야 돼","애니 볼 거야"})
            check("오늘 "+price+" "+buy+" 10시에 "+plan,"지출 커피 4500@0/일정 애니 보기 10:00?@0");
        check("오늘 4500짜리 커피 샀고 밤 10시에 영화 봐야해","지출 커피 4500@0/일정 영화 보기 22:00@0");
        check("오늘 4500짜리 커피 샀고 10시까지 애니 봐야해","지출 커피 4500@0/할 일 애니 봐야해 10:00?@0");
        for(String s:new String[]{"오늘 1만원짜리 커피사고 1시에 애니 볼거라고 했어","오늘 커피 만원 사고 한시에 애니 볼 거야","오늘 1만원짜리 커피사고 1시에 애니 볼거라고 했는데","오늘 1만원짜리 커피사고 1시에 애니 볼거야","오늘 만원짜리 커피 사고 한 시에 애니 볼 거라고","오늘 10,000원짜리 커피를 사고 1시에 애니를 볼 예정이야","오늘 커피 1만원 결제하고 1시에 애니 볼거야","오늘 1만원짜리 커피사고1시에 애니 볼거야"})
            check(s,"지출 커피 10000@0/일정 애니 보기 01:00?@0");
        check("오늘 1만원짜리 커피 사고 오후 1시에 애니 볼거고 5시에는 친구 만나기로 했어","지출 커피 10000@0/일정 애니 보기 13:00@0/일정 친구 만나기 05:00?@0");
        check("1시에 애니 볼거고 커피 10000원 샀어","일정 애니 보기 01:00?@0/지출 커피 10000@0");
        check("내일 아침 9시까지 과제 내고 오후 1시에 애니 볼거야","할 일 과제 내기 09:00@1/일정 애니 보기 13:00@1");
        check("오전 10시 회의 후 커피 4,500원 결제","일정 회의 10:00@0/지출 커피 4500@0");
        check("커피 10000원 사먹고 1시에 애니 볼 건데","지출 커피 10000@0/일정 애니 보기 01:00?@0");
        check("12시에 점심 먹고 2시에 애니 볼거야","일정 점심 먹기 12:00?@0/일정 애니 보기 02:00?@0");
        check("오늘 커피 4,500원, 내일 오후 2시 팀플 회의","지출 커피 4500@0/일정 팀플 회의 14:00@1");
        check("오늘 커피 4500원과 빵 3000원 샀어","지출 커피 4500@0/지출 빵 3000@0");
        check("커피 4500원, 빵 3000원, 택시비 1.2만원","지출 커피 4500@0/지출 빵 3000@0/지출 택시비 12000@0");
        check("오늘 13:00 회의하고 커피 3500원 샀어","일정 회의 13:00@0/지출 커피 3500@0");
        check("어제 커피 4000원 사고 빵 3000원 샀어. 내일 오후 세 시 반 진료","지출 커피 4000@-1/지출 빵 3000@-1/일정 진료 15:30@1");
        check("커피 4500원 그리고 내일 3시까지 과제 제출해야 해","지출 커피 4500@0/할 일 과제 제출해야 해 03:00?@1");
        check("오후 2시 수업\n할 일: 책 반납\n메모: 수업 자료","일정 수업 14:00@0/할 일 책 반납 @0/메모 수업 자료 @0");
        for(String raw:new String[]{"오늘 1시에 1만원짜리 커피 샀어","커피 4,500원짜리 한 잔 마셨어","1시부터 5시까지 공부","1시 5시에 돌보러 가야하고 다시 와야해","오늘 커피 4500원 먹고 왔어","메모: 커피 4500원, 1시 회의","커피 1만원 사고 2시 회의 갈까?","카드로 1만원 결제하고 취소했어","오늘 커피 4500원 짜리 먹었어","오늘 오후 1시, 회의","택시 1만 2천500원 결제","오늘 커피 1만원 주고 샀어"})check(raw,"");
        for(String money:new String[]{"만원","1만원","10,000원","10000원","일만 원"})
        for(String action:new String[]{"커피사고","커피 사고","커피를 사고","커피를 구매하고"})
        for(String time:new String[]{"1시에","한 시에","오후 한 시에","오후 1시에","13:00에"})
        for(String plan:new String[]{"애니 볼거야","애니 볼 거야","애니를 볼 거라고 했어","애니 볼 예정이야"}){
         String s="오늘 "+money+"짜리 "+action+" "+time+" "+plan;
         List<Batch.Part> ps=Batch.parse(s,now);
         assert ps.size()==2:s;
         assert ps.get(0).type==3&&ps.get(0).cost==10000&&ps.get(0).title.equals("커피"):s+" -> "+ps.get(0).title;
         assert ps.get(1).type==1&&ps.get(1).title.equals("애니 보기"):s+" -> "+ps.get(1).title;
         boolean vague=time.startsWith("1시")||time.startsWith("한");
         assert ps.get(1).ambiguous==vague&&ps.get(1).time.equals(vague?"01:00":"13:00"):s;
         tests++;
        }
        System.out.println("Batch checks passed: "+tests);
    }
}
