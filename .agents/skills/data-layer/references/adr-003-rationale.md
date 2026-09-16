# Storage rationale

Room and typed JSON DataStore keep saved records and settings available locally.
An active range session also needs temporary state that survives ordinary navigation
without saving an unfinished target summary. The current design splits process-local
calibration from ViewModel-owned target state; it does not guarantee full process-death
recovery. See the [current contract](../SKILL.md) and APP-01/APP-02 in
[implementation status](../../../../docs/architecture/implementation-status.md).

Tradeoff: retaining drafts in memory avoids unintended saves but limits recovery.
Any draft-persistence redesign must define ownership, restore/reset behavior and
failure handling. ML Kit's initial component download is a separate offline prerequisite.
