<div align="center">

# Holub Life Game

**세포를 그려 결말을 예측하고, 같은 배치가 규칙에 따라 어떻게 달라지는지 비교합니다.**

Java 기반 Life Game의 기능 확장 및 설계 개선 프로젝트<br>
Design Patterns · 2026

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square)
![UI](https://img.shields.io/badge/UI-Swing-5382A1?style=flat-square)
![Build](https://img.shields.io/badge/Build-Gradle-02303A?style=flat-square)
![Testing](https://img.shields.io/badge/Testing-JUnit-25A162?style=flat-square)

[보고서 PDF](docs/Holub-Life-Report.pdf) · [진행 현황](#진행-현황) · [실행 방법](#실행-방법) · [설계](#설계) · [테스트](#테스트)

</div>

---

## 소개

[Allen Holub의 Life Game v1.03](https://holub.com/software/life/index.html)을 바탕으로, 기존 기능을 유지하면서 디자인 패턴을 적용해 확장하는 수업 프로젝트입니다.

메인 보드에 세포를 배치하고 Conway, HighLife 또는 직접 입력한 B/S 규칙으로 진행합니다. 상태 표시줄에는 현재 세대와 세포 수, 적용 중인 규칙, 예측한 결말이 나타납니다. `COMPARE`를 누르면 같은 창의 오른쪽에 비교 보드가 열립니다. 각 보드 아래의 그래프에서 같은 세대의 생존 세포 수를 비교할 수 있습니다.

## 진행 현황

| 작업 | 상태 | 관련 기록 |
| :--- | :---: | :--- |
| Gradle 프로젝트 구성 및 JUnit 환경 준비 | ✅ 완료 | 11/2 |
| 기존 규칙 동작의 회귀 테스트 9개 | ✅ 완료 | PR #2 |
| Conway / HighLife 규칙 선택 | ✅ 완료 | PR #3 |
| 판 전체 테스트 — 실제 64×64 판에서 여러 세대 진행 | ✅ 완료 | PR #7 |
| 알려진 문제 수정 — 판이 정지한 뒤 규칙 변경이 반영되지 않는 문제 | ✅ 완료 | [ADR 002](docs/decisions/002-정지한-판-건너뛰기.md) |
| 규칙 직접 입력 — B/S 표기, 예: `B36/S23` | ✅ 완료 | PR #9 |
| 결말 예측 — 소멸·정지·반복·미확정 | ✅ 완료 | [PR #10](https://github.com/you661012/holub-life/pull/10) · [ADR 003](docs/decisions/003-판을-미리-돌리는-방법.md) |
| 상태 표시 — 세대 수·세포 수·현재 규칙·예측 | ✅ 완료 | [PR #10](https://github.com/you661012/holub-life/pull/10) · [ADR 004](docs/decisions/004-규칙이-바뀌면-다시-예측하게-하는-방법.md), [ADR 005](docs/decisions/005-예측의-입력과-계산을-다루는-방법.md) |
| 자동 정지 — 단독 모드에서 예측한 소멸·정지 세대에 도달하면 시계를 멈춤 | ✅ 완료 | [PR #13](https://github.com/you661012/holub-life/pull/13) · [확장 2 문서](docs/features/확장2-결말-예측.md) |
| 프로젝트 문서 — 설계 결정마다 대안 비교와 UML | ✅ 완료 | [docs/report](docs/report/) · PR #16, #17, #18 |
| E5 드래그 배치 | ✅ 완료 | [5bad075](https://github.com/Entr0py127/holub-life/commit/5bad075) |
| E6 마지막 편집 되돌리기 | ✅ 완료 | [e3cc153](https://github.com/Entr0py127/holub-life/commit/e3cc153) |
| E7 세포 수 이력 보기 | ✅ 완료 | [dbbda00](https://github.com/Entr0py127/holub-life/commit/dbbda00) |
| E8 두 규칙 비교하기 | ✅ 완료 | [첫 비교 창부터 양쪽 규칙 선택까지의 변경](https://github.com/Entr0py127/holub-life/compare/dbbda00...ed6a6be) |

**일정** · E1~E4 코드 동결 11/23 · 제출 11/29

## 실행 방법

**JDK 21**이 필요합니다. 프로젝트 루트에서 Gradle Wrapper를 실행합니다.

```bash
# 프로그램 실행
./gradlew run

# 테스트 실행
./gradlew test
```

Windows에서는 `gradlew.bat run`, `gradlew.bat test`를 사용합니다.

### 편집과 규칙 비교

| 기능 | 조작과 결과 |
| :--- | :--- |
| E5 드래그 배치 | 메인 보드를 한 번 클릭하면 그 칸의 생사가 바뀝니다. 누른 채 여러 칸을 지나서 놓으면 경로의 빈칸이 모두 살아나고, 이미 살아 있던 칸도 그대로 남습니다. |
| E6 마지막 편집 되돌리기 | 다음 세대로 넘어가기 전 `Undo edit`를 누르면 판을 직전 클릭이나 드래그 전 상태로 한 번 복원합니다. 드래그로 그린 여러 칸도 한 번에 되돌립니다. |
| E7 세포 수 이력 보기 | 보드 아래 `Population history`에서 세대별 생존 수를 봅니다. 같은 세대에서 편집하면 마지막 점이 바뀝니다. 기록이 120개를 넘으면 `All`과 `Last 120`으로 표시 범위를 전환할 수 있습니다. |
| E8 두 규칙 비교하기 | `COMPARE`를 누르고 `Main rule`과 `Comparison rule`에서 각각 Conway, HighLife 또는 Custom을 선택합니다. `Go → Tick (Single Step)`을 누르면 두 판이 각자의 규칙으로 한 세대씩 진행하고, 결과가 다른 칸에는 테두리가 표시됩니다. |

비교 중 메인 판을 편집하거나 어느 한쪽의 규칙을 바꾸면 오른쪽 판과 그래프는 그 시점의 메인 배치에서 새로 시작합니다. 두 그래프는 같은 세대·세포 수 눈금을 사용합니다. `CLOSE`로 비교를 닫아도 메인 보드와 그 이력은 유지됩니다.

## 설계

### 규칙 선택 · Strategy

원본은 `Resident` 안에 Conway 규칙이 고정되어 있었습니다. 생사 판정을 `Rule` 인터페이스로 분리해, 세포의 구현을 바꾸지 않고 규칙을 교체할 수 있도록 했습니다.

```java
// 변경 전 (Resident.java)
willBeAlive = (neighbors==3 || (amAlive && neighbors==2));

// 변경 후
willBeAlive = holder.current().nextState(amAlive, neighbors);
```

```text
Resident × 4,096
       │ 같은 보관 객체를 공유
       ▼
   RuleHolder ──▶ Rule
                  ├── ConwayRule        B3/S23
                  ├── HighLifeRule      B36/S23
                  └── BirthSurvivalRule B/S 표기 입력
```

| 규칙 | 탄생 조건 | 생존 조건 |
| :--- | :--- | :--- |
| Conway | 살아 있는 이웃 3개 | 살아 있는 이웃 2개 또는 3개 |
| HighLife | 살아 있는 이웃 3개 또는 6개 | 살아 있는 이웃 2개 또는 3개 |
| 직접 입력 | 살아 있는 이웃 수가 B 뒤의 숫자 중 하나 | 살아 있는 이웃 수가 S 뒤의 숫자 중 하나 |

`RuleHolder`는 Singleton으로 만들지 않고 생성자로 전달합니다. 실행 시에는 세포들이 하나를 공유하고, 테스트에서는 각각 독립된 객체를 사용할 수 있습니다.

대안 비교와 선택 근거는 **[ADR 001 — 규칙 전달 방식](docs/decisions/001-규칙-전달-방식.md)**에 정리했습니다.

<details>
<summary>규칙 선택 기능의 변경 범위</summary>

- **추가:** `Rule`, `ConwayRule`, `HighLifeRule`, `BirthSurvivalRule`, `RuleHolder`
- **수정:** `Resident`, `Universe`, `Neighborhood` (정지한 판 문제 수정, [ADR 002](docs/decisions/002-정지한-판-건너뛰기.md))
- **고치지 않은 클래스:** `Cell`, `Clock`

</details>

### 결말 예측 · 상태 표시

현재 판과 규칙을 함께 읽어 둔 뒤, 별도 작업 스레드에서 500세대를 한도로 결말을 계산합니다. 실제 판과 예측기는 같은 `Rule` 인터페이스를 사용합니다.

창 아래 상태 표시는 두 줄입니다. **윗줄에는 세대 수·살아 있는 세포 수·현재 규칙**, **아랫줄에는 예측한 결말**을 표시합니다. 결말은 글자색으로도 구분합니다.

| 판정 | 의미 | 화면 표시 예시 | 글자색 |
| :--- | :--- | :--- | :--- |
| 소멸 | 빈 판이 되고 다음 세대에도 비어 있음 | `extinct` | 빨강 |
| 정지 | 직전 세대와 같은 배치 | `still` | 파랑 |
| 반복 | 이전에 나온 배치가 다시 나타남 | `repeating (period 2)` | 초록 |
| 미확정 | 500세대까지 돌렸지만 결말을 확인하지 못함 | `undecided within 500 generations` | 회색 |

계산 중에는 `calculating...`을 회색으로 표시합니다. 소멸·정지·반복에 아직 도달하지 않았다면 남은 세대 수도 보여 줍니다. 메인 판의 클릭·드래그·되돌리기·Clear·Load 또는 메인 규칙 변경 시 다시 예측하며, 이전 요청의 결과는 화면에 반영하지 않습니다.

단독 모드에서는 메인 판이 예측한 소멸·정지 세대에 도달하면 시계를 멈춥니다. 비교 모드에서는 오른쪽 판도 연속한 두 세대에서 같은 배치가 됐을 때 멈춥니다. 따라서 왼쪽이 먼저 소멸해도 오른쪽이 변하는 동안에는 자동 진행이 이어집니다. 메인 판의 예측이 반복·미확정이거나 계산 중일 때도 진행합니다. 미확정이면 판이나 규칙을 바꿀 때 다시 예측합니다. 자동 정지 뒤에도 `Tick (Single Step)`으로 한 세대씩 진행할 수 있습니다.

Glider처럼 자리만 옮겨 가는 모양을 "이동"으로 따로 알려 주지는 않습니다. 그런 모양도 다른 배치와 똑같이 한도(500세대)까지 미리 돌려서 예측하고, 그 안에 소멸·정지·반복을 확인하지 못하면 미확정으로 표시합니다. 검토한 내용은 [확장 2 문서](docs/features/확장2-결말-예측.md)의 한계 절에 있습니다.

설계와 대안 비교는 [ADR 003 — 판을 미리 돌리는 방법](docs/decisions/003-판을-미리-돌리는-방법.md), [ADR 004 — 규칙 변경 알림](docs/decisions/004-규칙이-바뀌면-다시-예측하게-하는-방법.md), [ADR 005 — 예측의 입력과 계산](docs/decisions/005-예측의-입력과-계산을-다루는-방법.md)에 정리했습니다.

<details>
<summary>결말 예측과 상태 표시의 변경 범위</summary>

- **추가:** `Generation`, `EndingPredictor`, `Ending`, `LiveCellCollector`, `PredictionRequest`, `PredictionWorker`, `StatusLine`
- **수정:** `Universe` (예측 요청, 상태 갱신, 자동 정지), `Life` (상태 표시줄 배치), `Resident` (`transition()` 반환값 수정)
- **규칙 이름 표시:** `ConwayRule`, `HighLifeRule`, `BirthSurvivalRule`에 `toString()` 추가

</details>

## 테스트

**JUnit 테스트 25개 클래스, 147개 테스트 통과(실패·오류·건너뜀 0).** E5~E8을 포함한 로컬 코드 `ed6a6be` 기준입니다.

- 구조 변경 전에 작성한 `ResidentTest` 9개가 수정 없이 통과합니다.
- 판 전체 테스트는 실제 64×64 판에서 여러 세대의 결과를 확인합니다.
- `B0`를 포함한 직접 입력 규칙에서도 예측용 세대 계산과 실제 판의 결과를 비교합니다.
- E5~E8에서는 드래그 경로와 한 번의 복원, 그래프의 기간·축 동기화, 두 보드의 독립적인 진행과 규칙 선택을 검증합니다.
- 테스트 실행 후 HTML 리포트: `build/reports/tests/test/index.html`

<details>
<summary>화면에서 규칙 차이를 확인하는 방법</summary>

빈 판의 중앙에 가로 3칸을 한 줄씩 드래그해 놓습니다. 두 줄 사이에 빈 줄 하나를 둡니다. `COMPARE`를 열고 왼쪽 Conway, 오른쪽 HighLife로 한 세대를 진행하면 생존 수는 각각 4개와 5개가 됩니다. 가운데 칸은 이웃이 6개여서 HighLife에서만 태어납니다. 한 세대 더 진행하면 왼쪽은 0개, 오른쪽은 3×3의 9개입니다.

</details>

## 문서

보고서에는 E1~E8의 유스케이스, 설계 변경, 테스트 결과, 팀 저장소와 개인 포크의 기여 기록이 담겨 있습니다. [공개 보고서 PDF](docs/Holub-Life-Report.pdf) · [보고서 원본과 빌드 방법](docs/report/)

보고서 4장과 5장은 규칙 선택과 결말 예측의 설계 결정 및 비교 근거를 다룹니다. 5-7절에는 E5~E8에서 판을 편집·복원하고, 두 규칙을 같은 시계로 진행하며 세포 수를 기록하는 구조를 정리했습니다. 초기 설계 결정의 근거 문서는 다음과 같습니다.

| 보고서의 결정 | 내용 | 개발 당시의 기록 |
| :--- | :--- | :--- |
| 4-A | 규칙을 둘 곳 — `Cell`에 드러낼까, `Resident`만 알게 할까 | [ADR 001](docs/decisions/001-규칙-전달-방식.md) |
| 4-B | 규칙 보관함을 건네는 방법 — Singleton인가, 생성자인가 | [ADR 001](docs/decisions/001-규칙-전달-방식.md) |
| 4-C | 정지한 판에서 규칙 변경이 반영되지 않는 문제 | [ADR 002](docs/decisions/002-정지한-판-건너뛰기.md) |
| 5-A | 미리 돌려 볼 계산 — 원본 판을 하나 더 쓸까, 새 클래스를 만들까 | [ADR 003](docs/decisions/003-판을-미리-돌리는-방법.md) |
| 5-B | 규칙 변경 뒤 다시 예측 — 직접 부를까, Observer로 알릴까 | [ADR 004](docs/decisions/004-규칙이-바뀌면-다시-예측하게-하는-방법.md) |
| 5-C | 판을 읽는 락(lock) | [ADR 005](docs/decisions/005-예측의-입력과-계산을-다루는-방법.md) |
| 5-D | 예측 계산을 맡기는 방식 — 작업자 스레드 하나, 기다리는 요청은 최신 것만 | [ADR 005](docs/decisions/005-예측의-입력과-계산을-다루는-방법.md) |
| 5-E | 자동 정지 방식 | [확장 2 문서](docs/features/확장2-결말-예측.md) |

ADR은 결정할 때 쓴 기록이고 보고서는 그것을 정리해 다시 쓴 것입니다. 그래서 대안의 수와 이름이 서로 다른 곳이 있습니다. 예를 들어 ADR 004는 세 방법을 비교하지만 보고서 5-B는 직접 호출과 Observer 두 방법으로 줄여 적었습니다.

`B0/S` 규칙을 넣었을 때 드러난 두 문제(새로 짠 예측기의 실수, 원본 `Resident.transition()`의 반환값)는 보고서 5-5절과 [`docs/findings.md`](docs/findings.md)에 있습니다.

## 프로젝트 구조

```text
holub-life/
├── src/main/java/com/holub/
│   ├── life/             게임·규칙·예측·상태 표시
│   └── ui, io, tools,
│       asynch/           원본 보조 코드
├── src/test/java/com/holub/
│                         JUnit 테스트
└── docs/
    ├── decisions/       설계 결정 기록 (ADR)
    ├── experiments/     실험 코드와 실행 방법
    ├── features/        기능별 설계·구현 기록
    ├── report/          프로젝트 문서(보고서)의 원본과 UML 그림
    └── findings.md      코드 검토와 발견 사항
```

## 개발 방식

- 브랜치에서 작업하고 Pull Request를 통해 머지합니다.
- 새 기능에는 JUnit 테스트를 함께 작성합니다.
- 커밋과 설계 결정 기록에 변경 내용과 이유를 남깁니다.

원본과의 비교 기준은 첫 커밋 `648d9bd`입니다.
