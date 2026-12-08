# If : Me (IFME)

> 지금, 당신의 선택이 어떤 미래를 만들까요?

**If : Me** 는 인생의 갈림길에서 고민 중인 두 선택지를 **평행세계**로 만들어 기록하고,
시간이 지난 뒤 **예상과 현실을 비교·회고**하도록 돕는 안드로이드 앱입니다.

- 두 선택지에 대해 *중요한 가치 · 기대하는 점 · 걱정되는 점 · 예상 만족도* 를 적어 두고
- 선택지를 트리 형태로 계속 가지치기하며 세부 결정을 이어 가고
- 실제로 고른 길을 회고하면, **예상 vs 현실 / 현실 vs 평행세계(고르지 않은 길)** 를 비교해 보여 줍니다.
- 비교 요약, 세계 요약, 월간 의사결정 리포트는 별도의 **IFME AI 서버(FastAPI)** 가 생성합니다.

모든 사용자 데이터(세계, 노드, 회고)는 기기 안의 Room DB에 저장되며, 로그인 없이 사용합니다.

---

## 주요 기능

| 기능 | 설명 | 화면 |
| --- | --- | --- |
| 세계 만들기 | 세계 제목, 두 선택지, 예상 기간 입력 | `CreateWorldActivity` |
| 메인 노드 작성 | 각 선택지의 가치(최대 3개), 기대, 걱정, 예상 만족도 입력 | `CreateMainNodeActivity` |
| 선택 트리 | 확대/이동 가능한 트리. `+` 로 하위 선택지(노드) 추가 | `TreeActivity`, `NodeCreateActivity` |
| 노드 선택 | 형제 노드 두 개를 카드로 비교하고 실제로 고른 쪽을 선택 | `NodeSelectActivity` |
| 회고 | 실제로 얻은 가치·얻은 것·어려움·만족도 기록 (임시저장 지원) | `RetrospectActivity` |
| 비교하기 (AI) | 예상 vs 현실 / 현실 vs 평행세계 / 지향 가치 vs 실제 가치 | `CompareActivity` |
| 세계 최종 결과 | 메인 노드 회고가 끝나면 세계 종료 → 선택 경로, 가치 TOP3, 요약 | `WorldResultActivity` |
| 내 월드 | 진행 중 / 종료된 세계 목록 | `MyWorldActivity` |
| 마이페이지 · 의사결정 리포트 (AI) | 월별 선택 유형, 만족도 차이, 걱정 적중률, AI 한 마디 | `MypageActivity`, `ReportActivity` |
| 세계 요약 카드 (AI) | 세계가 종료되면 AI 요약 카드를 생성해 저장. 종료된 세계의 트리 화면 오른쪽 위 **결과 보기** 버튼으로 확인 | `WorldSummaryCardActivity`, `SummaryCardGenerator` |

---

## 기술 스택

- **언어**: Java 11 (소스 호환), Android View + XML 레이아웃
- **빌드**: Gradle 9.5 (wrapper), Android Gradle Plugin 9.3.3, Gradle 데몬 JDK 25 (toolchain 자동 다운로드)
- **SDK**: `minSdk 24`, `compileSdk / targetSdk 37`
- **로컬 DB**: Room 2.7 (`worlds`, `nodes`, `retrospects`, `world_summaries`, `ai_cache`)
- **네트워크**: Retrofit 2.11 + OkHttp 4.12 + Gson
- **UI**: Material Components, ConstraintLayout, ViewPager2, Pretendard 폰트

---

## 폴더 구조

```
IFME/
├── app/
│   ├── build.gradle.kts            # local.properties → BuildConfig(AI_BASE_URL, AI_API_KEY) 주입
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml # 시작 화면: LandingActivity
│       │   ├── java/com/example/ifme/
│       │   │   ├── *Activity.java       # 화면 (아래 '화면 흐름' 참고)
│       │   │   ├── Tree*.java, ZoomableTreeLayout.java   # 선택 트리 배치·연결선·줌
│       │   │   ├── *Adapter.java, NodeCard.java, WorldItem.java  # 리스트/카드 UI
│       │   │   ├── SummaryCardGenerator.java  # 세계 요약 카드 생성 (world-summary API)
│       │   │   ├── FooterHelper.java          # 하단 탭(월드 / 홈 / 마이)
│       │   │   ├── ProfileStorage.java        # 마이페이지 프로필(SharedPreferences)
│       │   │   ├── data/      # Room: AppDatabase, WorldDao, *Entity, AiCache*
│       │   │   ├── ai/        # compare-summary API, 공통 HTTP(AiHttp), 재시도, 응답 캐시, 로컬 네트워크 권한
│       │   │   └── network/   # Retrofit 클라이언트, world-summary · decision-report API와 DTO
│       │   └── res/           # layout, drawable, font(Pretendard), values
│       ├── androidTest/       # 계측 테스트 (uiTest 빌드 타입으로 실행)
│       ├── test/              # 단위 테스트
│       └── uiTest/            # uiTest 빌드 타입 전용 소스 (git 미추적)
├── gradle/libs.versions.toml  # 의존성 버전 카탈로그
├── local.properties.example   # ← 복사해서 local.properties 로 사용
└── .github/                   # 이슈 · PR 템플릿
```

### 화면 흐름

```
LandingActivity (스플래시)
  └─ MainActivity (홈: 새 세계 만들기 / 최근 세계)
       ├─ CreateWorldActivity → CreateMainNodeActivity (선택지1 → 선택지2) → TreeActivity
       └─ 최근 세계 카드 → TreeActivity
             ├─ (종료된 세계) 오른쪽 위 '결과 보기' → WorldSummaryCardActivity (AI 세계 요약 카드)
             ├─ + 버튼 → NodeCreateActivity (하위 노드 추가)
             └─ 노드 탭 → NodeSelectActivity
                   ├─ 선택 → 회고 작성 → RetrospectActivity
                   │        └─ 메인 노드 회고 완료 시 세계 종료 → WorldResultActivity
                   └─ 비교하기 → CompareActivity (AI 비교 요약)

하단 탭: 월드(MyWorldActivity) · 홈(MainActivity) · 마이(MypageActivity → ReportActivity)
```

### AI 서버 연동

앱은 AI를 직접 호출하지 않고 별도 저장소의 **IFME AI 서버(FastAPI)** 에 요청합니다. 시연은 **Android 앱(Android Studio)과 FastAPI 백엔드를 둘 다 같은 PC에서 로컬로 띄워서** 진행합니다.

```
[에뮬레이터 속 IFME 앱] ──http://10.0.2.2:8000──▶ [내 PC의 FastAPI 서버 :8000]
```

| 엔드포인트 | 쓰는 곳 | 실패 시 |
| --- | --- | --- |
| `POST /v1/ai/compare-summary` | 회고 저장 직후 백그라운드 생성 → 비교하기 화면 | 회고에 적은 원문을 그대로 표시 |
| `POST /v1/ai/world-summary` | 세계 종료 시 요약 카드 생성 | 안내 문구 표시, DB에 저장 안 함 |
| `POST /v1/ai/decision-report` | 마이 → 의사결정 리포트 | "리포트 생성에 실패했습니다" 토스트 |

- 모든 요청에 `Authorization: Bearer <AI_API_KEY>` 헤더가 붙습니다.
- compare-summary 응답은 입력 해시와 함께 `ai_cache` 테이블에 저장되어, 회고 내용이 바뀌지 않으면 다시 호출하지 않습니다. 502/504는 1초 뒤 한 번 재시도합니다.
- Android 17(API 37) 이상에서는 로컬 네트워크 서버(10.0.2.2, 192.168.x.x 등)에 접속하려면 **로컬 네트워크 권한**이 필요합니다. 홈 화면에 들어갈 때 요청하니 **허용**을 눌러 주세요.

---

## 실행 준비

### 1. 필요한 것

- Android Studio (AGP 9.3을 지원하는 최신 버전)
- Android SDK Platform **37** (SDK Manager에서 설치)
- Android 에뮬레이터 (권장) 또는 실기기 (Android 7.0 / API 24 이상)
- 같은 PC에서 실행할 **IFME AI 서버(FastAPI)** 와, 그 서버에 설정한 **API 키**

> JDK는 따로 설치하지 않아도 됩니다. Gradle이 `gradle/gradle-daemon-jvm.properties` 에 적힌 JDK 25를 자동으로 받아 씁니다.

### 2. 저장소 받기

```bash
git clone https://github.com/esperanza-Q/IFME.git
cd IFME
```

### 3. `local.properties` 만들기

`local.properties` 는 개인 환경 값과 키를 담는 파일이라 git에 올라가지 않습니다. 예시 파일을 복사해서 만드세요.

```bash
# macOS / Linux / Git Bash
cp local.properties.example local.properties
```
```powershell
# Windows PowerShell
Copy-Item local.properties.example local.properties
```

그다음 아래 값을 채웁니다.

| 키 | 필수 | 넣을 값 | 예시 |
| --- | --- | --- | --- |
| `sdk.dir` | O | Android SDK 경로. Android Studio로 프로젝트를 열면 자동으로 채워짐 | `C\:\\Users\\me\\AppData\\Local\\Android\\Sdk` |
| `AI_BASE_URL` | O | 로컬 FastAPI 서버 주소. 에뮬레이터라면 그대로 `http://10.0.2.2:8000` (생략해도 이 값이 기본) | `http://10.0.2.2:8000` |
| `AI_API_KEY` | O | **로컬 FastAPI 서버에 설정한 인증 키와 똑같은 값** (OpenAI 등 LLM 제공사 키가 아님) | 서버 `.env` 에 넣은 키 |
| `AI_RELEASE_BASE_URL` | X | release 빌드 전용 주소. 로컬 시연(debug 빌드)에서는 필요 없음 | — |

**`AI_BASE_URL` 고르는 법** — 서버는 항상 내 PC에서 8000 포트로 띄운다고 가정합니다. 포트를 바꿨다면 주소의 `8000` 도 맞춰 주세요.

| 앱을 띄우는 곳 | `AI_BASE_URL` | 확인할 것 |
| --- | --- | --- |
| Android Studio 에뮬레이터 (권장) | `http://10.0.2.2:8000` | `10.0.2.2` 는 에뮬레이터에서 본 **PC의 localhost**. `localhost`/`127.0.0.1` 을 쓰면 에뮬레이터 자기 자신을 가리켜 연결되지 않음 |
| USB/Wi-Fi로 연결한 실기기 | `http://<PC 사설 IP>:8000` | 휴대폰과 PC가 같은 Wi-Fi, 서버를 `--host 0.0.0.0` 으로 실행, PC 방화벽에서 8000 포트 허용 |

### 4. FastAPI 백엔드 띄우기

백엔드 저장소의 안내대로 서버를 실행하되, 아래 두 가지만 맞추면 됩니다.

1. **포트 8000** 으로 실행 (실기기로 시연한다면 `--host 0.0.0.0` 추가). uvicorn 예시:
   ```bash
   uvicorn main:app --host 0.0.0.0 --port 8000
   ```
2. 서버에 설정한 API 키 = 앱 `local.properties` 의 `AI_API_KEY`

PC 브라우저에서 `http://localhost:8000/docs` 가 열리면 서버가 뜬 것입니다. 에뮬레이터의 Chrome에서 `http://10.0.2.2:8000/docs` 가 열리면 앱에서도 접속할 수 있습니다.

> 값은 빌드할 때 `BuildConfig` 에 들어갑니다. **바꾼 뒤에는 Gradle Sync 후 다시 빌드**해야 반영돼요.
> AI 서버 없이도 앱은 빌드·실행되며, 기록·트리·회고·세계 결과 화면은 모두 동작합니다. AI 요약과 리포트만 비어 있거나 실패 안내가 나옵니다.

### 5. 앱 빌드 & 실행

**Android Studio**: 프로젝트 열기 → Gradle Sync → 실행 구성 `app`, 빌드 변형 `debug` → ▶ Run

**명령줄**:
```bash
./gradlew installDebug          # Windows: gradlew.bat installDebug
```

설치 후 앱 이름 **IFME** 를 실행합니다.

---

## 시연 시나리오 (약 5분)

> 데이터는 기기에만 저장됩니다. 깨끗한 상태에서 시작하려면 *설정 → 앱 → IFME → 저장공간 → 데이터 삭제* 를 하세요.

**1. 시작 & 권한**
앱 실행 → 랜딩 화면(4초 뒤 또는 화면 탭) → 홈. 로컬 네트워크 권한 요청이 뜨면 **허용** (AI 요약에 필요).

**2. 세계 만들기**
홈의 **새 세계 만들기** 카드를 누르고 입력합니다.
- 세계 제목: `취업하기 VS 대학원 진학하기`
- 선택지1: `취업하기`, 선택지2: `대학원 진학하기`
- 예상 기간: `6`, 단위 `개월`

**메인 노드 작성으로 넘어가기** → 선택지1, 선택지2 각각 가치(최대 3개)·기대하는 점·걱정되는 점·예상 만족도를 적고 완료하면 **트리 화면**이 열립니다.

**3. 트리 가지치기 (선택)**
트리는 두 손가락으로 확대/이동할 수 있습니다. 노드 아래의 **`+`** 를 눌러 하위 선택지를 추가해 보세요 (예: `취업하기` 아래에 `대기업` / `스타트업`).

**4. 선택하기**
메인 노드(예: `취업하기`)를 탭 → 노드 선택 화면에서 카드를 좌우로 넘겨 두 선택지를 비교 → 실제로 고른 카드에서 **선택**.

**5. 회고 작성**
선택한 카드의 **회고 작성하기** → 실제로 얻은 가치, 얻은 것, 겪은 어려움, 만족도를 입력.
- **임시저장**: 나중에 이어 쓰기
- **작성 완료**: 회고 저장 + AI 비교 요약 생성 시작 (백그라운드)

> 하위 노드의 회고를 완료하면 트리로 돌아옵니다. **메인 노드의 회고를 완료하면 세계가 종료**되고 바로 *세계 최종 결과* 화면으로 이동합니다. 비교하기를 먼저 보여 주고 싶다면 하위 노드로 먼저 시연하세요.

**6. 비교하기 (AI)**
회고를 마친 노드에서 **비교하기** → `예상 vs 현실`, `현실 vs 평행세계`, `지향 가치 vs 실제 가치` 탭을 확인. AI 서버가 응답하면 요약 문장이, 실패하면 회고에 적은 원문이 표시됩니다.

**7. 세계 최종 결과**
메인 노드 회고를 완료하면 *세계 최종 결과* 화면에서 내 선택 경로, 핵심 가치 TOP 3, 예상 vs 현실, 현실 vs 평행세계를 보여 줍니다. **홈으로** 를 누르면 홈으로 돌아갑니다.

**8. 세계 요약 카드 (AI)**
하단 **월드** 탭 → **종료 된 세계** 탭에서 방금 끝낸 세계를 누르면 트리 화면이 열립니다. 종료된 세계에서만 오른쪽 위에 **결과 보기** 버튼이 나타나며, 누르면 AI가 만든 세계 요약 카드(기대·걱정 요약, 선택한 길 vs 고르지 않은 길, AI 한 줄 요약)를 볼 수 있습니다.

**9. 내 월드 & 리포트 (AI)**
- 하단 **월드** 탭: 진행 중 / 종료된 세계 목록. 카드를 누르면 트리로 이동.
- 하단 **마이** 탭 → **나의 의사결정 리포트 보러 가기**: 회고가 있는 달을 골라 이번 달 선택 유형, 예상 vs 실제 만족도, 중요 가치, 걱정 적중률, 다시 선택한다면, AI 한 마디를 확인. (회고가 하나도 없으면 빈 화면이 나옵니다.)

---

## 문제 해결

| 증상 | 원인 / 해결 |
| --- | --- |
| "서버에 연결할 수 없어요" / "서버 연결 실패" | AI 서버가 꺼져 있거나 `AI_BASE_URL` 이 틀림. 에뮬레이터는 `localhost` 가 아닌 `10.0.2.2` 사용. 실기기는 PC IP와 방화벽 확인 |
| "서버 인증에 실패했어요" (401) | `AI_API_KEY` 가 서버 키와 다름. 수정 후 **다시 빌드** |
| AI 요약만 안 나오고 나머지는 정상 | Android 17+ 에서 로컬 네트워크 권한 거부됨. 앱 설정에서 권한 허용 후 다시 시도 |
| `CLEARTEXT communication not permitted` | release 빌드에서 http 주소 사용. debug 빌드로 실행하거나 https 주소 사용 |
| local.properties 를 고쳤는데 그대로 | Gradle Sync → Rebuild 필요 (BuildConfig 는 빌드 시점에 생성) |
| `compileSdk 37` 관련 빌드 오류 | SDK Manager에서 Android SDK Platform 37 설치 |

---

## 테스트

계측 테스트는 실제 앱 데이터에 영향을 주지 않도록 패키지명이 다른 `uiTest` 빌드 타입(`com.example.ifme.uitest`)으로 실행됩니다.

```bash
./gradlew testDebugUnitTest            # 단위 테스트
./gradlew connectedUiTestAndroidTest   # 계측 테스트 (기기/에뮬레이터 연결 필요)
```

---

## 협업

- 이슈 / PR 템플릿: [`.github/`](.github)
- 브랜치: `feat/#이슈번호-설명`, `refactor/…`, `design/…` → `develop` 으로 PR
