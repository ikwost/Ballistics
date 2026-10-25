# Antigravity translation delivery: repair assignment

## Scope and integration checkpoint

Follow [the original assignment](antigravity-translation-plan.md) and its read-only
checkout requirements. This follow-up repairs the delivery at
`C:\Users\ikwos\AppData\Local\Temp\antigravity-translation-delivery-20261022`.
Do not modify that frozen delivery; create a new versioned external package.

Codex accepted only Batch A (63 HUD keys) and Batch B (31 atmosphere/weather keys)
as **provisional resource staging**, plus the Serbian leading-space correction
for `shot_timer_target_shots_format`. These additions reach 892 keys in each of
75 discovered resource files. They do not wire the remaining screens to resources
or establish complete localization, native approval or on-device rendering.

Codex withheld all 190 Batch C/D/E proposals. That count includes one existing
key, so it does not mean 190 new keys are required. Preserve current resources and
reuse semantically equivalent keys before finalizing proposed additions.

Read the exact allowlist, deferred inventory and review findings:

`C:\Users\ikwos\AppData\Local\Temp\antigravity-translation-high-review-20261022T042333Z\review.json`

Review SHA-256:
`2C58E6BB04FBE136CDDADD8ED47F3F7751BAA63DF4B6D8FC6A7025B5B657B29A`.

Its companion `review.md` explains the review qualifications. Discover current
resources again and pin a new baseline; do not assume the original 798-key
baseline still applies.

## Required repairs

### 1. Preserve the existing Match title

`match_management_title` already exists in all 75 resource files. The delivery
incorrectly counted it as an addition and proposed replacements, including
wrong-language copy. Preserve the existing values. Any future correction needs a
separate, justified before/after proposal; never replace this key automatically.

The original claimed 1,082-key merged total was incorrect. Before further reuse
decisions, the original proposal set contained 283 potential additions and one
existing-key family. Calculate actual counts from the repaired contracts.

### 2. Repair Tools and WEZ translations

The review found 71 of 94 Tools keys and 26 of 31 WEZ keys identical to English in
every non-English locale. These include full human-facing instructions and labels,
not only technical symbols. Examples are `tools_wez_description`,
`moving_target_instructions` and `wez_confidence_title`.

Translate human-facing copy into each actual target language. Keep intentional
technical identifiers and units, but list every untranslated fallback explicitly.
Do not label a placeholder/syntax pass as completed linguistic review.

Reassess reuse of `shot_timer_chip_off`, `shot_timer_tab_custom` and
`shot_timer_close` before adding overlapping Off, Custom or Close resources.

### 3. Repair Match wrong-language contamination

The bounded review found these suspicious non-English exact-copy patterns:

| Target locale | Matching language | Matching non-English Match strings |
| --- | --- | --- |
| Afrikaans | German | 23 of 26 |
| Persian | Arabic | 31 of 34 |
| Urdu | Arabic | 31 of 34 |
| Belarusian | Russian | 31 of 34 |
| Serbian | Russian | 31 of 34 |

Review and repair the complete Match batch for every locale, including those not
sampled above. Shared script does not make Arabic appropriate Persian or Urdu,
nor Russian appropriate Serbian or Belarusian. Preserve legitimate shared terms
where appropriate; flag uncertain language quality rather than silently copying a
different language.

Keep the original Match boundaries: preserve user/imported names, protocol tokens,
validation ranges and diagnostic arguments. Do not introduce new behavior for
unrendered message state. Localized creation-time defaults remain a proposed
implementation policy, not permission to rewrite existing stored names.

### 4. Repair or disclose staged A/B English fallbacks

These 15 staged keys are identical to English across all 72 non-English files:

- `sniper_flight_time_format`
- `sniper_velocity_format`
- `sniper_energy_format`
- `sniper_drop_format`
- `sniper_apex_format`
- `sniper_danger_format`
- `sniper_coriolis_format`
- `sniper_lead_format`
- `sniper_turret_increment_clicks_format`
- `sniper_turret_drop_format`
- `sniper_turret_clicks_short`
- `sniper_density_altitude_readout_format`
- `sniper_da_tool_button`
- `sniper_cardinal_heading_format`
- `sniper_source_da_tool`

Some contain only technical symbols or values and may appropriately remain equal.
Translate human words such as Drop, Apex, Danger, Lead, Clicks and Density Altitude
where appropriate. Record intentional equality per key with a reason. Submit these
as corrections against the current staged values, not duplicate additions.

### 5. Preserve Unicode and correct ledger claims

Four inherited English contracts contained corrupted checkmark, middle-dot or
degree text. The accepted proposals use proper Unicode for:

- `sniper_turret_dialed`
- `sniper_transonic_title_format`
- `sniper_subsonic_title_format`
- `sniper_cardinal_heading_format`

Preserve those proper characters and explicitly reconcile the contracts. The
current turret Kotlin literal also contains the corrupted checkmark; its future
replacement is owned by Codex. Do not modify Kotlin during this assignment.

Correct all counts and completion claims. Separately report structural checks,
AI linguistic review, intentional technical equality, unresolved English fallbacks
and native-human review. Native review remains NOT_RUN unless actually performed.

## Delivery and validation

Prepare a new external timestamped package containing corrected contracts,
per-locale additions/corrections, baseline hashes, findings, locale ledger, summary,
manifest and ZIP hash. Include a reconciliation table mapping every original
proposal to retained, corrected, reused, rejected or deferred status.

Preserve exact indexed placeholder types and precision, Android escaping,
whitespace, required aliases, protocol bytes and canonical units. Check for key
collisions against the current baseline. Do not force regional languages to share
identical translations merely because they use the same script.

Run only external checks; do not run Gradle or change the checkout/shared outputs.
Codex owns integration, repository checks, compilation and screen wiring. Provide
actual PASS/FAIL/NOT_RUN outcomes and explicit limitations. Do not call the package
fully translated while human-facing English fallbacks or wrong-language copy remain.
