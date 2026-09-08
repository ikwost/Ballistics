# Hit Factor Feature Plan & Architecture Specification

```yaml
schema_version: "1.0.0"
feature_name: "Hit Factor Practical Scoring & Tactical Analytics Engine"
target_package: "com.eli.testai.feature.shottimer"
architecture_standard: "MVI + UDF + Clean Architecture (ADR-001 - ADR-008)"
supported_rulebooks: ["IPSC Handgun/Rifle/PCC", "USPSA Handgun/Hit Factor", "IDPA", "Steel Challenge"]
last_updated: "2026-09-01"
```

---

## 1. Executive Summary & Problem Statement

### 1.1 Background & Context
Practical shooting disciplines - most notably **IPSC** (International Practical Shooting Confederation) and **USPSA** (United States Practical Shooting Association) - evaluate shooting performance through **Hit Factor (HF)**, defined mathematically as:
$$\text{Hit Factor} = \frac{\text{Points Earned}}{\text{Time Elapsed (seconds)}} = \frac{\text{Gross Points} - \text{Penalties}}{\text{Stage Time}}$$

In competitive shooting, Hit Factor is the ultimate metric of shooting efficiency. A competitor who shoots all Alpha hits very slowly may achieve a lower Hit Factor than a competitor who shoots slightly faster with a few Charlie hits. Conversely, shooting excessively fast and dropping into Delta or incurring Misses (Mikes) or No-Shoot penalties degrades the Hit Factor catastrophically.

### 1.2 Current State in BallisticSpec
- **Model Layer**: Basic immutable data class [`HitFactorScore`](/core/model/src/main/java/com/eli/testai/core/model/ShotTimerModels.kt#L100-L156) with Minor/Major scoring, hit tallies (A, C, D), penalties (Miss, No-Shoot, Procedural), gross/raw points, accuracy percentage, and elementary break-even time formulas.
- **UI Layer**: Basic bottom sheet [`HitFactorDialog`](/feature/shottimer/impl/src/main/java/com/eli/testai/shottimer/ui/components/HitFactorDialog.kt#L79-L282) providing manual steppers for A/C/D hits and penalties, time adjustments, and basic text-intent sharing.
- **Persistence Gap**: Hit Factor results are strictly ephemeral and are not persisted in Room DB or relationally linked to [`ShotTimerSessionEntity`](/core/data/src/main/java/com/eli/testai/data/entity/ShotTimerEntities.kt#L36-L56) or [`TargetAnalysisEntity`](/core/data/src/main/java/com/eli/testai/data/entity/TargetAnalysisEntity.kt#L6-L33).
- **Target Integration Gap**: Marked bullet impacts on the Target Canvas are not mapped to IPSC/USPSA target zones (A-Zone, C-Zone, D-Zone, No-Shoot).

### 1.3 Target Vision & Goals
Transform BallisticSpec into an **elite, all-in-one practical shooting scoring, match management, and tactical analytics suite**:
1. **Full Relational Persistence (Room DB Migration 6 $\to$ 7)**: Save Hit Factor scores with shot timer sessions, stage profiles, and target photos.
2. **Interactive Tactical Trade-Off Visualizer**: Real-time Compose Canvas curves showing time-versus-points tradeoffs, C-to-A aim delay windows, make-up shot feasibility, and Major vs. Minor power factor deltas.
3. **Target Canvas Auto-Scoring via Homography**: Overlay standard IPSC Metric and USPSA Classic target geometry onto perspective-corrected target photos; auto-classify marked bullet holes into scoring zones using point-in-polygon ray casting.
4. **Multi-Stage Match Simulator**: Log multiple stages, track match points against Stage High Hit Factor (100%), compute cumulative match standings, and evaluate stage consistency.
5. **Pro Export Engine**: Generate graphical match scorecards (PNG/PDF) with split distributions, target impact diagrams, and formatted share sheets.

---

## 2. Mathematical Domain Invariants & Rulebook Specifications

```mermaid
graph TD
    A[Marked Impacts / Manual Input] --> B[Zone Classification: A, C, D, Miss, No-Shoot]
    B --> C[Power Factor Evaluation: Major vs Minor]
    C --> D[Gross Points Calculation]
    B --> E[Penalties Calculation: Misses, No-Shoots, Procedurals]
    D & E --> F[Raw Points = max(0, Gross - Penalties)]
    G[Monotonic Hardware Timer] --> H[Stage Time in Seconds]
    F & H --> I["Hit Factor = Raw Points / Stage Time"]
    I --> J[Tactical Analytics: Break-Even & Make-Up Windows]
    I --> K[Match Points vs Stage High HF]
```

### 2.1 Scoring Matrix by Rulebook & Power Factor

| Zone / Penalty | Minor Power Factor ($PF \ge 125$) | Major Power Factor ($PF \ge 160/165$) | Steel / IDPA Down Points |
| :--- | :--- | :--- | :--- |
| **Alpha (A)** | $+5\text{ pts}$ | $+5\text{ pts}$ | Down $0\text{s}$ (IDPA) / $+5\text{ pts}$ |
| **Charlie (C)** | $+3\text{ pts}$ | $+4\text{ pts}$ | Down $1\text{s}$ (IDPA) / $+3\text{ pts}$ |
| **Delta (D)** | $+1\text{ pt}$ | $+2\text{ pts}$ | Down $3\text{s}$ (IDPA) / $+1\text{ pt}$ |
| **Miss (Mike)** | $-10\text{ pts}$ | $-10\text{ pts}$ | Down $5\text{s}$ / $-10\text{ pts}$ |
| **No-Shoot Target** | $-10\text{ pts}$ (or $-20\text{ pts}$ max per target) | $-10\text{ pts}$ | Down $5\text{s}$ / $-10\text{ pts}$ |
| **Procedural Error** | $-10\text{ pts}$ per infraction | $-10\text{ pts}$ per infraction | $+3.0\text{s}$ penalty (IDPA) |
| **Extra Shot / Hit (Fixed Time)** | $-10\text{ pts}$ per occurrence | $-10\text{ pts}$ per occurrence | Stage DQ / $+3.0\text{s}$ |

### 2.2 Mathematical Formulations

#### 1. Point Aggregation & Floor Invariant
$$\text{Gross Points} = 5 \cdot N_A + P_C(\text{PF}) \cdot N_C + P_D(\text{PF}) \cdot N_D$$
$$\text{Penalties} = 10 \cdot (N_{\text{miss}} + N_{\text{no\_shoot}} + N_{\text{procedural}})$$
$$\text{Raw Points} = \max(0, \text{Gross Points} - \text{Penalties})$$
$$\text{Hit Factor} = \begin{cases} \frac{\text{Raw Points}}{T_{\text{stage}}}, & T_{\text{stage}} > 0.001 \\ 0.0, & T_{\text{stage}} \le 0.001 \end{cases}$$

#### 2. Tactical Break-Even C-to-A Time Window ($\Delta t_{C \to A}$)
How much extra time can a shooter spend refining their sight picture to secure an Alpha instead of a Charlie without lowering their Hit Factor?
$$\Delta t_{C \to A} = \frac{\Delta \text{Points}}{\text{HF}_{\text{current}}} = \frac{P_A - P_C}{\text{HF}_{\text{current}}} = \begin{cases} \frac{2.0}{\text{HF}_{\text{current}}}, & \text{Minor } (5 - 3 = 2\text{ pts}) \\ \frac{1.0}{\text{HF}_{\text{current}}}, & \text{Major } (5 - 4 = 1\text{ pt}) \end{cases}$$

*Tactical Insight*: On a high Hit Factor stage ($\text{HF} = 10.0$), a Minor shooter has only $0.20\text{s}$ to confirm an Alpha; a Major shooter has only $0.10\text{s}$. On a low Hit Factor technical stage ($\text{HF} = 3.0$), the window expands to $0.67\text{s}$ (Minor) and $0.33\text{s}$ (Major), heavily rewarding precision aiming.

#### 3. Miss Make-Up Shot Break-Even Window ($\Delta t_{\text{MakeUp}}$)
If a shooter calls a Miss on a paper target, taking a make-up shot erases the $10\text{ pt}$ penalty and adds $5\text{ pts}$ (assuming an Alpha hit), giving a net $+15\text{ pts}$ gain:
$$\Delta t_{\text{MakeUp}} = \frac{15.0}{\text{HF}_{\text{current}}}$$

*Decision Rule*: If the split/transition time to deliver a make-up shot $t_{\text{shot}} \le \Delta t_{\text{MakeUp}}$, taking the make-up shot **increases** total stage Hit Factor.

#### 4. Match Stage Points & Percentage
Given stage high Hit Factor $\text{HF}_{\text{winner}}$ and maximum available stage points $S_{\text{max}}$:
$$\text{Stage Points}_{\text{competitor}} = S_{\text{max}} \times \left(\frac{\text{HF}_{\text{competitor}}}{\text{HF}_{\text{winner}}}\right)$$
$$\text{Stage Percentage} = \left(\frac{\text{HF}_{\text{competitor}}}{\text{HF}_{\text{winner}}}\right) \times 100\%$$

---

## 3. Database Schema Evolution & Room Migration (v6 $\to$ v7)

```mermaid
erDiagram
    TARGET_ANALYSES ||--o{ SHOT_TIMER_SESSIONS : "fkProfileId / fkTargetAnalysisId"
    SHOT_TIMER_SESSIONS ||--o{ SHOT_RECORDS : "sessionId (CASCADE)"
    SHOT_TIMER_SESSIONS ||--o| HIT_FACTOR_SCORES : "sessionId (CASCADE)"
    HIT_FACTOR_MATCHES ||--o{ HIT_FACTOR_STAGES : "matchId (CASCADE)"
    HIT_FACTOR_STAGES ||--o| HIT_FACTOR_SCORES : "stageId (CASCADE)"

    HIT_FACTOR_SCORES {
        string id PK
        string sessionId FK "Nullable"
        string stageId FK "Nullable"
        string powerFactor "MINOR | MAJOR"
        int aHits
        int cHits
        int dHits
        int misses
        int noShoots
        int procedurals
        double stageTimeSeconds
        double calculatedHitFactor
        int rawPoints
        int maxPoints
        string notes
        int timestampEpochMillis
    }

    HIT_FACTOR_MATCHES {
        string id PK
        string matchName
        string rulebook "IPSC | USPSA | IDPA | STEEL_CHALLENGE"
        string division "OPEN | PRODUCTION | STANDARD | OPTICS | PCC"
        int stageCount
        int timestampEpochMillis
        string notes
    }

    HIT_FACTOR_STAGES {
        string id PK
        string matchId FK
        string stageName
        int stageNumber
        int maxStagePoints
        string scoringType "COMSTOCK | VIRGINIA | FIXED_TIME"
        double stageHighHitFactor
    }
```

### 3.1 Migration 6 $\to$ 7 SQL DDL Specification

```sql
-- Migration 6 -> 7
CREATE TABLE IF NOT EXISTS `hit_factor_scores` (
    `id` TEXT NOT NULL PRIMARY KEY,
    `sessionId` TEXT,
    `stageId` TEXT,
    `powerFactor` TEXT NOT NULL DEFAULT 'MINOR',
    `aHits` INTEGER NOT NULL DEFAULT 0,
    `cHits` INTEGER NOT NULL DEFAULT 0,
    `dHits` INTEGER NOT NULL DEFAULT 0,
    `misses` INTEGER NOT NULL DEFAULT 0,
    `noShoots` INTEGER NOT NULL DEFAULT 0,
    `procedurals` INTEGER NOT NULL DEFAULT 0,
    `stageTimeSeconds` REAL NOT NULL DEFAULT 0.0,
    `calculatedHitFactor` REAL NOT NULL DEFAULT 0.0,
    `rawPoints` INTEGER NOT NULL DEFAULT 0,
    `maxPoints` INTEGER NOT NULL DEFAULT 0,
    `notes` TEXT NOT NULL DEFAULT '',
    `timestampEpochMillis` INTEGER NOT NULL,
    FOREIGN KEY(`sessionId`) REFERENCES `shot_timer_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
    FOREIGN KEY(`stageId`) REFERENCES `hit_factor_stages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS `index_hit_factor_scores_sessionId` ON `hit_factor_scores` (`sessionId`);
CREATE INDEX IF NOT EXISTS `index_hit_factor_scores_stageId` ON `hit_factor_scores` (`stageId`);
CREATE INDEX IF NOT EXISTS `index_hit_factor_scores_timestamp` ON `hit_factor_scores` (`timestampEpochMillis`);

CREATE TABLE IF NOT EXISTS `hit_factor_matches` (
    `id` TEXT NOT NULL PRIMARY KEY,
    `matchName` TEXT NOT NULL,
    `rulebook` TEXT NOT NULL DEFAULT 'USPSA',
    `division` TEXT NOT NULL DEFAULT 'PRODUCTION',
    `stageCount` INTEGER NOT NULL DEFAULT 1,
    `timestampEpochMillis` INTEGER NOT NULL,
    `notes` TEXT NOT NULL DEFAULT ''
);

CREATE INDEX IF NOT EXISTS `index_hit_factor_matches_timestamp` ON `hit_factor_matches` (`timestampEpochMillis`);

CREATE TABLE IF NOT EXISTS `hit_factor_stages` (
    `id` TEXT NOT NULL PRIMARY KEY,
    `matchId` TEXT NOT NULL,
    `stageName` TEXT NOT NULL,
    `stageNumber` INTEGER NOT NULL,
    `maxStagePoints` INTEGER NOT NULL DEFAULT 100,
    `scoringType` TEXT NOT NULL DEFAULT 'COMSTOCK',
    `stageHighHitFactor` REAL NOT NULL DEFAULT 0.0,
    FOREIGN KEY(`matchId`) REFERENCES `hit_factor_matches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS `index_hit_factor_stages_matchId` ON `hit_factor_stages` (`matchId`);
```

---

## 4. Architectural Component Decomposition & Module Boundaries

Following **ADR-002 (Modularization)** and **ADR-001 (MVI & UDF)**:

```
feature/shottimer/
ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ api/
ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ src/main/java/com/eli/testai/shottimer/api/
ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡       ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ ShotTimerNavigation.kt          // Type-safe Navigation 3 routes
ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ impl/
    ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ src/main/java/com/eli/testai/shottimer/
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ data/
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ dao/HitFactorDao.kt         // Room DAO for HitFactor scores & matches
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ repository/OfflineFirstHitFactorRepository.kt
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ domain/
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ model/                      // Match & Stage domain entities
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ usecase/
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡       ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ CalculateHitFactorUseCase.kt
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡       ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ CalculateTacticalBreakEvenUseCase.kt
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡       ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ ClassifyTargetZoneImpactsUseCase.kt
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡       ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ CalculateMatchStandingsUseCase.kt
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡       ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ SaveHitFactorScoreUseCase.kt
        ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ ui/
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ HitFactorViewModel.kt       // Strict MVI state holder
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ HitFactorUiState.kt         // Immutable UiState & UiAction
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ components/
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ HitFactorDialog.kt      // Enhanced interactive bottom sheet
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ HitFactorHeroCard.kt    // High-visibility M3 score summary
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ HitFactorTacticalGraph.kt // Canvas-drawn trade-off curves
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ HitFactorMatchStageCard.kt // Match stage breakdown
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡   ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ HitFactorZonePicker.kt  // Tactical zone hit buttons
            ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ match/
                ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã¢â‚¬Â¦ÃƒÂ¢Ã¢â€šÂ¬Ã…â€œÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ MatchScoringScreen.kt   // Full-screen multi-stage match hub
                ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚ÂÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ MatchScoringViewModel.kt
```

### 4.1 Domain Use Cases Contracts

#### `CalculateHitFactorUseCase`
```kotlin
class CalculateHitFactorUseCase {
    operator fun invoke(
        powerFactor: ScoringPowerFactor,
        aHits: Int,
        cHits: Int,
        dHits: Int,
        misses: Int,
        noShoots: Int,
        procedurals: Int,
        stageTimeSeconds: Double
    ): HitFactorScore
}
```

#### `CalculateTacticalBreakEvenUseCase`
```kotlin
data class TacticalBreakEvenAnalysis(
    val hitFactor: Double,
    val powerFactor: ScoringPowerFactor,
    val cToABreakEvenSeconds: Double,
    val dToABreakEvenSeconds: Double,
    val missMakeupBreakEvenSeconds: Double,
    val penaltyEraseBreakEvenSeconds: Double,
    val majorVsMinorDeltaPoints: Int,
    val majorVsMinorDeltaHitFactor: Double,
    val tradeOffCurvePoints: List<Pair<Double, Double>> // (Time Delta, Projected HF)
)

class CalculateTacticalBreakEvenUseCase {
    operator fun invoke(score: HitFactorScore): TacticalBreakEvenAnalysis
}
```

#### `ClassifyTargetZoneImpactsUseCase`
```kotlin
enum class TargetZone { ALPHA, CHARLIE, DELTA, NO_SHOOT, MISS }

data class TargetImpactClassification(
    val shotId: String,
    val normalizedPosition: Offset, // [0.0, 1.0] Canvas coordinates
    val classifiedZone: TargetZone,
    val confidence: Float
)

class ClassifyTargetZoneImpactsUseCase {
    operator fun invoke(
        targetGeometry: TargetTemplateGeometry,
        bulletImpacts: List<BulletImpact>
    ): List<TargetImpactClassification>
}
```

---

## 5. Target Canvas CV & Homography Target Zone Geometry

In practical shooting, targets are standardized:
1. **IPSC Metric Target**: Rectangular head ($15\times 15\text{ cm}$), A-Zone torso ($15\times 32.5\text{ cm}$), C-Zone surround, D-Zone exterior.
2. **USPSA Classic Target**: Octagonal metric target with upper A-zone and lower center A-zone ($6\times 11\text{ in}$).

```mermaid
graph LR
    A[Target Photograph] --> B[Perspective Homography Warp ADR-005]
    B --> C[Normalized Target Grid 0.0 - 1.0]
    C --> D[IPSC / USPSA Polygon Overlay]
    D --> E[Point-in-Polygon Ray Casting]
    E --> F[Automatic A/C/D/Miss Hit Counts]
    F --> G[Direct Feed to HitFactorScore]
```

### 5.1 Normalized Polygon Coordinate Definitions
All polygon vertices are defined in unit coordinate space $[0.0, 1.0]$ after quadrilateral perspective crop ([ADR-005](/docs/architecture/ADR-005-target-canvas-coordinates.md)):

```kotlin
data class TargetTemplateGeometry(
    val templateName: String,
    val headAlphaPolygon: List<Offset>,
    val torsoAlphaPolygon: List<Offset>,
    val charliePolygon: List<Offset>,
    val deltaPolygon: List<Offset>,
    val noShootPolygon: List<Offset>? = null
)
```

### 5.2 Point-in-Polygon Ray-Casting Algorithm
```kotlin
fun isPointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
    var inside = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        val intersect = ((yi > point.y) != (yj > point.y)) &&
                (point.x < (xj - xi) * (point.y - yi) / (yj - yi) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}
```

---

## 6. UI / UX Design & Jetpack Compose Material 3 Specification

### 6.1 Screen & Dialog Architecture

```mermaid
graph TD
    A[Shot Timer Screen] -->|Tap Balance Icon| B[Hit Factor Scoring Sheet / Screen]
    A -->|Stop Drill| C[Automatic Prompt: Score Stage]
    B --> D[Hero Score Card: HF 8.4215]
    B --> E[Power Factor Toggle: Minor / Major]
    B --> F[Direct Stage Time Input & Quick Chips]
    B --> G[Tactical Target Hit Counter: A/C/D]
    B --> H[Penalties & Procedurals Steppers]
    B --> I[Tactical Break-Even Canvas Visualizer]
    B --> J[Save to Session / Attach to Target Photo]
    B --> K[Share / Export Graphic Scorecard]
```

### 6.2 Visual Design System Components

#### 1. Hero Score Card (`HitFactorHeroCard`)
- **Large Monospace Typography**: Jetpack Compose `MaterialTheme.typography.headlineLarge` ($38\text{sp}$), Bold Black weight.
- **Dynamic Color Tinting**:
  - Elite HF ($\ge 9.0$): Green Container (`colorScheme.primaryContainer`)
  - Solid HF ($5.0 - 8.9$): Blue Container (`colorScheme.secondaryContainer`)
  - Low HF ($< 5.0$ or $>0$ misses): Tonal Amber/Red Container (`colorScheme.errorContainer`)
- **Metric Badges**: Points fraction (`85/100 pts`), Stage Time (`10.12s`), Accuracy (`94.4%`), Power Factor (`MAJOR`).

#### 2. Tactical Trade-Off Graph (`HitFactorTacticalGraph`)
- **Jetpack Compose `Canvas` with `drawWithCache`**:
  - Curves plotted:
    - Blue line: Net Hit Factor vs. Aiming Time confirmed ($\pm 1.0\text{s}$).
    - Red dashed marker: Current Hit Factor operating point.
    - Yellow vertical bar: Break-even C-to-A confirmation window ($\Delta t_{C \to A}$).
    - Green vertical bar: Break-even make-up shot window ($\Delta t_{\text{MakeUp}}$).
- **Interactive Scrubber / Touch Handle**: Draggable vertical line allowing shooters to simulate: *"What if I shot this $0.5\text{s}$ faster with 2 CharliesÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â*

#### 3. Outdoor High-Visibility & Glove Optimization
- **Minimum 48dp Touch Targets** on all increment/decrement steppers (`minimumInteractiveComponentSize()`).
- **Tactile Haptic Feedback**: `HapticFeedbackType.TextHandleMove` on stepper taps, `HapticFeedbackType.LongPress` on reset.
- **High-Contrast Dark Mode & Full Sun Sunlight Mode**: Enforcing WCAG AAA 7:1 contrast ratio for bright range environments.

---

## 7. MVI State Machine Specification

```kotlin
// Immutable UI State
sealed interface HitFactorUiState {
    data object Loading : HitFactorUiState

    data class Ready(
        val score: HitFactorScore,
        val tacticalAnalysis: TacticalBreakEvenAnalysis,
        val initialShotsFromTimer: Int,
        val timerSessionId: String?,
        val targetAnalysisId: String?,
        val isTacticalExpanded: Boolean = false,
        val isSaving: Boolean = false,
        val saveSuccess: Boolean = false,
        val matchContext: MatchScoringContext? = null
    ) : HitFactorUiState
}

// User Actions
sealed interface HitFactorUiAction {
    data class SetPowerFactor(val powerFactor: ScoringPowerFactor) : HitFactorUiAction
    data class UpdateStageTime(val timeSeconds: Double) : HitFactorUiAction
    data object IncrementAlpha : HitFactorUiAction
    data object DecrementAlpha : HitFactorUiAction
    data object IncrementCharlie : HitFactorUiAction
    data object DecrementCharlie : HitFactorUiAction
    data object IncrementDelta : HitFactorUiAction
    data object DecrementDelta : HitFactorUiAction
    data object IncrementMiss : HitFactorUiAction
    data object DecrementMiss : HitFactorUiAction
    data object IncrementNoShoot : HitFactorUiAction
    data object DecrementNoShoot : HitFactorUiAction
    data object IncrementProcedural : HitFactorUiAction
    data object DecrementProcedural : HitFactorUiAction
    data object ResetScores : HitFactorUiAction
    data object ToggleTacticalSection : HitFactorUiAction
    data class SaveScore(val notes: String) : HitFactorUiAction
    data object ShareScorecard : HitFactorUiAction
}
```

---

## 8. AGENTS.md View Hierarchy & Accessibility Harness

| Machine Identifier / Resource Key | Semantic Context (`contentDescription` / Text) | Action / Target |
| :--- | :--- | :--- |
| `hf_hero_score_card` | `Hit Factor: {score}` | Hero score display card |
| `hf_power_factor_minor` | `Minor Power Factor` | Selects Minor scoring (5/3/1) |
| `hf_power_factor_major` | `Major Power Factor` | Selects Major scoring (5/4/2) |
| `hf_input_stage_time` | `Stage Time (seconds)` | Direct numeric input field |
| `hf_btn_add_time_tenth` | `Add 0.1s` | Increases stage time by $0.10\text{s}$ |
| `hf_btn_sub_time_tenth` | `Subtract 0.1s` | Decreases stage time by $0.10\text{s}$ |
| `hf_btn_inc_alpha` | `Add Alpha hit` | Increments A count ($+5\text{ pts}$) |
| `hf_btn_dec_alpha` | `Remove Alpha hit` | Decrements A count |
| `hf_btn_inc_charlie` | `Add Charlie hit` | Increments C count ($+3/+4\text{ pts}$) |
| `hf_btn_dec_charlie` | `Remove Charlie hit` | Decrements C count |
| `hf_btn_inc_delta` | `Add Delta hit` | Increments D count ($+1/+2\text{ pts}$) |
| `hf_btn_dec_delta` | `Remove Delta hit` | Decrements D count |
| `hf_btn_inc_miss` | `Add Miss penalty` | Increments Miss count ($-10\text{ pts}$) |
| `hf_btn_dec_miss` | `Remove Miss penalty` | Decrements Miss count |
| `hf_btn_inc_noshoot` | `Add No-Shoot penalty` | Increments No-Shoot count ($-10\text{ pts}$) |
| `hf_btn_dec_noshoot` | `Remove No-Shoot penalty` | Decrements No-Shoot count |
| `hf_btn_inc_procedural` | `Add Procedural penalty` | Increments Procedural count ($-10\text{ pts}$) |
| `hf_btn_dec_procedural` | `Remove Procedural penalty` | Decrements Procedural count |
| `hf_tactical_graph` | `Tactical Trade-Off Visualizer` | Interactive canvas graph |
| `hf_btn_save_score` | `Save Hit Factor Score` | Commits score record to Room DB |
| `hf_btn_share_scorecard` | `Share Scorecard` | Dispatches formatted share intent |

---

## 9. Comprehensive Testing & Verification Plan

```mermaid
graph TD
    A[Test Harness Matrix] --> B[Unit & Domain Tests]
    A --> C[Room Migration Tests]
    A --> D[Compose UI & Screenshot Tests]
    A --> E[Integration & End-to-End Tests]

    B --> B1[HitFactorScoreTest: Major/Minor arithmetic]
    B --> B2[TacticalBreakEvenTest: Time window algebra]
    B --> B3[PointInPolygonTest: Target zone ray-casting]

    C --> C1[MigrationTestHelper: v6 to v7 schema integrity]
    C --> C2[Cascade Delete Verification: Session -> Score]

    D --> D1[HitFactorDialogTest: Steppers, A11y, Haptics]
    D --> D2[TacticalGraphCanvasTest: Render & Scrubber]

    E --> E1[End-to-End Drill -> Stop -> Score -> Save Flow]
```

### 9.1 Unit Test Coverage Target Matrix
1. **Mathematical Edge Cases**:
   - Zero stage time ($T = 0.00\text{s}$) $\implies \text{HF} = 0.0$ (no `DivideByZeroException` / `NaN`).
   - Extreme penalties exceeding gross points ($10\text{ Gross} - 30\text{ Penalties} = -20$) $\implies$ Floored at $0\text{ pts}$, $\text{HF} = 0.0$.
   - Major vs Minor score parity under all-Alpha strings ($N_A = 20, N_C = 0, N_D = 0 \implies 100\text{ pts}$ on both).
   - High Hit Factor sprint ($2.15\text{s}, 30\text{ pts} \implies \text{HF} = 13.9535$, $\Delta t_{C \to A} = 0.143\text{s}$).
2. **Room Migration 6 $\to$ 7**:
   - `MigrationTestHelper` verifying schema upgrade without data loss from pre-existing shot timer sessions.
   - Foreign key integrity (`ON DELETE CASCADE` from `shot_timer_sessions`).
3. **Compose UI Tests**:
   - Verify all buttons satisfy 48x48dp minimum clickable bounds.
   - Verify `contentDescription` on all steppers and sliders.
   - Verify live TalkBack accessibility announcements upon score increment.

---

## 10. Phased Implementation Roadmap & Milestones

### Phase 1: Core Domain & Data Layer Persistence (Target: Sprint 1)
- [ ] Implement `HitFactorEntity`, `HitFactorMatchEntity`, `HitFactorStageEntity` in `core:data`.
- [ ] Implement Room `MIGRATION_6_7` in [`TargetDatabase.kt`](/core/data/src/main/java/com/eli/testai/data/database/TargetDatabase.kt) with unit test coverage via `MigrationTestHelper`.
- [ ] Implement `HitFactorDao` and `OfflineFirstHitFactorRepository`.
- [ ] Implement domain use cases: `CalculateHitFactorUseCase`, `CalculateTacticalBreakEvenUseCase`, `SaveHitFactorScoreUseCase`.
- [ ] Expand unit test suite in `HitFactorScoreTest.kt`.

### Phase 2: Enhanced UI, Direct Timer Integration & Tactical Visualizer (Target: Sprint 2)
- [ ] Upgrade [`HitFactorDialog.kt`](/feature/shottimer/impl/src/main/java/com/eli/testai/shottimer/ui/components/HitFactorDialog.kt) to full MVI state pattern with `HitFactorViewModel`.
- [ ] Implement `HitFactorTacticalGraph` Canvas component with live trade-off curve plotting.
- [ ] Wire `HitFactorScore` auto-population directly upon `TimerState.Stopped` in [`ShotTimerScreen.kt`](/feature/shottimer/impl/src/main/java/com/eli/testai/shottimer/ui/ShotTimerScreen.kt).
- [ ] Add Save button committing the score to Room DB associated with the active session.
- [ ] Add Hit Factor badge to [`ShotTimerHistoryScreen.kt`](/feature/shottimer/impl/src/main/java/com/eli/testai/shottimer/ui/history/ShotTimerHistoryScreen.kt).

### Phase 3: Target Canvas IPSC/USPSA Zone Scoring & CV (Target: Sprint 3)
- [ ] Define standardized IPSC Metric & USPSA Classic target polygon geometries in normalized $[0.0, 1.0]$ coordinate space.
- [ ] Implement `ClassifyTargetZoneImpactsUseCase` using point-in-polygon ray casting.
- [ ] Add "IPSC / USPSA Scoring Overlay" mode to Target Analysis Canvas.
- [ ] Enable one-tap auto-scoring from marked target holes directly into Hit Factor scoring.

### Phase 4: Multi-Stage Match Scoring & Share/Export Engine (Target: Sprint 4)
- [ ] Implement `MatchScoringScreen` and `MatchScoringViewModel` for multi-stage match logging.
- [ ] Implement Stage High Hit Factor comparison and match percentage rankings.
- [ ] Implement `ExportHitFactorScorecardUseCase` generating high-resolution graphical scorecards (PNG/PDF).
- [ ] Update [AGENTS.md](/AGENTS.md) and [llms.txt](/llms.txt) with new semantic IDs and navigation routes.
