# KRRI 드론 운용 앱 — 인수인계 README

> **한국철도기술연구원 (KRRI)** 드론 운용 시스템
> DJI Mobile SDK V5 기반 Android 앱 커스터마이징 프로젝트
> 최종 업데이트: 2026-03-27 / MSDK 버전: 5.17.0

---

## 목차

1. [프로젝트 개요](#1-프로젝트-개요)
2. [현재까지 구현된 기능](#2-현재까지-구현된-기능)
3. [현재 미완성 및 추가 검증 필요 항목](#3-현재-미완성-및-추가-검증-필요-항목)
4. [구현 의도 및 설계 방향](#4-구현-의도-및-설계-방향)
5. [전체 프로젝트 구조](#5-전체-프로젝트-구조)
6. [핵심 파일 상세 설명](#6-핵심-파일-상세-설명)
7. [리소스 구조 설명](#7-리소스-구조-설명)
8. [화면 흐름 및 사용자 흐름](#8-화면-흐름-및-사용자-흐름)
9. [의존성 및 SDK 설정 구조](#9-의존성-및-sdk-설정-구조)
10. [빌드 및 실행 방법](#10-빌드-및-실행-방법)
11. [테스트 상태 정리](#11-테스트-상태-정리)
12. [Known Issues / TODO / Next Steps](#12-known-issues--todo--next-steps)
13. [인수인계 메모](#13-인수인계-메모)

---

## 1. 프로젝트 개요

### 이 앱이 무엇인가

이 프로젝트는 **DJI Mobile SDK V5 공식 샘플 앱**(`Mobile-SDK-Android-V5`)을 기반으로,
**한국철도기술연구원(KRRI)** 내부 드론 운용 목적에 맞게 커스터마이징하고 있는 Android 앱이다.

DJI 공식 샘플 앱은 SDK의 거의 모든 기능을 테스트하기 위한 개발자용 다목적 앱이다.
이 프로젝트는 그 샘플을 기반으로:

- 개발자용 화면/메뉴를 제거하고 실사용형 UX로 전환하는 중
- KRRI 브랜딩(로고, 앱 이름, 런치 화면)을 적용
- FPV 비행 화면을 DJI Fly 앱에 가깝게 단순화
- RTMP 영상 송출 기능을 FPV 오버레이 패널 방식으로 통합
- 웨이포인트 미션 계획/실행 기능을 별도 화면으로 통합

### 현재 커스터마이징 상태

| 영역 | 상태 |
|---|---|
| KRRI 브랜딩 (런치 화면, 로고, 앱 이름) | ✅ 완료 |
| 앱 진입 흐름 (Launch → FPV) | ✅ 완료 |
| FPV 화면 UI 간소화 | ✅ 진행 중 (기본 정리 완료, 세부 정제 필요) |
| Google Maps 미니맵 | ✅ 정상 동작 확인 |
| RTMP 송출 패널 | ✅ 정상 동작 확인 |
| 웨이포인트 진입 UI 및 흐름 | ⚠️ 부분 구현 (실제 비행 실행 검증 미완료) |
| 개발자용 샘플 화면 정리 | ⚠️ 진행 중 (아직 샘플 코드 잔존) |

### KRRI 브랜딩 반영 내용

- 앱 이름: `KRRI Aircraft` (`strings.xml` → `app_name_aircraft`)
- 부제목: `한국철도기술연구원 드론 운용 시스템`
- 런치 화면: KRRI 로고(`ic_krri_logo.png`) + 초기화 상태 메시지
- 앱 아이콘: `ic_main.png` (mipmap)
- 테마: `KRRILaunchTheme` (흰 배경, 전체화면)

---

## 2. 현재까지 구현된 기능

### 2-1. KRRI 런치 화면

- **담당 클래스**: `KRRILaunchActivity.kt`
- **레이아웃**: `activity_krri_launch.xml`
- **동작**:
  1. 앱 실행 시 KRRI 로고와 상태 메시지("SDK 초기화 중...")를 표시
  2. `MSDKManagerVM`을 통해 SDK 등록 상태를 LiveData로 관찰
  3. 등록 성공 후 5초 대기(`handler.postDelayed`) 후 FPV 화면(`DefaultLayoutActivity`)으로 이동
  4. 등록 실패 시 에러 메시지를 화면에 표시하고 대기
- **실제 UX**: 앱 시작 → 흰 배경 + 로고 + "SDK 초기화 중..." → (성공 시) "연결 완료. 비행 화면으로 이동합니다." → FPV 화면
- **주의사항**:
  - `isNavigated` 플래그로 중복 이동을 방지함
  - `isTaskRoot` 체크로 런처에서 재진입 시 중복 실행을 방지함
  - SDK 등록 성공 시 `UxSharedPreferencesUtil`, `GlobalPreferencesManager`, `GeoidManager` 초기화를 이 Activity에서 수행함 (원래 `DJIAircraftMainActivity.prepareUxActivity()`에서 하던 작업)

### 2-2. FPV 비행 화면

- **담당 클래스**: `DefaultLayoutActivity.java` (uxsdk 모듈)
- **레이아웃**: `uxsdk_activity_default_layout.xml`
- **동작**: DJI UXSDK가 제공하는 완전한 FPV 비행 UI. 다음 위젯이 포함됨:
  - `FPVWidget` (주 카메라 영상)
  - `FPVWidget` (보조 카메라 — 소형, 탭 시 주/보조 전환)
  - `TakeOffWidget` (이륙/착륙 버튼)
  - `MapWidget` (우하단 Google Maps 미니맵)
  - `TopBarPanelWidget` (상단 바: GPS, 신호, 배터리 등)
  - `SystemStatusListPanelWidget` (경고 패널)
  - `SimulatorControlWidget` (시뮬레이터 제어)
  - 웨이포인트 버튼 (`btn_waypoint_planning`)
  - RTMP 토글 버튼 (`btn_rtmp_toggle`) + RTMP 패널 (`card_rtmp_panel`)
- **수정된 내용**:
  - 카메라 명칭 레이블(`DJI_MINI_4_PRO`, `LEFT_OR_MAIN`, `VISION_ASSIST`) 숨김 처리
  - `TakeOffWidget` 위치를 TopBar 바로 아래로 고정 (이전 `vertical_bias` 방식에서 `top_toBottomOf` 방식으로 변경)
  - RTMP 패널을 기본 숨김 처리하고 토글 버튼으로 열고 닫는 방식으로 전환

### 2-3. Google Maps 미니맵

- **담당 위젯**: `MapWidget` (id: `widget_map`, uxsdk 모듈)
- **초기화 위치**: `DefaultLayoutActivity.java` → `onCreate()` 내 `mapWidget.initGoogleMap(...)` 호출
- **상태**: ✅ 정상 동작 확인
- **API Key**: `gradle.properties`의 `GMAP_API_KEY` → `AndroidManifest.xml`의 `com.google.android.geo.API_KEY` placeholder로 주입
- **주의**:
  - 이전에는 `initMapLibreMap()`을 사용하고 있었으나, `MAPLIBRE_TOKEN`이 플레이스홀더 상태여서 흰 박스로 표시되는 문제가 있었음
  - `initGoogleMap()`으로 변경하여 해결함
  - `mapWidget.onCreate()`, `onResume()`, `onPause()`, `onDestroy()`를 Activity 생명주기에 맞게 호출해야 함 (현재 정상 구현됨)

### 2-4. RTMP 송출 패널

- **담당 클래스**: `DefaultLayoutActivity.java` (uxsdk 모듈)
- **레이아웃**: `uxsdk_activity_default_layout.xml` 내 `card_rtmp_panel` CardView
- **상태**: ✅ 정상 동작 확인
- **UX 흐름**:
  1. FPV 화면 좌측 하단의 `[RTMP]` 토글 버튼 탭 → RTMP 패널 표시
  2. URL 입력란에 `rtmp://서버주소:1935/live/스트림키` 형식으로 입력
  3. `[Start]` 버튼 탭 → `setLiveStreamSettings` → `setCameraIndex` → `startStream` 순서로 실행
  4. 상태 텍스트가 `Connecting...` → `Streaming ✓` 로 전환
  5. `[✕]` 닫기 버튼 또는 `[Stop]` 버튼으로 종료
- **RTMP URL 형식**:
  - 일반적: `rtmp://호스트:1935/앱이름/스트림키`
  - 예시: `rtmp://krri-drone.ddns.net:1935/live/drone01`
  - `live` 부분은 서버의 application 이름, `drone01`은 스트림 키
- **진단 로그 태그**: `DefaultLayoutActivity`, 접두사 `[RTMP]`
- **관련 API**:
  - `ILiveStreamManager` (MediaDataCenter.getInstance().getLiveStreamManager())
  - `LiveStreamSettings.Builder` + `RtmpSettings.Builder`
  - `LiveStreamStatusListener` (`onLiveStreamStatusUpdate`, `onError`)
  - `LiveStreamStatus.toString()`에 fps, bitrate, resolution 전체 포함됨 (Kotlin data class)

### 2-5. 웨이포인트 진입 UI 및 흐름

- **담당 클래스**: `WaypointPlanningActivity.kt`, `WayPointV3Fragment.kt`
- **레이아웃**: `activity_waypoint_planning.xml`, `frag_waypointv3_page.xml`
- **상태**: ⚠️ UI/흐름 구현 완료, 실제 비행 실행 검증 미완료
- **진입 방법**: FPV 화면 좌측의 `[WP]` 버튼 탭 → `WaypointPlanningActivity` 시작
- **현재 구현된 기능**:
  - KMZ 파일 가져오기 (`btn_mission_upload` — "업로드" 버튼)
  - 지도 위에 웨이포인트 핀 표시
  - 웨이라인 선택 (`btn_wayline_select` — "웨이라인 선택")
  - 미션 업로드 (`btn_mission_upload`)
  - 미션 시작/일시정지/재개/중지 버튼 (한국어 레이블 적용됨)
  - 비행 상태 텍스트 (고도, 이동 거리, 속도 — 한국어)
  - 지도는 MapLibre 사용 (웨이포인트 화면 내 지도는 별도 — `WayPointV3Fragment` 내 `MapWidget.initMapLibreMap()` 사용)
- **UI 정리 내용** (기존 샘플 대비 변경사항):
  - 디버그/개발자용 버튼 11개 `visibility="gone"` 처리 (`btn_mission_query`, `resumeType`, 등)
  - 버튼 레이블 한국어 적용 (`strings.xml` 수정)
  - "please open simulator" 토스트 → "GPS 신호 없음 - 실외 환경에서..." 로 변경
  - 상태 텍스트 초기값 한국어 변경

---

## 3. 현재 미완성 및 추가 검증 필요 항목

### 3-1. 웨이포인트 실제 비행 실행 검증

| 항목 | 내용 |
|---|---|
| **현재 상태** | UI 흐름과 버튼 동작 구현 완료. 실제 드론 연결 + KMZ 업로드 + 비행 실행은 미검증 |
| **왜 미완성** | 실외 드론 테스트 환경에서 검증 미수행 |
| **해결 방향** | 실제 기체 연결 후 KMZ 파일 업로드 → 미션 실행 흐름 단계별 검증 필요 |
| **확인 파일** | `WayPointV3Fragment.kt`, `WayPointV3VM.kt`, `frag_waypointv3_page.xml` |

### 3-2. 웨이포인트 지도 (MapLibre 토큰 미설정)

- 웨이포인트 화면의 지도는 `MapWidget.initMapLibreMap()`을 사용하고 있음
- `gradle.properties`의 `MAPLIBRE_TOKEN` 값이 현재 `ENTER YOUR MapLibre TOKEN` 플레이스홀더 상태
- **결과**: 웨이포인트 화면 내 지도가 흰 박스로 표시될 수 있음
- **해결 방법 옵션 1**: MapLibre 토큰 발급 후 `gradle.properties`에 입력
- **해결 방법 옵션 2**: `WayPointV3Fragment.kt` 내 `initMapLibreMap` 호출을 `initGoogleMap`으로 전환 (단, 웨이포인트 지도에서 Google Maps 사용 가능 여부 확인 필요)
- **확인 위치**: `WayPointV3Fragment.kt` 약 731번째 줄 (map 초기화 부분)

### 3-3. WaypointPlanningActivity.onBackPressed() 가드 미구현

- 현재 `WaypointPlanningActivity.kt`의 `onBackPressed()`에 미션 실행 중 뒤로가기 방어 로직이 없음
- 미션 실행 중 뒤로가기 시 다이얼로그("미션이 실행 중입니다. 종료할까요?")가 표시되어야 하지만 미구현
- 파일: `WaypointPlanningActivity.kt` → `onBackPressed()` 메서드 (TODO 주석 존재)

### 3-4. DJI Fly 수준의 FPV UI 정제 미완료

- FPV 화면의 기본 정리(카메라 레이블 숨김, TakeOff 버튼 위치 조정, RTMP 패널화)는 완료됨
- 그러나 DJI Fly 수준의 세밀한 UI 정제(불필요한 위젯 추가 정리, 레이아웃 최적화)는 진행 중
- 관련 파일: `uxsdk_activity_default_layout.xml`

### 3-5. DJIAircraftMainActivity 및 개발자 홈 화면 잔존

- `DJIAircraftMainActivity.kt`는 현재 Manifest에서 `exported="false"`, Launcher 제외 상태이므로 사용자에게 노출되지 않음
- 그러나 코드 내에 여전히 존재하며, `DJIMainActivity`(uxsdk 모듈)를 상속함
- 추후 완전히 정리하거나, 개발자 디버그 모드 진입점으로 유지할지 결정 필요

### 3-6. 샘플 Fragment 및 샘플 화면 코드 잔존

- `pages/` 폴더에 약 54개의 Fragment가 있으며, 대부분은 DJI 원본 샘플 Fragment
- 현재 KRRI 앱에서 직접 진입할 수 없으나, 코드로는 남아 있음
- 추후 불필요한 Fragment/ViewModel 정리 필요
- 상세 내용은 [샘플 코드 성격이 남아 있는 부분](#샘플-코드-성격이-남아-있는-부분) 섹션 참고

---

## 4. 구현 의도 및 설계 방향

### FPV 중심 UX

DJI 공식 Fly 앱처럼 **비행 화면이 곧 메인 화면**이 되는 구조를 지향한다.
원본 샘플 앱의 "개발자 홈(DJI Aircraft MainPage)" → 기능 목록 → 각 기능 화면 구조를 해체하고,
`KRRILaunchActivity` → `DefaultLayoutActivity(FPV)` 로 직진하는 단순한 진입 흐름을 설계했다.

### RTMP 오버레이 패널 방식

RTMP 설정 패널을 별도 화면으로 분리하지 않고, FPV 화면 위에 토글 가능한 오버레이 패널로 구성했다.
이는 조종 흐름을 방해하지 않으면서 스트리밍 제어를 가능하게 하는 UX 방향이다.
패널은 평소 숨겨져 있으며, `[RTMP]` 버튼으로만 열린다.

### 웨이포인트는 별도 Activity로 분리

웨이포인트 미션은 별도의 `WaypointPlanningActivity`로 분리하여,
FPV 화면과 분리된 전용 공간에서 미션을 계획하고 실행하는 구조를 채택했다.
`WayPointV3Fragment`는 `activityViewModels()`로 ViewModel을 공유하므로, 이 Activity가 ViewModel 스코프 오너가 된다.
향후 DJI Fly처럼 FPV 오버레이 위에서 웨이포인트를 다루는 방향으로 발전할 수 있으나, 현재는 별도 화면 방식이다.

### 샘플 코드 기반 점진적 커스터마이징

전체 샘플을 한 번에 리팩토링하지 않고, 실제로 필요한 기능부터 순서대로 정제하는 전략을 취하고 있다.
따라서 코드베이스 일부는 여전히 DJI 원본 샘플 스타일이며, 이것은 의도된 상태다.

---

## 5. 전체 프로젝트 구조

### 루트 디렉터리 구조

```
Mobile-SDK-Android-V5/
└── SampleCode-V5/
    ├── android-sdk-v5-as/          # Gradle 루트 프로젝트 (IDE에서 이 폴더를 Open)
    │   ├── build.gradle            # 루트 빌드 스크립트
    │   ├── settings.gradle         # :sample, :uxsdk 두 모듈 등록
    │   ├── gradle.properties       # API Key, SDK 버전, Gradle 튜닝 설정
    │   ├── dependencies.gradle     # 전체 의존성 버전 중앙 관리
    │   └── local.properties        # SDK 경로 (git 제외)
    │
    ├── android-sdk-v5-sample/      # 실행 앱 모듈 (:sample)
    │   ├── build.gradle
    │   └── src/main/
    │       ├── AndroidManifest.xml
    │       ├── java/dji/sampleV5/aircraft/
    │       │   ├── KRRILaunchActivity.kt       ← 앱 진입점
    │       │   ├── DJIAircraftApplication.kt   ← Application 클래스
    │       │   ├── DJIAircraftMainActivity.kt  ← 개발자용 (비활성)
    │       │   ├── WaypointPlanningActivity.kt ← 웨이포인트 화면
    │       │   ├── UsbAttachActivity.java      ← USB 연결 처리
    │       │   ├── AircraftTestingToolsActivity.kt
    │       │   ├── data/                       ← 데이터 모델, 어댑터
    │       │   ├── keyvalue/                   ← SDK Key/Value 테스트
    │       │   ├── models/                     ← ViewModel 40+개
    │       │   ├── pages/                      ← Fragment 54+개
    │       │   ├── util/                       ← 유틸리티 클래스
    │       │   ├── utils/                      ← KMZ, WPML, 비디오 유틸
    │       │   ├── views/                      ← 커스텀 뷰
    │       │   └── virtualstick/               ← 가상 스틱 입력
    │       └── res/
    │           ├── layout/         ← 116개 XML
    │           ├── drawable/       ← 48개 이미지/벡터
    │           ├── mipmap-*/       ← 앱 아이콘 (5단계 DPI)
    │           ├── values/         ← strings, styles, colors, dimens
    │           └── xml/            ← 파일 프로바이더, USB 필터 등
    │
    └── android-sdk-v5-uxsdk/       # UI/UX SDK 라이브러리 모듈 (:uxsdk)
        └── src/main/
            ├── java/dji/v5/ux/
            │   ├── sample/showcase/defaultlayout/
            │   │   └── DefaultLayoutActivity.java  ← FPV 메인 화면 (핵심)
            │   ├── map/                            ← MapWidget
            │   ├── flight/takeoff/                 ← TakeOffWidget
            │   ├── core/                           ← 핵심 UX 프레임워크
            │   └── ...
            └── res/layout/
                └── uxsdk_activity_default_layout.xml  ← FPV 화면 레이아웃 (핵심)
```

### 모듈 관계

```
:sample (앱) ──depends on──► :uxsdk (라이브러리)
                └──depends on──► DJI MSDK V5 AAR (외부 라이브러리)
                                 - dji-sdk-v5-aircraft:5.17.0
                                 - dji-sdk-v5-aircraft-provided:5.17.0
                                 - dji-sdk-v5-networkImp:5.17.0
                                 - wpmzsdk:1.0.4.0
```

**중요**: IDE는 반드시 `android-sdk-v5-as/` 폴더를 Open해야 한다.
`android-sdk-v5-sample/`이나 `android-sdk-v5-uxsdk/`를 직접 열면 빌드되지 않는다.

---

## 6. 핵심 파일 상세 설명

### 6-1. Application / 진입점

#### `KRRILaunchActivity.kt`
- **위치**: `android-sdk-v5-sample/src/main/java/dji/sampleV5/aircraft/`
- **역할**: 앱의 실제 런처 Activity. KRRI 로고와 SDK 초기화 상태를 표시하고, 등록 성공 시 FPV 화면으로 이동한다.
- **핵심 로직**:
  - `MSDKManagerVM.lvRegisterState` LiveData 관찰 → 성공 시 5초 후 `DefaultLayoutActivity` 시작
  - `navigateToFpv()` 내에서 UX SDK 초기화 3종 수행 (`UxSharedPreferencesUtil`, `GlobalPreferencesManager`, `GeoidManager`)
  - `isNavigated` 플래그로 중복 이동 방지
- **수정 시 주의**: 5초 딜레이는 SDK 내부 안정화를 위한 것. 임의로 줄이면 맵, RTK 등 일부 기능 초기화가 실패할 수 있음
- **관련 파일**: `activity_krri_launch.xml`, `MSDKManagerVM.kt`, `strings.xml`

#### `DJIAircraftApplication.kt`
- **위치**: `android-sdk-v5-sample/src/main/java/dji/sampleV5/aircraft/`
- **역할**: Android `Application` 클래스. DJI SDK V5는 Application 레벨에서 자동 초기화된다 (`DJIApplication` 상속 구조).
- **핵심**: `attachBaseContext`에서 `com.cySdkyc.clx.Helper.install(this)` 호출 — 이 줄이 없으면 SDK 기능 일부가 동작하지 않을 수 있음. DJI 샘플에서 그대로 유지된 코드.
- **수정 시 주의**: `DJIApplication`(uxsdk 모듈 상속 구조)을 통해 SDK 초기화가 이루어지므로, 이 Application 클래스 자체는 최소한으로 유지해야 함

#### `DJIAircraftMainActivity.kt`
- **위치**: `android-sdk-v5-sample/src/main/java/dji/sampleV5/aircraft/`
- **역할**: 원본 샘플의 개발자 홈 화면. 현재는 Manifest에서 `exported="false"`, Launcher에서 제외된 상태로 보존만 됨.
- **현재 상태**: 앱 실행 흐름에서 사용되지 않음. 개발자가 직접 Intent로 호출해야 진입 가능.
- **포함 내용**: `prepareUxActivity()`에서 `DefaultLayoutActivity`, `WidgetsActivity`, `AircraftTestingToolsActivity` 등록
- **수정 시 주의**: 이 클래스를 삭제하면 `uxsdk` 모듈의 일부 Activity 참조 체계가 달라질 수 있으므로 현재는 보존 권장

---

### 6-2. FPV 화면 핵심 파일

#### `DefaultLayoutActivity.java`
- **위치**: `android-sdk-v5-uxsdk/src/main/java/dji/v5/ux/sample/showcase/defaultlayout/`
- **역할**: 실제 FPV 비행 화면의 Activity. 모든 위젯 초기화, 카메라 소스 관리, RTMP 패널 로직, 지도 초기화를 담당한다.
- **주요 메서드**:
  - `onCreate()`: 위젯 바인딩, 지도 초기화(`initGoogleMap`), RTMP 패널 초기화(`initRtmpPanel()`)
  - `initClickListener()`: 웨이포인트 버튼, 설정 버튼, 시뮬레이터 버튼 클릭 핸들러
  - `initRtmpPanel()`: RTMP 토글, URL 입력, 시작/정지 버튼, 상태 리스너 전체 구성
  - `updateFPVWidgetSource()`: 카메라 목록 변경 시 주/보조 FPV 위젯 소스 업데이트
  - `onCameraSourceUpdated()`: 카메라 소스 변경 시 관련 위젯 가시성/소스 일괄 갱신
- **RTMP 진단 로그**: Logcat 태그 `DefaultLayoutActivity`, 접두사 `[RTMP]`
- **수정 시 주의**:
  - `:uxsdk` 모듈에 위치하므로 수정 후 `:uxsdk` 모듈 재빌드 필요
  - `mapWidget.initGoogleMap()` 이후 반드시 `mapWidget.onCreate(savedInstanceState)` 호출 필요
  - RTMP `LiveStreamStatusListener`는 `onDestroy()`에서 반드시 제거 (`removeLiveStreamStatusListener`)

#### `uxsdk_activity_default_layout.xml`
- **위치**: `android-sdk-v5-uxsdk/src/main/res/layout/`
- **역할**: FPV 화면의 전체 레이아웃. 약 22.9KB의 대형 ConstraintLayout XML.
- **주요 뷰 ID 정리**:

| ID | 위젯/뷰 | 설명 |
|---|---|---|
| `widget_primary_fpv` | FPVWidget | 주 카메라 영상 (전체화면) |
| `widget_secondary_fpv` | FPVWidget | 보조 카메라 (우상단 소형) |
| `widget_take_off` | TakeOffWidget | 이륙/착륙 버튼 |
| `widget_map` | MapWidget | 우하단 미니맵 (150×100dp) |
| `panel_top_bar` | TopBarPanelWidget | 상단 정보 바 |
| `btn_waypoint_planning` | Button | 웨이포인트 화면 진입 |
| `btn_rtmp_toggle` | Button | RTMP 패널 토글 |
| `card_rtmp_panel` | CardView | RTMP 설정 패널 (기본 gone) |
| `btn_rtmp_close` | Button | RTMP 패널 닫기 |
| `et_rtmp_url` | EditText | RTMP URL 입력 |
| `btn_rtmp_start` | Button | 스트림 시작 |
| `btn_rtmp_stop` | Button | 스트림 정지 |
| `tv_rtmp_status` | TextView | 스트림 상태 표시 |
| `tv_rtmp_info` | TextView | 상세 진단 정보 |

- **수정 시 주의**: ConstraintLayout에서 `visibility="gone"` 처리된 뷰를 앵커로 사용하면 의존 뷰가 중앙으로 붕괴함. 현재 `TakeOffWidget`은 `top_toBottomOf="@id/panel_top_bar"`로 설정되어 있음

---

### 6-3. 웨이포인트 관련 파일

#### `WaypointPlanningActivity.kt`
- **위치**: `android-sdk-v5-sample/src/main/java/dji/sampleV5/aircraft/`
- **역할**: 웨이포인트 화면의 Activity 컨테이너. `WayPointV3Fragment`를 호스팅하고 ViewModel 스코프를 제공한다.
- **핵심**: `supportFragmentManager.commit { replace(..., WayPointV3Fragment()) }` — Fragment를 단순 컨테이너로 감싸는 최소 구조
- **TODO**: `onBackPressed()`에 미션 실행 중 종료 방어 로직 미구현 (주석으로 Phase 2 TODO 존재)
- **관련 파일**: `activity_waypoint_planning.xml`, `WayPointV3Fragment.kt`

#### `WayPointV3Fragment.kt`
- **위치**: `android-sdk-v5-sample/src/main/java/dji/sampleV5/aircraft/pages/`
- **역할**: 웨이포인트 미션의 핵심 로직 Fragment. KMZ 파일 처리, 지도 마커 표시, 미션 업로드/실행/제어 전반을 담당한다.
- **핵심 의존성**:
  - `WayPointV3VM` (activityViewModels): 미션 실행 상태 관리
  - `WaypointMissionManager`: DJI MSDK V5 웨이포인트 실행 API
  - `WPMZManager`, `WPMZParserManager`: KMZ/WPMZ 파일 파싱
  - `MapWidget` + MapLibre: 지도 표시 및 웨이포인트 마커
  - `FragWaypointv3PageBinding`: DataBinding으로 뷰 접근
- **주요 메서드 (샘플 원형 그대로)**:
  - `observeAircraftLocation()`: GPS 유효성 확인. 무효 시 토스트 (수정: "GPS 신호 없음...")
  - `observeBtnResume()`: 재개 버튼 클릭 처리
  - `initMapView()`: MapLibre 지도 초기화 (MAPLIBRE_TOKEN 필요)
  - `updateWaypointMarkers()`: 지도 위 웨이포인트 핀 갱신
- **수정된 내용 (KRRI 커스터마이징)**:
  - 디버그 버튼 `gone` 처리
  - 버튼 레이블 한국어 적용
  - GPS 경고 토스트 한국어 변경
  - 상태 텍스트 포맷 한국어 (`"고도: %.2f m"`, `"이동 거리: %.2f m"`, `"속도: %.2f m/s"`)

#### `WayPointV3VM.kt`
- **위치**: `android-sdk-v5-sample/src/main/java/dji/sampleV5/aircraft/models/`
- **역할**: 웨이포인트 미션의 ViewModel. `WaypointMissionManager` API를 래핑하여 미션 업로드, 시작, 정지, 상태 관찰을 제공한다.
- **수정 시 주의**: 이 VM은 `activityViewModels()`로 공유되므로, `WaypointPlanningActivity`가 살아있는 동안 인스턴스가 유지됨

#### `frag_waypointv3_page.xml`
- **위치**: `android-sdk-v5-sample/src/main/res/layout/`
- **역할**: 웨이포인트 화면의 전체 레이아웃. 좌측 버튼 열 + 지도 + 상태 텍스트로 구성.
- **구조 변경 내용**:
  - 디버그 버튼 11개 `visibility="gone"`
  - `btn_mission_stop`의 top 앵커를 `btn_breakpoint_resume` → `btn_mission_resume`로 재지정 (gone 앵커 문제 해결)
  - `wayline_aircraft_height`의 top 앵커를 `waypint_action_state_tv` → `wayline_execute_state_tv`로 재지정

#### `activity_waypoint_planning.xml`
- **위치**: `android-sdk-v5-sample/src/main/res/layout/`
- **역할**: `WaypointPlanningActivity`의 레이아웃. `FrameLayout` 하나에 id `waypoint_fragment_container`만 있는 최소 구조. 실제 UI는 Fragment가 담당.

---

### 6-4. 설정 및 빌드 관련 파일

#### `gradle.properties` (android-sdk-v5-as/)
- **역할**: API Key, SDK 버전, Gradle 성능 설정의 중앙 관리 파일
- **주요 항목**:

```properties
# SDK 버전
ANDROID_MIN_SDK_VERSION=24
ANDROID_TARGET_SDK_VERSION=35
ANDROID_COMPILE_SDK_VERSION=35
KOTLIN_VERSION=2.1.0
NDK_VERSION=21.4.7075529

# DJI SDK API Key (현재 설정됨)
AIRCRAFT_API_KEY=187d9f68a6259b20fc0ffff4

# Google Maps API Key (현재 설정됨)
GMAP_API_KEY=AIzaSyDYqrLoWfE2lXoo_5M7-3CU2Ye5f7-gZLk

# MapLibre Token (현재 플레이스홀더 상태 - 지도 흰박스 원인)
MAPLIBRE_TOKEN=ENTER YOUR  MapLibre TOKEN

# Gradle 튜닝
org.gradle.daemon=true
org.gradle.parallel=true
org.gradle.jvmargs=-Xmx4608M
```

- **수정 시 주의**: API Key는 이 파일 하나에서만 관리되며, `AndroidManifest.xml`의 `${GMAP_API_KEY}` 등 placeholder로 자동 주입됨. 절대 하드코딩하지 말 것.

#### `dependencies.gradle` (android-sdk-v5-as/)
- **역할**: 프로젝트 전체 의존성 버전을 `ext.deps` 맵으로 중앙 관리. `sample/build.gradle`과 `uxsdk/build.gradle`에서 이 파일을 `apply from`으로 로드하여 사용.
- **핵심 의존성 버전**:
  - DJI MSDK V5: `5.17.0`
  - WPMZ SDK: `1.0.4.0`
  - MapLibre: `10.3.1`
  - Google Maps: `play-services-maps:16.0.0`
  - Kotlin: 별도 `KOTLIN_VERSION` 변수 참조

#### `settings.gradle` (android-sdk-v5-as/)
- **역할**: 두 모듈(`:sample`, `:uxsdk`)을 상대 경로로 등록
- **내용**:
```groovy
include ':sample'
project(':sample').projectDir = new File(rootProject.projectDir, '../android-sdk-v5-sample')

include ':uxsdk'
project(':uxsdk').projectDir = new File(rootProject.projectDir, '../android-sdk-v5-uxsdk')
```

#### `AndroidManifest.xml` (android-sdk-v5-sample/)
- **역할**: 앱 권한, Activity 등록, API Key Metadata 주입, USB 필터 설정
- **런처 Activity**: `KRRILaunchActivity` (intent-filter MAIN/LAUNCHER)
- **비런처 Activity** (보존 상태): `DJIAircraftMainActivity` (exported=false)
- **API Key 주입**:
```xml
<meta-data android:name="com.dji.sdk.API_KEY"           android:value="${API_KEY}"/>
<meta-data android:name="com.google.android.geo.API_KEY" android:value="${GMAP_API_KEY}"/>
<meta-data android:name="com.dji.mapkit.maplibre.apikey" android:value="${MAPLIBRE_TOKEN}"/>
```
- `${API_KEY}`, `${GMAP_API_KEY}`, `${MAPLIBRE_TOKEN}`은 `gradle.properties`의 `AIRCRAFT_API_KEY`, `GMAP_API_KEY`, `MAPLIBRE_TOKEN`에서 Manifest placeholder로 자동 치환됨

---

### 6-5. 주요 ViewModel 목록

| ViewModel | 위치 | 역할 |
|---|---|---|
| `MSDKManagerVM.kt` | models/ | SDK 등록/초기화 상태 관찰. `lvRegisterState`, `lvInitProcess` LiveData 제공 |
| `WayPointV3VM.kt` | models/ | 웨이포인트 미션 업로드/실행/정지/상태 관리 |
| `LiveStreamVM.kt` | models/ | RTMP/RTSP/GB28181 라이브스트림 설정 및 상태 관리 (샘플 원형) |
| `GlobalVM.kt` | models/ | 전역 상태 관리 |
| `SimulatorVM.kt` | models/ | 시뮬레이터 제어 |
| `VirtualStickVM.kt` | models/ | 가상 스틱 제어 |

---

## 7. 리소스 구조 설명

### 7-1. drawable/

```
android-sdk-v5-sample/src/main/res/drawable/
├── ic_krri_logo.png              ← KRRI 로고 (런치 화면 중앙)
├── aircraft.png                  ← 지도 위 기체 마커 아이콘
├── home_point.png                ← 지도 위 홈포인트 마커
├── waypoint_position.png         ← 웨이포인트 마커 (추정, 확인 필요)
├── ic_media_play.png             ← 미디어 재생 아이콘
├── bg_dialog_black_radius_15.xml ← 다이얼로그 배경 (검정 라운드)
├── seekbar_*.xml                 ← 시크바 스타일
├── selector_*.xml                ← 버튼 상태별 셀렉터
├── switch_checked.xml            ← 토글 스위치 ON 상태
└── switch_unchecked.xml          ← 토글 스위치 OFF 상태
```

**KRRI 로고 교체 시**: `drawable/ic_krri_logo.png` 파일을 교체하면 됨.
레이아웃에서 `@drawable/ic_krri_logo`로 참조됨 (`activity_krri_launch.xml`).

### 7-2. mipmap/

앱 아이콘 `ic_main.png`가 5단계 DPI에 걸쳐 존재함 (mdpi ~ xxxhdpi).
앱 아이콘 교체 시 모든 DPI 폴더에 교체 필요.

### 7-3. values/

| 파일 | 역할 |
|---|---|
| `strings.xml` | 모든 문자열 리소스. KRRI 브랜딩 문자열, 버튼 레이블(한국어), 에러 메시지 |
| `styles.xml` | `KRRILaunchTheme`, `full_screen_theme`, `translucent_theme` 정의 |
| `colors.xml` | 색상 정의 |
| `dimens.xml` | 치수 상수 |

**KRRI 관련 string 위치** (`strings.xml`):
```xml
<string name="app_name_aircraft">KRRI Aircraft</string>
<string name="krri_subtitle">한국철도기술연구원 드론 운용 시스템</string>
<string name="krri_waypoint_planning">웨이포인트 계획</string>
<string name="krri_status_init">SDK 초기화 중...</string>
<string name="krri_status_registered">드론 연결 확인 중...</string>
<string name="krri_status_connected">연결 완료. 비행 화면으로 이동합니다.</string>
<string name="krri_status_failed">등록 실패: %1$s</string>
```

**웨이포인트 버튼 레이블** (한국어 적용 완료):
```xml
<string name="btn_mission_uploadkmz">업로드</string>
<string name="btn_mission_start">시작</string>
<string name="btn_mission_pause">일시정지</string>
<string name="btn_mission_resume">재개</string>
<string name="btn_mission_stop">중지</string>
<string name="btn_mission_wayline_select">웨이라인 선택</string>
```

---

## 8. 화면 흐름 및 사용자 흐름

### 8-1. 앱 시작 → FPV 진입

```
[앱 아이콘 탭]
    │
    ▼
KRRILaunchActivity
    - KRRI 로고 표시
    - 권한 요청 (오디오, 위치, 저장소)
    - SDK 등록 상태 관찰 (MSDKManagerVM)
    │
    ├─ [등록 실패] → 에러 메시지 표시, 대기
    │
    └─ [등록 성공] → 5초 대기
          │
          ▼
       UX SDK 초기화
       (UxSharedPreferencesUtil, GlobalPreferencesManager, GeoidManager)
          │
          ▼
       DefaultLayoutActivity (FPV 화면)
          - finish() 로 KRRILaunchActivity 스택에서 제거
```

### 8-2. FPV 화면 — 버튼/기능별 동작

```
DefaultLayoutActivity (FPV 화면)
│
├── [좌측 상단] TakeOffWidget
│       탭 → 이륙/착륙 확인 다이얼로그
│
├── [좌측 하단] [WP] 버튼
│       탭 → WaypointPlanningActivity 시작 (별도 화면)
│
├── [WP] 버튼 아래] [RTMP] 버튼
│       탭 → card_rtmp_panel 토글 (VISIBLE ↔ GONE)
│           패널 내:
│           ├── URL 입력 → [Start] → RTMP 송출 시작
│           ├── [Stop] → 송출 정지
│           └── [✕] → 패널 닫기
│
├── [우하단] MapWidget (Google Maps 미니맵)
│       기체 위치 실시간 표시
│
├── [우상단] 보조 FPVWidget (소형)
│       탭 → 주/보조 카메라 소스 교환
│
└── [상단 TopBar]
        SystemStatusWidget 탭 → 시스템 상태 패널 토글
        SimulatorIndicatorWidget 탭 → 시뮬레이터 제어 패널 토글
        설정 아이콘 탭 → 우측 DrawerLayout 열기
```

### 8-3. 웨이포인트 화면 흐름

```
WaypointPlanningActivity
└── WayPointV3Fragment
        │
        ├── [업로드] 버튼
        │       탭 → 파일 선택기 (KMZ/WPMZ 파일 선택)
        │       선택 완료 → 지도에 웨이포인트 마커 표시
        │
        ├── [웨이라인 선택] 버튼
        │       탭 → 웨이라인 ID 선택 다이얼로그
        │
        ├── [시작] 버튼
        │       탭 → WaypointMissionManager.startMission()
        │       → 상태: "미션 상태: 실행 중"
        │
        ├── [일시정지] → pauseMission()
        ├── [재개] → resumeMission()
        └── [중지] → stopMission()
```

---

## 9. 의존성 및 SDK 설정 구조

### 9-1. 핵심 라이브러리

| 라이브러리 | 버전 | 용도 |
|---|---|---|
| `com.dji:dji-sdk-v5-aircraft` | 5.17.0 | DJI Mobile SDK V5 (기체 제어, 카메라, 임무 등 전체) |
| `com.dji:dji-sdk-v5-aircraft-provided` | 5.17.0 | SDK 컴파일 타임 참조용 (런타임 미포함) |
| `com.dji:dji-sdk-v5-networkImp` | 5.17.0 | SDK 네트워크 구현체 |
| `com.dji:wpmzsdk` | 1.0.4.0 | KMZ/WPMZ 웨이포인트 파일 파싱 SDK |
| `org.maplibre.gl:android-sdk` | 10.3.1 | MapLibre 지도 (웨이포인트 화면 지도에 사용) |
| `com.google.android.gms:play-services-maps` | 16.0.0 | Google Maps (FPV 미니맵에 사용) |
| `io.reactivex.rxjava3:rxjava3` | 3.x | 비동기 처리 (SDK 내부 및 카메라 소스 업데이트) |
| `androidx.lifecycle:lifecycle-viewmodel` | 2.3.1 | MVVM ViewModel |

### 9-2. API Key 관리 구조

```
gradle.properties
    AIRCRAFT_API_KEY  →  Manifest placeholder ${API_KEY}
                         → <meta-data name="com.dji.sdk.API_KEY">

    GMAP_API_KEY      →  Manifest placeholder ${GMAP_API_KEY}
                         → <meta-data name="com.google.android.geo.API_KEY">
                         → Google Maps SDK 자동 인식

    MAPLIBRE_TOKEN    →  Manifest placeholder ${MAPLIBRE_TOKEN}
                         → <meta-data name="com.dji.mapkit.maplibre.apikey">
                         → 현재 플레이스홀더 상태 (웨이포인트 지도 흰박스 원인)
```

### 9-3. 실행에 필요한 환경 조건

- **Android SDK**: compile/target 35, min 24 (Android 7.0+)
- **NDK**: 21.4.7075529 (DJI SDK가 Native 라이브러리 포함)
- **ABI**: `arm64-v8a` 전용 빌드 (`abiFilters "arm64-v8a"`)
- **기기**: DJI RC 조종기(USB 연결) 또는 DJI RC Pro, RC Plus 등 지원 기기
- **DJI Fly 앱**: DJI Fly가 실행 중이면 SDK 충돌 가능 → 테스트 전 DJI Fly 완전 종료 필요
- **인터넷**: DJI SDK 초기 등록 시 인터넷 연결 필요
- **저장소 권한**: KMZ 파일 접근을 위해 외부 저장소 권한 필요 (`MANAGE_EXTERNAL_STORAGE`)

---

## 10. 빌드 및 실행 방법

### 10-1. 프로젝트 열기

1. Android Studio (최신 안정 버전 권장)에서 **`android-sdk-v5-as/` 폴더**를 Open
   - ⚠️ `android-sdk-v5-sample/`이나 `android-sdk-v5-uxsdk/`를 열면 안 됨
2. Gradle 동기화 완료 대기
3. 실행 모듈: `:sample` 선택

### 10-2. API Key 확인

`android-sdk-v5-as/gradle.properties`에서 다음 항목 확인:

```properties
AIRCRAFT_API_KEY = 187d9f68a6259b20fc0ffff4   # DJI SDK Key (현재 설정됨)
GMAP_API_KEY = AIzaSyDYqrLoWfE2lXoo_5M7-3CU2Ye5f7-gZLk  # Google Maps Key (현재 설정됨)
MAPLIBRE_TOKEN = ENTER YOUR  MapLibre TOKEN   # ⚠️ 미설정 (웨이포인트 지도 흰박스)
```

MapLibre를 사용하려면 [MapLibre 공식 사이트](https://maplibre.org/)에서 토큰 발급 후 위 값 교체 필요.

### 10-3. 빌드

```bash
# 프로젝트 루트 (android-sdk-v5-as/ 기준)
./gradlew :sample:assembleDebug
```

또는 Android Studio Run 버튼 사용.

### 10-4. 기기 연결 및 실행 순서

1. DJI Fly 앱이 실행 중이면 **완전 종료** (Force Stop)
2. DJI 조종기를 USB로 연결 (또는 Wi-Fi)
3. 앱 설치 및 실행
4. 앱 실행 시 권한 팝업 → 전체 허용
5. "SDK 초기화 중..." → "드론 연결 확인 중..." → (5초 대기) → FPV 화면 진입

### 10-5. RTMP 테스트 방법

1. FPV 화면 진입 확인 (카메라 영상이 표시되어야 함)
2. `[RTMP]` 버튼 탭 → RTMP 패널 열기
3. URL 입력: `rtmp://서버주소:1935/앱이름/스트림키`
   - 예: `rtmp://krri-drone.ddns.net:1935/live/drone01`
4. `[Start]` 버튼 탭
5. 상태 텍스트 확인:
   - `Streaming ✓` → 정상 (fps/bitrate > 0 확인)
   - `연결됨 / 영상 미전송 의심` → fps/bitrate = 0, 서버 설정 확인 필요
6. Logcat 태그 `DefaultLayoutActivity`, `[RTMP]` 접두사로 상세 진단 가능

### 10-6. 웨이포인트 테스트 방법 (⚠️ 실행 검증 미완료)

1. FPV 화면에서 `[WP]` 버튼 탭
2. `[업로드]` 버튼 → KMZ 파일 선택
3. 지도에 웨이포인트 마커 표시 확인
4. `[웨이라인 선택]` → 웨이라인 ID 선택
5. `[시작]` 버튼으로 미션 실행 시도
6. ⚠️ 실제 비행은 반드시 안전 환경에서 단계적으로 검증할 것

---

## 11. 테스트 상태 정리

| 기능 | 상태 | 테스트 방식 | 비고 |
|---|---|---|---|
| SDK 초기화 및 등록 | ✅ 확인됨 | 실기기 연결 후 런치 화면 통과 | |
| KRRI 런치 화면 | ✅ 확인됨 | 앱 실행 후 로고/상태 표시 확인 | |
| FPV 카메라 영상 | ✅ 확인됨 | 실기기 연결 후 영상 표시 확인 | |
| 이륙/착륙 버튼 | ✅ 확인됨 | TakeOffWidget 표시 및 위치 확인 | |
| Google Maps 미니맵 | ✅ 확인됨 | 우하단 지도 정상 표시 확인 | MapLibre → Google Maps 전환 후 해결 |
| RTMP 송출 | ✅ 확인됨 | 실제 RTMP 서버 연결 후 상태 Streaming 전환 확인 | 서버 측 수신 확인 |
| 카메라 레이블 숨김 | ✅ 확인됨 | DJI_MINI_4_PRO 등 레이블 미표시 확인 | |
| 웨이포인트 화면 진입 | ✅ 확인됨 | [WP] 버튼 → 화면 전환 확인 | |
| 웨이포인트 KMZ 파일 로드 | ⚠️ 부분 확인 | 파일 선택 UI 동작 확인 | 실제 KMZ 파싱/마커 표시 검증 필요 |
| 웨이포인트 미션 실행 | ❌ 미검증 | 실제 비행 실행 미수행 | 안전 환경에서 단계적 검증 필요 |
| 웨이포인트 지도 표시 | ⚠️ 부분 확인 | MapLibre 토큰 미설정으로 흰박스 가능성 | MAPLIBRE_TOKEN 설정 후 재확인 필요 |
| 시뮬레이터 연동 | ⚠️ 미확인 | 테스트 미수행 | DJI 어시스턴트 2 연결 필요 |
| USB 조종기 자동 인식 | ⚠️ 미확인 | UsbAttachActivity 동작 확인 필요 | |

---

## 12. Known Issues / TODO / Next Steps

우선순위 순서로 정리한다.

### P1 — 즉시 확인 필요

#### 웨이포인트 실제 비행 실행 검증
- **내용**: 현재 미션 시작/정지 버튼은 구현되어 있으나, 실제 기체가 웨이포인트를 따라 비행하는지 검증 미완료
- **확인 파일**: `WayPointV3Fragment.kt`, `WayPointV3VM.kt`
- **수행 방법**: 실외 안전 공간 + 실기체 + 유효한 KMZ 파일로 단계적 테스트

#### 웨이포인트 지도 MapLibre 토큰 설정
- **내용**: `gradle.properties`의 `MAPLIBRE_TOKEN`이 플레이스홀더 상태
- **조치**: MapLibre 토큰 발급 후 `gradle.properties` 업데이트
- **대안**: `WayPointV3Fragment.kt`의 `initMapLibreMap` 호출을 `initGoogleMap`으로 교체 검토

### P2 — 단기 작업

#### WaypointPlanningActivity 뒤로가기 가드 구현
- **내용**: 미션 실행 중 뒤로가기 시 확인 다이얼로그 미구현
- **파일**: `WaypointPlanningActivity.kt` → `onBackPressed()`
- **TODO 주석**: `// TODO Phase 2: 미션 실행 중 뒤로가기 시...`

#### FPV UI 세부 정제
- **내용**: 아직 불필요한 위젯이 일부 남아 있음 (lensControlWidget, ndviCameraPanel 등 FPV 모드에서 숨겨지지만 XML에는 존재)
- **파일**: `uxsdk_activity_default_layout.xml`, `DefaultLayoutActivity.java`

#### RTMP 안정성 추가 검증
- **내용**: 현재 기능적으로 동작 확인이 되었으나, 장시간 송출 안정성, 네트워크 끊김 후 재연결 동작은 미검증
- **파일**: `DefaultLayoutActivity.java` → `rtmpStatusListener`

### P3 — 중장기 리팩토링

#### 샘플 Fragment 코드 정리
- **내용**: `pages/` 폴더에 약 54개 Fragment 중 KRRI 앱에서 직접 사용되는 것은 `WayPointV3Fragment` 뿐. 나머지는 DJI 샘플 원형.
- **조치**: 사용하지 않는 Fragment/ViewModel 제거 또는 별도 dev 모듈로 분리

#### `DJIAircraftMainActivity` 처리 결정
- **내용**: 현재 비활성 상태로 코드에만 존재. 개발자 디버그 진입점으로 유지할지 완전 제거할지 결정 필요

#### 웨이포인트 UX 발전 방향 검토
- **내용**: 현재는 별도 Activity 방식. DJI Fly처럼 FPV 화면 위 오버레이 방식으로 발전 가능
- **고려사항**: FPV 화면을 유지하면서 웨이포인트 레이어를 오버레이할 경우, `DefaultLayoutActivity`에 Fragment 추가 방식으로 구현 가능

---

## 13. 인수인계 메모

### 처음 코드를 열었을 때 가장 먼저 봐야 할 파일

1. **`gradle.properties`** — API Key 설정 상태 확인 (특히 `MAPLIBRE_TOKEN`)
2. **`KRRILaunchActivity.kt`** — 앱 진입 흐름 이해
3. **`DefaultLayoutActivity.java`** — FPV 화면 전체 구조 파악
4. **`uxsdk_activity_default_layout.xml`** — FPV 화면 레이아웃 구조 파악
5. **`WayPointV3Fragment.kt`** — 웨이포인트 현재 구현 상태 파악
6. **`AndroidManifest.xml`** — Activity 등록 현황 확인

### 함부로 건드리면 안 되는 부분

| 항목 | 이유 |
|---|---|
| `DJIAircraftApplication.kt`의 `Helper.install(this)` | 제거 시 SDK 기능 일부 미동작 가능 |
| `mapWidget.onCreate()` / `onResume()` / `onPause()` / `onDestroy()` 순서 | 누락 시 지도 메모리 누수 또는 크래시 |
| `KRRILaunchActivity`의 5초 딜레이 | 줄이면 UX SDK 초기화 불완전 상태에서 FPV 진입 위험 |
| `liveStreamManager.removeLiveStreamStatusListener()` (onDestroy) | 누락 시 메모리 누수 및 콜백 잔존 |
| `WayPointV3Fragment`의 `activityViewModels()` 사용 | ViewModel 스코프가 `WaypointPlanningActivity`에 종속됨 — Activity를 바꾸면 VM 공유 방식 재검토 필요 |

### 샘플 코드 성격이 남아 있는 부분

아래 영역은 DJI 원본 샘플 코드가 거의 그대로 남아 있으며, KRRI 커스터마이징이 아직 적용되지 않은 부분이다.

| 영역 | 파일/폴더 | 상태 |
|---|---|---|
| 대부분의 테스트 Fragment | `pages/` 폴더 54개 중 대부분 | 샘플 원형 그대로 |
| Key/Value 테스트 | `keyvalue/` 폴더 전체 | 샘플 원형 |
| 비디오/미디어 관련 VM/Fragment | `models/CameraStreamDetailVM.kt` 등 | 샘플 원형 |
| 시뮬레이터 제어 Fragment | `pages/SimulatorFragment.kt` | 샘플 원형 |
| RTK 관련 Fragment/VM | `pages/RTKCenterFragment.kt` 등 | 샘플 원형 |
| 라이브스트림 설정 Fragment | `pages/LiveFragment.kt` | 샘플 원형 (RTMP 기능은 DefaultLayoutActivity에서 별도 구현됨) |
| uxsdk 모듈 대부분 | `android-sdk-v5-uxsdk/` 전체 | DJI 제공 라이브러리 (DefaultLayoutActivity만 커스터마이징) |

### 향후 리팩토링 추천 방향

1. **불필요한 샘플 Fragment 제거**: `pages/` 폴더에서 `WayPointV3Fragment` 외 사용되지 않는 Fragment와 해당 ViewModel을 제거하여 코드베이스 경량화
2. **`DefaultLayoutActivity.java` → Kotlin 전환**: 현재 Java 파일이나, 향후 유지보수를 위해 Kotlin으로 전환 고려
3. **RTMP 로직 분리**: `DefaultLayoutActivity`에 직접 구현된 RTMP 로직을 별도 ViewModel(`RtmpVM`)로 분리하면 테스트 용이성 향상
4. **웨이포인트 UX 발전**: 별도 Activity 방식에서 FPV 오버레이 방식으로 점진적 전환

### 디버깅 시 참고 포인트

- **SDK 초기화 실패**: `MSDKManagerVM.kt`의 `lvInitProcess` 로그 확인, DJI SDK API Key 유효성 확인
- **FPV 화면 카메라 미표시**: `DefaultLayoutActivity` → `updateFPVWidgetSource()` 로그 확인
- **미니맵 흰박스**: `initGoogleMap` vs `initMapLibreMap` 호출 여부 확인, API Key 유효성 확인
- **RTMP 상태 진단**: Logcat 필터 `tag:DefaultLayoutActivity` + `[RTMP]` 접두사
- **웨이포인트 실행 실패**: `WayPointV3Fragment` Logcat + `WaypointMissionManager` 콜백 에러 코드 확인
- **빌드 오류 (JAVA_HOME)**: `JAVA_HOME="C:/Program Files/Android/Android Studio/jbr" ./gradlew ...` 로 실행

---

*이 README는 2026-03-27 기준 프로젝트 상태를 반영하며, MSDK 버전 5.17.0 기준으로 작성되었다.*
