# ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine

## Status
**ACCEPTED** (2026-09-07)

---

## Context & Problem Statement
Practical shooting disciplines—most notably IPSC (International Practical Shooting Confederation) and USPSA (United States Practical Shooting Association)—evaluate shooter performance through **Hit Factor (HF)**, defined mathematically as:
$$\text{Hit Factor} = \frac{\text{Points Earned}}{\text{Time Elapsed (seconds)}} = \frac{\text{Gross Points} - \text{Penalties}}{\text{Stage Time}}$$

In competitive shooting, Hit Factor is the ultimate metric of shooting efficiency. A competitor who shoots all Alpha hits very slowly may achieve a lower Hit Factor than a competitor who shoots slightly faster with a few Charlie hits. Conversely, shooting excessively fast and dropping into Delta or incurring Misses (Mikes) or No-Shoot penalties degrades the Hit Factor catastrophically.

Prior issues in BallisticSpec:
1. **Scoring Inconsistencies**: Ad-hoc implementations risked negative points or division by zero when stage time is zero.
2. **Lack of Tactical Break-Even Insights**: Shooters had no mathematical guidance on whether taking an extra split fraction to secure an Alpha over a Charlie or taking a make-up shot on a called miss would improve or degrade their stage Hit Factor.
3. **Multi-Module Isolation**: Hit Factor calculations must be decoupled from the UI and available to both the Shot Timer history and target canvas auto-scoring.

---

## Architectural Decisions & Invariants

### 1. Scoring Matrix & Power Factor Rules
Points and penalties are strictly evaluated according to standard rulebooks:

| Zone / Penalty | Minor Power Factor ($PF \ge 125$) | Major Power Factor ($PF \ge 160/165$) |
| :--- | :--- | :--- |
| **Alpha (A)** | $+5\text{ pts}$ | $+5\text{ pts}$ |
| **Charlie (C)** | $+3\text{ pts}$ | $+4\text{ pts}$ |
| **Delta (D)** | $+1\text{ pt}$ | $+2\text{ pts}$ |
| **Miss (Mike)** | $-10\text{ pts}$ | $-10\text{ pts}$ |
| **No-Shoot Target** | $-10\text{ pts}$ | $-10\text{ pts}$ |
| **Procedural Error** | $-10\text{ pts}$ | $-10\text{ pts}$ |

### 2. Mathematical Domain Invariants ([`HitFactorScore.kt`](../../core/model/src/main/java/com/eli/testai/core/model/HitFactorModels.kt))
- **Gross Points**:
  $$\text{Gross Points} = 5 \cdot N_A + P_C(\text{PF}) \cdot N_C + P_D(\text{PF}) \cdot N_D$$
- **Penalties**:
  $$\text{Penalties} = 10 \cdot (N_{\text{miss}} + N_{\text{no\_shoot}} + N_{\text{procedural}})$$
- **Non-Negative Points Floor**:
  $$\text{Raw Points} = \max(0, \text{Gross Points} - \text{Penalties})$$
- **Hit Factor & Time Floor**:
  $$\text{Hit Factor} = \begin{cases} \frac{\text{Raw Points}}{T_{\text{stage}}}, & T_{\text{stage}} > 0.001\text{ s} \\ 0.0, & T_{\text{stage}} \le 0.001\text{ s} \end{cases}$$

### 3. Tactical Break-Even Analysis ([`HitFactorUseCases.kt`](../../core/domain/src/main/java/com/eli/testai/domain/usecase/HitFactorUseCases.kt))
- **C-to-A Aim Delay Window ($\Delta t_{C \to A}$)**:
  How much additional time a shooter can spend refining their sight picture to secure an Alpha instead of a Charlie without lowering their overall stage Hit Factor:
  $$\Delta t_{C \to A} = \frac{\Delta \text{Points}}{\text{HF}} = \begin{cases} \frac{2.0}{\text{HF}}, & \text{Minor } (5 - 3 = 2\text{ pts}) \\ \frac{1.0}{\text{HF}}, & \text{Major } (5 - 4 = 1\text{ pt}) \end{cases}$$
- **Miss Make-Up Shot Break-Even Window ($\Delta t_{\text{MakeUp}}$)**:
  If a shooter calls a miss, taking a make-up shot erases the $10\text{ pt}$ penalty and adds $5\text{ pts}$ (assuming an Alpha hit), giving a net $+15\text{ pts}$ gain:
  $$\Delta t_{\text{MakeUp}} = \frac{15.0}{\text{HF}}$$
  If the transition and split time to deliver the make-up shot $t_{\text{shot}} \le \Delta t_{\text{MakeUp}}$, taking the shot increases the overall stage Hit Factor.

### 4. MVI UI Architecture in `:feature:hitfactor`
- **Navigation Contract**: [`AppDestinations.HitFactor(initialTimeSeconds, initialShotsCount, sessionId)`](../../app/src/main/java/com/eli/testai/ui/navigation/AppScreenNavigation.kt) allows launching directly from the Shot Timer or Shot Timer History with pre-populated time and shot count.
- **State Encapsulation**: [`HitFactorUiState`](../../feature/hitfactor/impl/src/main/java/com/eli/testai/feature/hitfactor/ui/HitFactorUiState.kt) exposes immutable `HitFactorScore` and break-even metrics.
- **Single Entry Point**: [`HitFactorViewModel.onAction(action)`](../../feature/hitfactor/impl/src/main/java/com/eli/testai/feature/hitfactor/ui/HitFactorViewModel.kt) dispatches actions through `CalculateHitFactorUseCase` and `CalculateTacticalBreakEvenUseCase`.

---

## Consequences & Verification
- **Zero Division Crashes**: Stage time <= 0.001s safely outputs 0.0 HF.
- **Domain Independence**: All mathematical logic is located in `:core:model` and `:core:domain` with 100% unit test coverage via [`HitFactorScoreTest.kt`](../../core/model/src/test/java/com/eli/testai/core/model/HitFactorScoreTest.kt) and [`HitFactorViewModelTest.kt`](../../feature/hitfactor/impl/src/test/java/com/eli/testai/feature/hitfactor/ui/HitFactorViewModelTest.kt).
