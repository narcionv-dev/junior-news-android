# 주니어 오늘 신문 — 초경량 Android WebView 앱

아내·아들과 함께 만드는 초등 아침 신문 **주니어 오늘 신문**(<https://narcionv-dev.github.io/junior-news-web/>)을
안드로이드 홈 화면에서 여는 초경량 WebView 앱입니다.

- 앱 이름: 주니어 오늘 신문
- `applicationId`: `dev.narcionv.juniornews`
- 버전: `1.0.0` (versionCode 1)
- `minSdk` 26 / `targetSdk` 35 / `compileSdk` 35
- 권한: `INTERNET`, `ACCESS_NETWORK_STATE` **2개뿐**
- 런처 아이콘: `junior-news-web` 사이트 아이콘(`icons/icon-512.png`)을 mipmap 해상도별로 변환

## 기능

- 시작 시 `https://narcionv-dev.github.io/junior-news-web/` 로드
- 같은 주소(host `narcionv-dev.github.io` + 경로 `/junior-news-web`)만 WebView 안에서 이동
- 그 밖의 `http`/`https` 링크는 기본 브라우저로 열기, `javascript:`·`file:`·`intent:` 등은 차단
- 뒤로가기 버튼으로 WebView 히스토리 이동 (히스토리 없으면 앱 종료)
- 당겨서 새로고침(SwipeRefreshLayout), 상단 로딩 프로그레스 바
- 오프라인·로드 실패 시 한글 안내 화면과 「다시 시도」 버튼
- `onDestroy()`에서 WebView 완전 정리 (`stopLoading` → `about:blank` → `clearHistory` → `removeAllViews` →
  부모에서 제거 → 클라이언트 해제 → `destroy` → 프로퍼티 null). static/companion에 Activity·View·Context 보관 없음.

## 구조

| 경로 | 역할 |
|---|---|
| `app/src/main/java/dev/narcionv/juniornews/MainActivity.kt` | WebView 화면·뒤로가기·새로고침·누수 방지 정리 |
| `app/src/main/java/dev/narcionv/juniornews/UrlPolicy.kt` | 내부/외부/차단 URL 분기 순수 정책 |
| `app/src/test/java/dev/narcionv/juniornews/UrlPolicyTest.kt` | URL 분기 단위 테스트 |
| `.github/workflows/build-apk.yml` | 단위 테스트 → debug APK 빌드 → 산출물 업로드 |

## 빌드

GitHub Actions(`Build APK`)가 push·PR·수동 실행마다 단위 테스트와 `assembleDebug`를 돌리고
`junior-news-debug-apk` 아티팩트(debug 서명 APK, 보관 7일)를 올립니다.
