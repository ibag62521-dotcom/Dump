<div align="center">

# Dump ✦

**떠오르는 생각을 기록하는 순간, 알아서 정리됩니다.**

한국어 한 문장을 일정·할 일·지출·메모로 분류하는 Android 빠른 기록 앱

[![Latest release](https://img.shields.io/github/v/release/ibag62521-dotcom/Dump?style=flat-square&color=2563eb)](https://github.com/ibag62521-dotcom/Dump/releases/latest)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-34a853?style=flat-square)](#다운로드)
[![Android CI](https://github.com/ibag62521-dotcom/Dump/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/ibag62521-dotcom/Dump/actions/workflows/android.yml)

[![최신 APK 다운로드](https://img.shields.io/badge/최신%20APK-다운로드-2563eb?style=for-the-badge&logo=android&logoColor=white)](https://github.com/ibag62521-dotcom/Dump/releases/latest/download/Dump.apk)

**[APK 직접 다운로드](https://github.com/ibag62521-dotcom/Dump/releases/latest/download/Dump.apk)** · [릴리스](https://github.com/ibag62521-dotcom/Dump/releases) · [사용 안내](docs/USAGE.md) · [변경 이력](CHANGELOG.md) · [문제 제보](https://github.com/ibag62521-dotcom/Dump/issues)

</div>

<p align="center">
  <img src="docs/screenshots/dump-1.9.2-home.png" alt="Dump 1.9.2 홈 기록 다중 선택 화면" width="300">
  <img src="docs/screenshots/dump-1.9.2-calendar.png" alt="Dump 1.9.2 다크 모드 캘린더 화면" width="300">
  <br>
  <sub>v1.9.2 Android 15 가상 기기 테스트 화면 · 예시 데이터</sub>
</p>

## 어떤 앱인가요?

기록할 때마다 앱을 바꾸거나 분류를 미리 고민하지 않아도 됩니다. 생각나는 대로 쓰고, Dump가 제안하는 기록을 확인한 뒤 저장하세요. 분류는 외부 AI API가 아닌 기기 내 한국어 규칙으로 처리합니다.

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| 빠른 기록 | 텍스트 입력, 다른 앱에서 텍스트 공유, 선택적 음성 입력, 묶음 기록 더 보기 |
| 인박스 | 날짜별·카테고리별 보기, 묶음 접기, 지출 분류별 합계, 최근 기록 강조 |
| 여러 기록 관리 | 다중 선택, 한꺼번에 편집·보관·삭제, 실행 취소 |
| 지출 아이콘 | 제목에 따른 자동 추천, 7개 그룹의 아이콘 45종 직접 선택 |
| 지출 모아보기 | 오늘·이번 주·이번 달·전체 합계, 날짜별 지출 내역 |
| 자동 분류 | 일정·할 일·지출·메모를 구분하고 날짜·시간·금액 추출 |
| 여러 기록 | 한 문장을 여러 기록으로 나누어 저장 전 각각 확인 |
| 한눈에 보기 | 오늘 기록, 인박스, 검색, 보관함, 캘린더 |
| 알림 | 휠로 시간·미리 알림·다시 알림 선택, 직접 입력, 반복 주기, 팝업·전체 화면 알림, 전용 알림음·음량 |
| 홈 화면 위젯 | 빠른 기록, 글과 음성, 다음 일정, 할 일, 오늘 지출, 오늘 일정, 크기·글자 배치가 조절되는 월간 달력 |
| 캘린더 연동 | 사용자가 선택한 Android 캘린더로 일정 전송 및 선택적 양방향 동기화 |
| 나만의 화면 | 8종 색상 테마, 라이트·다크·기기 설정 모드, 부드러운 전환 |

## 입력하면 이렇게 정리됩니다

| 입력 | 저장 결과 |
| --- | --- |
| 내일 오후 3시 팀플 회의 | 일정 · 팀플 회의 · 내일 15:00 |
| 일본어 단어 복습 | 할 일 · 일본어 단어 복습 |
| 오늘 커피 4500원짜리 먹었어 | 지출 · 커피 · 4,500원 |
| 택시비 1만 2천500원 결제했어 | 지출 · 택시비 · 12,500원 |
| 다음 주 화요일 오전 열한시에 수업 있어 | 일정 · 수업 · 다음 주 화요일 11:00 |
| 메모: 여행 아이디어 | 메모 · 여행 아이디어 |

**v1.7.2 이상:** `나 강아지 보러가야해` → `강아지 보러 가기`, `내일 오후 3시까지 과제 제출해야 해` → `과제 제출` (날짜와 시간은 별도 보존). [1.7.2 정식 릴리스](https://github.com/ibag62521-dotcom/Dump/releases/tag/v1.7.2)부터 사용할 수 있습니다.

서로 다른 기록이 섞여 있거나 시각 두 개가 있으면 분리 저장을 제안할 수 있습니다. 오전·오후가 불명확할 때는 확인을 요청합니다. 규칙이 모든 표현을 완벽하게 분류하는 것은 아니므로 저장 전 제목과 분류를 확인하세요.

## 다운로드

**[v1.9.2](https://github.com/ibag62521-dotcom/Dump/releases/tag/v1.9.2)**에서는 홈 기록 간격, 날짜 헤더와 앱 글꼴을 정돈했습니다. 원래 강조된 제목과 금액의 굵기는 유지합니다. Android 15 가상 기기에서 동일 서명 1.9.1 → 1.9.2 업데이트와 기존 기록 보존을 확인했습니다.

- **[최신 정식 APK 다운로드](https://github.com/ibag62521-dotcom/Dump/releases/latest/download/Dump.apk)** — Android 8.0(API 26) 이상
- [버전별 배포 내역](https://github.com/ibag62521-dotcom/Dump/releases)
- [최신 APK SHA-256](https://github.com/ibag62521-dotcom/Dump/releases/latest/download/Dump.apk.sha256) · [공개 서명 인증서 지문](signing.sha256)

처음 설치할 때는 Android의 설치 확인을 따르세요. 이미 Dump를 사용 중이라면 같은 서명으로 배포된 APK를 열고 **업데이트**를 선택하세요. 앱을 삭제하거나 데이터를 지우면 내부 기록이 사라집니다.

파일 무결성은 릴리스의 체크섬과 대조할 수 있습니다. 개발 소스나 CI의 서명되지 않은 테스트 APK는 정식 설치 파일이 아닙니다.

## 개인정보와 권한

- 앱 자체에는 인터넷 권한이 없으며, 한국어 분류와 기록 저장은 기기에서 이루어집니다.
- 음성 입력을 선택하면 설치된 음성 인식 서비스가 실행되며 해당 서비스의 정책에 따라 네트워크를 사용할 수 있습니다.
- 알림·정확한 알람 권한은 일정 알림에 사용합니다. 전체 화면 알림은 직접 선택하고 필요한 특수 접근 권한을 허용한 경우에만 요청합니다. 미허용 시 팝업으로 표시됩니다. 캘린더 권한은 연동을 선택한 경우에만 필요합니다.
- 선택한 캘린더의 계정이 클라우드와 동기화되거나 공유 캘린더인 경우 연결된 일정이 외부에 보일 수 있습니다. 양방향 연동 및 삭제의 동작은 [사용 안내](docs/USAGE.md)를 확인하세요.
- 앱의 표준 Android 백업은 비활성화되어 있습니다. 앱 삭제·데이터 초기화 전 기록 손실에 유의하세요.

## 개발 및 문서

- [사용 안내](docs/USAGE.md): 빠른 기록, 캘린더, 위젯, 알림
- [변경 이력](CHANGELOG.md): 출시 기록 및 개발 중 변경사항
- [빌드 및 서명 안내](docs/BUILD.md): 로컬 빌드, 검증, 배포
- [문제 제보](https://github.com/ibag62521-dotcom/Dump/issues): 재현 방법, Android 버전, Dump 버전을 첨부해주세요. 개인정보나 실제 기록은 포함하지 마세요.

