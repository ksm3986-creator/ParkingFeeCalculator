# 주차요금 계산기 (Android / Kotlin)

## 실행 방법
1. Android Studio 실행 → **Open** → 이 프로젝트 폴더(`ParkingFeeCalculator`) 선택
2. Gradle Sync가 끝날 때까지 대기 (인터넷 연결 필요, 최초 1회)
3. 에뮬레이터 또는 실제 기기 연결 후 ▶ Run 버튼 클릭

- 최소 지원 버전: Android 7.0 (API 24) 이상
- 언어: Kotlin
- 별도 서버/DB 없이 완전히 로컬에서 동작

## Android Studio 없이 APK 만들기 (GitHub Actions 자동 빌드)

이 프로젝트에는 `.github/workflows/build.yml`이 포함되어 있어서,
GitHub에 코드를 올리기만 하면 서버에서 자동으로 apk를 빌드해줍니다.

1. [github.com](https://github.com)에서 새 저장소(Repository)를 만듭니다. (Public/Private 상관없음)
2. 이 폴더 전체를 그 저장소에 업로드합니다.
   - 웹에서 직접: 저장소 페이지 → **Add file → Upload files** → 폴더/파일 전부 드래그 앤 드롭 → Commit
   - 또는 터미널이 있다면:
     ```
     cd ParkingFeeCalculator
     git init
     git add .
     git commit -m "첫 커밋"
     git branch -M main
     git remote add origin <내 저장소 주소>
     git push -u origin main
     ```
3. 저장소 상단 메뉴의 **Actions** 탭 클릭 → "Build APK" 워크플로우가 자동으로 실행됩니다 (몇 분 소요).
4. 실행이 끝나면 (초록색 체크 ✅) 해당 실행 결과 페이지 맨 아래 **Artifacts** 항목에서
   `parking-fee-calculator-apk`를 클릭해 다운로드합니다. (zip 형태로 받아지며, 안에 `app-debug.apk`가 들어있음)
5. 압축을 풀어 나온 `app-debug.apk` 파일을 폰으로 전송(카카오톡, 이메일, USB, 구글 드라이브 등) 후 설치합니다.
   - 폰에서 처음 설치 시 "출처를 알 수 없는 앱 설치 허용"을 눌러줘야 할 수 있습니다.

## 기능
- **요금 설정**: 기본요금 / 기본시간(분) / 추가 단위(분) / 추가요금을 화면에서 직접 조절 가능
  - 계산식: `총요금 = 기본요금 + ceil(max(0, 총주차분 - 기본시간) / 추가단위) * 추가요금`
  - 기본값 예시: 기본요금 1,000원(30분), 이후 10분당 500원
- **타이머 모드**: [입차] 버튼을 누르면 시각 기록 + 실시간 경과시간 표시, [출차] 버튼을 누르면 자동으로 요금 계산
- **직접 입력 모드**: 시작/종료 날짜·시간을 직접 선택해서 요금 계산 (지난 주차 기록 계산 등에 사용)

## 파일 구조
```
app/src/main/java/com/example/parkingfee/MainActivity.kt   ← 전체 로직
app/src/main/res/layout/activity_main.xml                  ← 화면 레이아웃
app/src/main/res/values/                                    ← 색상/문자열/테마
```

## 커스터마이징 팁
- 요율 정책을 코드에 고정하고 싶다면 `MainActivity.kt`의 `calculateAndShowFee()` 함수에서
  EditText 대신 상수값을 사용하도록 바꾸면 됩니다.
- 구간별 차등요금(예: 30분까지 무료, 이후 시간대별 다른 요율)이 필요해지면
  `calculateAndShowFee()` 함수 안의 계산 로직만 확장하면 되고, 화면 구조는 그대로 재사용 가능합니다.
- 앱 아이콘은 기본 아이콘이 적용되어 있습니다. Android Studio의
  **File > New > Image Asset** 메뉴로 원하는 아이콘으로 쉽게 교체할 수 있습니다.
