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
    static void record(int type,String raw,String clock,long price,String expected){
        NoteSummary result=NoteSummary.organize(raw,NOW,NOW,true,type,clock,price);
        assert result.date.equals(NOW):result.date;
        assert result.text.equals(expected):raw+" -> "+result.text+" expected "+expected;
        count++;
    }
    static void records(){
        for(int t:new int[]{Parser.NOTE,Parser.EVENT,Parser.TASK}){
            record(t,"방 물건 치우고 창문 수리 부탁해야하고 책이랑 공책 가져다 두고 연필, 펜 제외하고 서랍에 둬야해","",0,
                "방 물건 정리 후 창문 수리 부탁하기. 책이랑 공책 가져다 두고 연필, 펜 제외하고 서랍에 두기");
            record(t,"서류 챙겨야 하고 은행에 가야 해","",0,"서류 챙기기. 은행에 가기");
            record(t,"부모님한테 전화해야 해. 전등 꺼야 해!","",0,"부모님께 전화하기. 전등 끄기");
            record(t,"노트북을 챙겨야 해\n학생증은 빼고 서류를 보내야 돼","",0,"노트북 챙기기\n학생증은 빼고 서류 보내기");
            record(t,"오늘 우산을 챙겨야 해","",0,"우산 챙기기");
            record(t,"내일 우산을 챙겨야 해","",0,"내일 우산 챙기기");
            record(t,"내일 가고 모레 돌아오기","",0,"내일 가고 모레 돌아오기");
            record(t,"비가 오면 우산 챙겨야 해","",0,"비가 오면 우산 챙기기");
            record(t,"자료 보내지 말고 백업만 해야 해","",0,"자료 보내지 말고 백업만 해야 해");
            record(t,"파일을 삭제하면 안 돼","",0,"파일을 삭제하면 안 돼");
            record(t,"준비물은 가방에 넣어둬야 해","",0,"준비물은 가방에 넣어 두기");
            record(t,"회의가 취소됐어","",0,"회의가 취소됐어");
            record(t,"12,300원 송금해야 해","",0,"12,300원 송금하기");
            record(t,"수업 끝나면 책 두 권 반납해야지","",0,"수업 끝나면 책 두 권 반납하기");
            record(t,"공책은 제외하고 나머지만 챙겨야 해","",0,"공책은 제외하고 나머지만 챙기기");
            record(t,"주소 https://example.org/12/29","",0,"주소 https://example.org/12/29");
            record(t,"계좌번호 123-456-789","",0,"계좌번호 123-456-789");
            record(t,"고양이랑 강아지 챙겨야 해","",0,"고양이랑 강아지 챙기기");
            record(t,"친구들이랑 짐 챙겨야 해","",0,"친구들이랑 짐 챙기기");
            record(t,"책을 읽고 양치를 해야 해","",0,"책을 읽고 양치하기");
            record(t,"과제를 끝내야 해","",0,"과제 끝내기");
            record(t,"저녁에 강아지 산책해야 해","",0,"저녁에 강아지 산책하기");
            record(t,"현관문 잠금 확인해 줘","",0,"현관문 잠금 확인하기");
            record(t,"약속 취소하지 말아 주세요","",0,"약속 취소하지 말아 주세요");
            record(t,"장보기","",0,"장보기");
            record(t,"도서관에 갈까?","",0,"도서관에 갈까?");
            record(t,"분리수거해야 하고 설거지해야 돼","",0,"분리수거하기. 설거지하기");
            for(String end:new String[]{"야해","야 해요","야 돼","야 합니다","야겠다","야지","야 함","야된다"}){
                record(t,"상자를 창고에 둬"+end,"",0,"상자를 창고에 두기");
                record(t,"코드를 검토해"+end,"",0,"코드 검토하기");
            }
        }
        record(Parser.TASK,"오후 3시까지 보고서를 제출해야 해","15:00",0,"오후 3시까지 보고서 제출하기");
        record(Parser.TASK,"오전 8시에 약 먹어야 해","08:00",0,"약 먹기");
        record(Parser.EVENT,"일정: 오늘 오후 3시에 치과에서 진료받기로 했어","15:00",0,"치과 진료");
        record(Parser.EVENT,"오전 9시에 팀 회의가 있어요","09:00",0,"팀 회의");
        record(Parser.EVENT,"오전 9시에 팀 회의가 있어요","10:00",0,"오전 9시에 팀 회의");
        record(Parser.EVENT,"오전 10시부터 12시까지 회의가 있어","10:00",0,"오전 10시부터 12시까지 회의");
        record(Parser.EVENT,"오후 2시 수업, 5시 모임","14:00",0,"오후 2시 수업, 5시 모임");
        record(Parser.EVENT,"약속 취소하지 마","",0,"약속 취소하지 마");
        record(Parser.COST,"오늘 카페에서 커피 두 잔에 9천 원 썼어","",9000,"커피 2잔");
        record(Parser.COST,"지출: 오늘 아메리카노 4,500원 결제했어","",4500,"아메리카노");
        record(Parser.COST,"아메리카노를 구매했어","",4500,"아메리카노");
        record(Parser.COST,"샌드위치 사 먹었어","",5500,"샌드위치");
        record(Parser.COST,"기차표 3만원 환불받았어","",30000,"기차표 3만원 환불받았어");
        record(Parser.COST,"커피 5000원 빵 3000원","",8000,"커피 5000원 빵 3000원");
        record(Parser.COST,"점심 8천원 결제했어","",9000,"점심 8천원 결제했어");
        record(Parser.COST,"커피 4500원 안 샀어","",4500,"커피 4500원 안 샀어");
        record(Parser.COST,"영수증 9,000원\n주문번호 123","",9000,"영수증 9,000원\n주문번호 123");
        record(Parser.COST,"책 12권 3만원에 샀어","",30000,"책 12권");
        for(String s:new String[]{"3.14 버전","버전 1.10","v1.10.4","10.5 kg","1.5리터","2.3 m","1.5 L","2.5%","1.25배속","1.5만원"}){
            check(s+" 확인해야 해",0,s+" 확인하기");
            Parser parsed=new Parser(s+" 확인해야 해",NOW);
            assert parsed.date.equals(NOW)&&parsed.title.contains(s):s+" "+parsed.date+" "+parsed.title;
        }
        record(Parser.EVENT,"오후 2시에 세미나가 있을 예정이야","14:00",0,"세미나");
        check("12월 31일까지 제출해야 해",2,"12월 31일까지 제출하기");
        check("메모: 2027년 1월 1일에 알람을 켜야 해",3,"알람 켜기");
    }
    public static void main(String[] args){
        assert NoteSummary.supportsToggle(Parser.NOTE);
        assert NoteSummary.supportsToggle(Parser.TASK);
        assert !NoteSummary.supportsToggle(Parser.EVENT);
        assert !NoteSummary.supportsToggle(Parser.COST);
        records();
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
