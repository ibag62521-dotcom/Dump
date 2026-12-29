package app.isol.dump;

import java.util.*;

/** Stable keys are stored only for explicit overrides. Empty means follow the title. */
final class ExpenseIcons {
    static final String FOOD="식음료", TRANSIT="교통", LIFE="쇼핑 · 생활",
        HEALTH="건강 · 운동", TRAVEL="여가 · 여행", BILLS="주거 · 통신", OTHER="기타 지출";
    static final Map<String,ExpenseIcons> ALL=new LinkedHashMap<>();
    final String key,group,label,path;
    final String[] hints;
    private ExpenseIcons(String group,String key,String label,String hints,String path){
        this.group=group;this.key=key;this.label=label;this.path=path;
        this.hints=hints.split(" ");
        ALL.put(key,this);
    }
    static ExpenseIcons resolve(String title,String override){
        ExpenseIcons fixed=ALL.get(override);
        if(fixed!=null)return fixed;
        String text=title.toLowerCase(Locale.ROOT).replaceAll("\\s+","");
        ExpenseIcons best=ALL.get("wallet");
        int length=0;
        // More specific words such as 버스, 고속버스 and 버스터미널 may overlap.
        for(ExpenseIcons icon:ALL.values())for(String hint:icon.hints){
            if(hint.length()>length&&text.contains(hint)){
                best=icon;length=hint.length();
            }
        }
        return best;
    }
    static {
        new ExpenseIcons(FOOD,"coffee","커피잔","커피 카페 아메리카노 아아 라떼 에스프레소 스타벅스 스벅 투썸 이디야 메가커피 컴포즈 커피빈 coffee cafe",
            "M3 9 H17 V15 Q17 21 10 21 Q3 21 3 15 Z M17 10 H19 C23 10 23 16 17 16 M7 6 Q6 5 7 3 M11 6 Q10 5 11 3 M15 6 Q14 5 15 3");
        new ExpenseIcons(FOOD,"drink","테이크아웃 컵","음료 버블티 주스 스무디 에이드 밀크티 공차 콜라 탄산 테이크아웃",
            "M5 10 H19 L17 21 H7 Z M4 10 L6 6 H18 L20 10 M13 6 L15 2 H18");
        new ExpenseIcons(FOOD,"meal","식사","점심 저녁 아침 식사 식비 외식 밥집 밥값 식당 배달 배민 요기요 쿠팡이츠 한식 중식 일식 학식 도시락 초밥 고기 샐러드 국밥 김밥 치킨 떡볶이",
            "M3 3 V8 Q3 11 6 11 Q9 11 9 8 V3 M6 3 V21 M19 21 V3 Q14 5 14 13 H19");
        new ExpenseIcons(FOOD,"bread","빵","빵 베이커리 파리바게뜨 뚜레쥬르 샌드위치 베이글 토스트",
            "M3 17 C0 11 6 5 12 5 C18 5 24 11 21 17 Q20 19 17 19 H7 Q4 19 3 17 Z M8 7 L10 11 M13 6 L15 10");
        new ExpenseIcons(FOOD,"bowl","면 요리","라면 라멘 국수 냉면 마라탕 우동 짬뽕 파스타 짜장면 쌀국수",
            "M2 11 H22 Q20 19 12 19 Q4 19 2 11 Z M9 21 H15 M7 11 L19 2 M11 11 L22 5");
        new ExpenseIcons(FOOD,"pizza","피자","피자 pizza","M3 21 L9 3 Q18 5 21 15 Z M8 7 Q15 9 17 16 M10 13 H10.3 M8 16 H8.3");
        new ExpenseIcons(FOOD,"burger","햄버거","버거 맥도날드 맥날 롯데리아 맘스터치 kfc",
            "M3 10 C3 1 21 1 21 10 Z M3 14 H21 M3 17 H21 Q21 21 17 21 H7 Q3 21 3 17 Z M10 7 H10.2 M14 7 H14.2");
        new ExpenseIcons(FOOD,"fruit","과일","과일 사과 딸기 바나나 포도 채소 야채",
            "M12 8 C2 2 1 16 8 21 L12 20 L16 21 C23 16 22 2 12 8 Z M12 8 Q11 3 17 2 Q17 6 12 6");
        new ExpenseIcons(FOOD,"cake","디저트","케이크 디저트 간식 과자 초콜릿 도넛 쿠키 마카롱",
            "M3 12 L17 6 Q21 7 21 12 V20 H3 Z M3 12 H21 M3 16 H21 M12 8 V4 M11 3 H13");
        new ExpenseIcons(FOOD,"ice","아이스크림","아이스크림 배스킨 베라 빙수 젤라또",
            "M6 12 L12 22 L18 12 M6 12 C2 12 2 7 6 7 C7 0 17 0 18 7 C22 7 22 12 18 12 Z");
        new ExpenseIcons(TRANSIT,"bus","버스","버스 버스비 고속버스 교통 대중교통 티머니 교통카드",
            "M5 18 Q4 18 4 16 V6 Q4 3 8 3 H16 Q20 3 20 6 V16 Q20 18 19 18 Z M4 7 H20 M4 12 H20 M7 15 H8 M16 15 H17 M7 18 V21 M17 18 V21");
        new ExpenseIcons(TRANSIT,"train","지하철","지하철 전철 기차 ktx srt 코레일 철도 열차",
            "M5 14 V6 Q5 2 12 2 Q19 2 19 6 V14 Q19 17 16 17 H8 Q5 17 5 14 Z M5 6 H19 M5 11 H19 M8 14 H8.3 M16 14 H16.3 M9 17 L5 22 M15 17 L19 22 M7 20 H17");
        new ExpenseIcons(TRANSIT,"car","자동차","택시 카카오t 카카오택시 주유 기름값 주차 렌트 렌터카 자동차 정비 통행료 하이패스 세차",
            "M3 11 L6 5 H18 L21 11 V18 H3 Z M3 11 H21 M6 14 H8 M16 14 H18 M6 18 V20 M18 18 V20");
        new ExpenseIcons(TRANSIT,"bike","자전거","자전거 따릉이 킥보드",
            "M8 16 C8 20 2 20 2 16 C2 12 8 12 8 16 Z M22 16 C22 20 16 20 16 16 C16 12 22 12 22 16 Z M5 16 L9 9 H16 L11 16 H5 M11 16 L8 6 H6 M14 5 H16 L19 16");
        new ExpenseIcons(TRANSIT,"plane","항공","항공 비행기 공항 항공권",
            "M2 13 L10 9 V4 Q12 0 14 4 V9 L22 13 V15 L14 13 V18 L17 20 V22 L12 21 L7 22 V20 L10 18 V13 L2 15 Z");
        new ExpenseIcons(LIFE,"bag","쇼핑","쇼핑 옷 의류 티셔츠 바지 가방 무신사 다이소 쿠팡 백화점 올리브영",
            "M5 7 H19 L21 21 H3 Z M9 9 V6 C9 1 15 1 15 6 V9");
        new ExpenseIcons(LIFE,"cart","장보기","마트 편의점 이마트 장보기 식료품 홈플러스 세븐일레븐 gs25 cu 코스트코 시장",
            "M2 3 H5 L8 16 H19 L22 7 H6 M8 20 H9 M18 20 H19");
        new ExpenseIcons(LIFE,"shirt","상의","셔츠 맨투맨 후드 니트 재킷 자켓 코트",
            "M8 3 Q12 9 16 3 L22 7 L19 12 L17 10 V21 H7 V10 L5 12 L2 7 Z");
        new ExpenseIcons(LIFE,"shoe","신발","신발 운동화 구두 스니커즈",
            "M3 8 H7 Q10 12 12 6 L17 12 L21 14 V19 H3 Z M3 16 H21 M13 11 L15 10");
        new ExpenseIcons(LIFE,"gift","선물","선물 기념일 기프티콘 생일",
            "M3 8 H21 V12 H3 Z M5 12 V21 H19 V12 M12 8 V21 M12 8 C1 8 7 -3 12 8 C17 -3 23 8 12 8");
        new ExpenseIcons(LIFE,"book","책","책 도서 교재 전공 강의 학원 수업 서점 교보 문구 인강 교육 등록금",
            "M2 5 Q7 3 12 6 Q17 3 22 5 V20 Q17 18 12 21 Q7 18 2 20 Z M12 6 V21");
        new ExpenseIcons(LIFE,"ticket","티켓","영화 공연 뮤지컬 콘서트 cgv 메가박스 롯데시네마 연극 티켓",
            "M3 5 H21 V9 C17 9 17 15 21 15 V19 H3 V15 C7 15 7 9 3 9 Z M14 5 V7 M14 11 V13 M14 17 V19");
        new ExpenseIcons(LIFE,"pill","약","약국 약값 감기약 의약품 영양제",
            "M4 13 L13 4 C18 -1 25 6 20 11 L11 20 C6 25 -1 18 4 13 Z M9 8 L16 15");
        new ExpenseIcons(LIFE,"music","음악","음악 음원 멜론 스포티파이 뮤직",
            "M9 18 C9 22 2 22 2 18 C2 14 9 14 9 18 V6 L20 3 V15 C20 19 13 19 13 15 C13 11 20 11 20 15 M9 10 L20 7");
        new ExpenseIcons(LIFE,"play","구독","구독 넷플릭스 유튜브 티빙 디즈니 왓챠 웨이브 ott 정기결제",
            "M4 5 H20 Q22 5 22 7 V17 Q22 19 20 19 H4 Q2 19 2 17 V7 Q2 5 4 5 Z M10 9 L15 12 L10 15 Z");
        new ExpenseIcons(HEALTH,"health","의료","병원 진료 의료 치과 의원 치료 건강 검진",
            "M9 3 H15 V9 H21 V15 H15 V21 H9 V15 H3 V9 H9 Z");
        new ExpenseIcons(HEALTH,"gym","운동","운동 헬스 피트니스 필라테스 요가 크로스핏",
            "M2 10 V14 M5 6 V18 M8 9 V15 M8 12 H16 M16 9 V15 M19 6 V18 M22 10 V14");
        new ExpenseIcons(HEALTH,"ball","스포츠","축구 농구 야구 스포츠 풋살 수영",
            "M12 2 C25 2 25 22 12 22 C-1 22 -1 2 12 2 Z M2 12 H22 M12 2 V22 M5 5 Q12 12 5 19 M19 5 Q12 12 19 19");
        new ExpenseIcons(HEALTH,"glasses","안경","안경 렌즈 안과","M2 12 H10 V15 C10 21 2 21 2 15 Z M14 12 H22 V15 C22 21 14 21 14 15 Z M10 14 Q12 12 14 14 M2 12 L5 5 M22 12 L19 5");
        new ExpenseIcons(HEALTH,"cut","미용","미용실 헤어 이발 염색 커트 네일",
            "M9 6 C9 10 3 10 3 6 C3 2 9 2 9 6 Z M9 18 C9 22 3 22 3 18 C3 14 9 14 9 18 Z M8 8 L21 20 M8 16 L21 4");
        new ExpenseIcons(TRAVEL,"hotel","숙박","숙박 호텔 펜션 리조트 에어비앤비",
            "M3 5 V20 M21 20 V12 Q21 9 18 9 H12 V15 M3 15 H21 M6 10 C6 7 10 7 10 10 C10 13 6 13 6 10");
        new ExpenseIcons(TRAVEL,"case","여행","여행 관광 투어 휴가","M3 7 H21 V21 H3 Z M9 7 V3 H15 V7 M7 7 V21 M17 7 V21");
        new ExpenseIcons(TRAVEL,"camera","사진","사진 카메라 인생네컷 촬영",
            "M2 7 H7 L9 4 H15 L17 7 H22 V20 H2 Z M8 13 C8 7 16 7 16 13 C16 19 8 19 8 13 Z");
        new ExpenseIcons(TRAVEL,"game","게임","게임 스팀 피시방 pc방",
            "M7 6 H17 Q21 6 22 17 Q22 22 16 16 H8 Q2 22 2 17 Q3 6 7 6 Z M6 11 H10 M8 9 V13 M15 12 H15.2 M18 10 H18.2");
        new ExpenseIcons(TRAVEL,"tent","캠핑","캠핑 등산 글램핑","M2 20 L14 3 M10 3 L22 20 H2 M8 20 L12 13 L16 20");
        new ExpenseIcons(BILLS,"house","집","월세 전세 관리비 집세 기숙사","M2 11 L12 3 L22 11 M5 9 V21 H19 V9 M10 21 V14 H14 V21");
        new ExpenseIcons(BILLS,"bolt","전기","전기 전력 공과금 충전비","M14 2 L4 14 H10 L9 22 L20 9 H14 Z");
        new ExpenseIcons(BILLS,"drop","수도","수도세 수도요금 수도비","M12 2 C10 6 4 11 5 15 C6 24 18 24 19 15 C20 11 14 6 12 2 Z M9 15 Q9 17 12 18");
        new ExpenseIcons(BILLS,"phone","휴대폰","통신 핸드폰 휴대폰 폰요금 데이터요금","M8 2 H16 Q19 2 19 5 V19 Q19 22 16 22 H8 Q5 22 5 19 V5 Q5 2 8 2 Z M11 18 H13");
        new ExpenseIcons(BILLS,"wifi","인터넷","인터넷 와이파이 공유기","M2 8 Q12 -1 22 8 M5 12 Q12 5 19 12 M8 16 Q12 12 16 16 M12 20 H12.2");
        new ExpenseIcons(OTHER,"wallet","지갑","지갑 현금 기타","M21 8 H5 Q1 7 4 5 L17 2 V8 M3 7 V19 Q3 21 5 21 H21 V8 M21 12 H15 V17 H21");
        new ExpenseIcons(OTHER,"card","카드","카드값 연회비 신용카드","M2 5 H22 V19 H2 Z M2 10 H22 M6 15 H10");
        new ExpenseIcons(OTHER,"bank","금융","은행 송금 이체 수수료 보험 세금 이자","M2 8 L12 3 L22 8 Z M5 11 V17 M12 11 V17 M19 11 V17 M3 21 H21");
        new ExpenseIcons(OTHER,"parcel","택배","택배 배송 우체국","M3 7 L12 2 L21 7 V17 L12 22 L3 17 Z M3 7 L12 12 L21 7 M12 12 V22 M7 5 L16 9");
        new ExpenseIcons(OTHER,"pet","반려동물","강아지 고양이 반려동물 사료 동물병원","M6 17 Q12 5 18 17 Q21 22 12 20 Q3 22 6 17 Z M4 10 V11 M9 5 V7 M15 5 V7 M20 10 V11");
    }
}
