package app.isol.dump;

import java.time.LocalDate;
final class NoteSummaryTest {
    static final LocalDate NOW=LocalDate.of(2026,12,29);
    static int count;
    static void check(String raw,int offset,String expected){
        NoteSummary x=NoteSummary.make(raw,NOW,NOW,false);
        assert x.date.equals(NOW.plusDays(offset)):raw+" -> "+x.date;
        assert x.text.equals(expected):raw+" -> "+x.text;
        count++;
    }
    public static void main(String[] args){
        check("내일 아침에 일어나면 책상 조립하고 현재 책상에서 짐 옮겨야해",1,"아침에 일어나서 책상 조립 후 책상 짐 옮기기");
        check("금요일에 학교 끝나고 도서관 가서 공부해야지",3,"학교 끝나고 도서관에서 공부하기");
        check("다음 주 월요일에 교수님한테 메일 보내야 돼",6,"교수님께 메일 보내기");
        check("메모: 내일 오전 9시 보고서를 제출해야 해",1,"오전 9시 보고서 제출하기");
        check("이번 주 목요일 저녁 7시 서류 챙겨야 해",2,"저녁 7시 서류 챙기기");
        check("2027년 1월 2일 오전 10시 예약",4,"오전 10시 예약");
        check("1월 2일에 택배 받아야해",4,"택배 받기");
        check("2027-01-03 아침 약속",5,"아침 약속");
        check("모레 오후 3시 파일 백업하고 노트북 정리해야 돼",2,"오후 3시 파일 백업 후 노트북 정리하기");
        check("내일 자료 보내지 말기",1,"자료 보내지 말기");
        check("내일 안 가야 해",1,"안 가야 해");
        check("오늘 3만원 송금해야 해",0,"3만원 송금하기");
        check("내일 수요일에 발표 준비해야지",1,"발표 준비하기");
        check("2월 30일 만나기",0,"2월 30일 만나기");
        check("오늘과 내일의 차이",0,"오늘과 내일의 차이");
        check("내일 가고 모레 돌아오기",0,"내일 가고 모레 돌아오기");
        check("2026년 12월 29일",0,"2026년 12월 29일");
        check("메모: 영수증 12,000원\n계좌 1234",0,"영수증 12,000원\n계좌 1234");
        check("메모: 책상이 예쁘다",0,"책상이 예쁘다");
        check("내일 아침에 일어나서 책상을 조립한 뒤 기존 책상에서 짐을 옮겨야 돼",1,"아침에 일어나서 책상 조립 후 책상 짐 옮기기");
        check("다음주 화요일에 강의 자료를 읽어야 해",7,"강의 자료 읽기");
        check("내일 아침 9시 자료 보내야 해",1,"아침 9시 자료 보내기");
        check("모레 오후 2시 수업",2,"오후 2시 수업");
        check("내일 서류를 보내야 할까?",1,"서류를 보내야 할까?");
        check("오늘 저녁 6시 약속 취소하지 마",0,"저녁 6시 약속 취소하지 마");
        NoteSummary explicit=NoteSummary.make("내일 자료 보내야 해",NOW,NOW.plusDays(4),true);
        assert explicit.date.equals(NOW.plusDays(4))&&explicit.text.contains("내일");
        System.out.println("Note summary cases passed: "+count+" plus date override");
    }
}
