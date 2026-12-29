package app.isol.dump;
import java.time.*;
import java.util.*;
import static app.isol.dump.Parser.*;
final class TitleRulesTest {
 static final LocalDate BASE=LocalDate.of(2026,12,30);
 static void expect(String raw,int type,String title,int offset,String time,long cost){
  Parser p=new Parser(raw,BASE);
  assert p.type==type && p.title.equals(title) && p.date.equals(BASE.plusDays(offset)) && p.time.equals(time) && p.cost==cost:
    raw+" -> "+labels[p.type]+" | "+p.title+" | "+p.date+" | "+p.time+" | "+p.cost;
 }
 public static void main(String[] args){
  expect("내일 오후 3시까지 과제 제출해야 해",TASK,"과제 제출하기",1,"15:00",0);
  expect("강아지 보러 가야 해",TASK,"강아지 보러 가기",0,"",0);
  expect("일본어 단어 복습해야겠다",TASK,"일본어 단어 복습하기",0,"",0);
  expect("일본어 단어 복습",TASK,"일본어 단어 복습하기",0,"",0);
  expect("할 일: 책상 조립",TASK,"책상 조립하기",0,"",0);
  expect("내일 오전 10시에 병원에서 진료받기로 했어",EVENT,"병원 진료",1,"10:00",0);
  expect("금요일 오후 2시에 팀플 회의가 있어",EVENT,"팀플 회의",2,"14:00",0);
  expect("토요일 오후 7시에 영화 볼 거야",EVENT,"영화 보기",3,"19:00",0);
  expect("내일 3만원짜리 책 사야 해",TASK,"3만원짜리 책 사기",1,"",0);
  expect("월요일까지 보고서 보내야 해",TASK,"보고서 보내기",5,"",0);
  expect("약 먹지 말아야 해",TASK,"약 먹지 말아야 해",0,"",0);
  expect("내일 회의 있나?",NOTE,"내일 회의 있나?",0,"",0);
  expect("메모: 내일 과제 제출해야 해",NOTE,"내일 과제 제출해야 해",0,"",0);
  expect("편의점에서 삼각김밥 1,500원에 샀어",COST,"삼각김밥",0,"",1500);
  expect("친구 생일 선물로 3만원 썼어",COST,"친구 생일 선물",0,"",30000);
  expect("카페에서 커피 두 잔에 9천 원 썼어",COST,"커피 2잔",0,"",9000);
  expect("커피 한 잔 마시고 4500원 결제했어",COST,"커피",0,"",4500);
  expect("환불 3000원 받았어",NOTE,"환불 3000원 받았어",0,"",0);
  List<Batch.Part> p=Batch.parse("책상 조립하고 짐 옮겨야 해",BASE);
  assert p.size()==2 && p.get(0).type==TASK && p.get(0).title.equals("책상 조립하기") && p.get(1).type==TASK && p.get(1).title.equals("짐 옮기기"):p.size();
  p=Batch.parse("내일 2시에 회의하고 커피 4500원 썼어",BASE);
  assert p.size()==2 && p.get(0).type==EVENT && p.get(0).title.equals("회의") && p.get(0).date.equals(BASE.plusDays(1)) && p.get(1).type==COST && p.get(1).title.equals("커피") && p.get(1).cost==4500:p.size();
  expect("할 일: 서류를 제출해야 한다고",TASK,"서류 제출하기",0,"",0);
  expect("내일 오전 10시까지 회의 자료 작성해야 해",TASK,"회의 자료 작성하기",1,"10:00",0);
  expect("내일 2시 회의가 취소됐어",NOTE,"내일 2시 회의가 취소됐어",0,"",0);
  expect("커피 4500원짜리 두 잔 마셨어",COST,"커피 2잔",0,"",4500);
  expect("책 12권 3만원에 샀어",COST,"책 12권",0,"",30000);
  assert Parser.forCategory("내일 오후 3시까지 과제 제출해야 해",EVENT,BASE).type==EVENT;
  Parser forced=Parser.forCategory("내일 3만원짜리 책 사야 해",COST,BASE);
  assert forced.type==COST&&forced.cost==30000;
  assert Parser.forCategory("메모: 나 강아지 보러 가야 해",TASK,BASE).title.equals("강아지 보러 가기");
  expect("내일 오후 3시 병원 예약",EVENT,"병원 예약",1,"15:00",0);
  expect("내일 회의 있나",NOTE,"내일 회의 있나",0,"",0);
  expect("만두 2개 3000원 샀어",COST,"만두 2개",0,"",3000);
  expect("내일 오후 3시에 도서관에서 공부할 거야",EVENT,"도서관에서 공부하기",1,"15:00",0);
  expect("금요일 오후 2시에 팀플 회의 예정이야",EVENT,"팀플 회의",2,"14:00",0);
  System.out.println("Category title rules passed");
 }
}
