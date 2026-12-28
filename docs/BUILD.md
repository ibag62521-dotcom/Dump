# 빌드 및 배포

[README로 돌아가기](../README.md)

## 로컬 빌드

- JDK 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- 최소 지원 Android 8.0 (API 26)
- AndroidManifest.xml 패키지: `app.isol.dump`

```bash
export ANDROID_HOME=/path/to/android-sdk
bash build.sh
```

출력: `out/Dump-unsigned.apk`. 이 파일은 정식 설치 파일이 아닙니다. 빌드 스크립트는 한국어 규칙 등의 JVM 테스트와 Android APK 컴파일을 수행합니다. GitHub Actions의 [Android CI](https://github.com/ibag62521-dotcom/Dump/actions/workflows/android.yml)는 에뮬레이터에서 저장 및 설치 동작도 검사합니다.

## 업데이트와 서명 검증

기존 배포판과 동일한 패키지·인증서를 유지하고 매니페스트의 versionCode·versionName을 높인 뒤 기존 배포 키로 서명합니다. 개인 키와 암호는 저장소에 넣지 마세요.

```bash
apksigner verify --verbose --print-certs Dump.apk
sha256sum Dump.apk
```

서명 인증서 SHA-256은 [signing.sha256](../signing.sha256)과, 파일 SHA-256은 해당 릴리스의 Dump.apk.sha256과 일치해야 합니다. [자동 서명·배포 워크플로](../.github/workflows/signed-build.yml)를 main에서 수동 실행하면 빌드, 기존 시크릿을 이용한 격리 서명, 최신 정식판으로부터의 업데이트 검증, 배포 순서로 진행합니다. 키와 암호는 GitHub Actions Secrets에만 보관되며 APK 인증서와 버전, 실제 샘플 기록 보존 검증이 통과해야 릴리스가 게시됩니다.

기존 수동 배포 방식도 남아 있습니다. 이전 `dist/Dump.apk`와 최신 정식 릴리스가 동일한지 먼저 확인한 뒤 서명된 `dist/Dump.apk`를 main에 반영하면 [서명 검증 및 배포 워크플로](../.github/workflows/release.yml)가 패키지·서명·정렬을 검사하고 Android 15 에뮬레이터에서 이전판 위 설치와 샘플 기록 보존을 검증한 후 릴리스를 생성합니다.

## 폰트와 라이선스

20sp 미만의 본문·버튼·날짜와 입력란에는 [Pretendard Variable 1.3.9](https://github.com/orioncactus/pretendard/tree/v1.3.9)를 사용합니다. 빌드 시 지정된 원본 커밋의 글꼴을 가져와 [SIL OFL 1.1](../res/raw/pretendard_license.txt)과 함께 APK에 포함합니다. 폰트와 앱 자체의 라이선스는 별개입니다.
