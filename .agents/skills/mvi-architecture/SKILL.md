---
name: mvi-architecture
description: Use when changing MVI/UDF state, use-case orchestration, Koin assembly, or module dependency boundaries.
---

# mvi-architecture

Modules: :core:ui, :core:domain, :app

Implementation package: com.eli.ballisticspec. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Architecture contract

- Expose immutable observable UI state and route discrete UI actions through the
  feature's action/use-case boundary. Match its existing StateFlow/stateIn or
  explicit-backing-field pattern; composed state holders are allowed.
- Keep continuous Canvas pan/zoom state local when it does not represent domain
  data. Do not force every frame through the business-action loop.
- Put repository interfaces in core/domain and implementations in core/data.
- Expose feature contracts in feature:<name>:api. Do not introduce a dependency
  from one feature implementation module to another.
- Module ownership defines boundaries; an implementation module need not use an
  .impl Kotlin package. Some feature implementations currently depend on core/data;
  do not describe a stronger boundary as already enforced.
- Use the existing core.model.Result<D,E> (Success/Error) and each contract's error
  type, such as DataError.LocalDatabase or ProfileSaveError. AppResult/AppError
  are not repository APIs.
- Use constructor injection and Koin. Feature Koin modules assemble in AppModule.kt.
  DI creation checks alone do not verify forbidden Gradle dependencies/imports.

## State and failures

Use cases coordinate global unit changes, but current writes are sequential across
repositories. Preserve/report their failure behavior; do not claim cross-store
atomicity. See APP-01/APP-02 in
[implementation status](../../../docs/architecture/implementation-status.md).

## References

- [MVI rationale](references/adr-001-rationale-mvi.md)
- [Module rationale](references/adr-002-rationale.md)
- [Result type](../../../core/model/src/main/java/com/eli/ballisticspec/core/model/Result.kt)
- [Koin assembly](../../../app/src/main/java/com/eli/ballisticspec/AppModule.kt)
