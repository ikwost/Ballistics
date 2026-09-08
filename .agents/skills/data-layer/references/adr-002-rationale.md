Monolithic Android modules lead to slow build times, accidental tight coupling between unrelated features, and lack of clear architectural ownership. A principled multi-module architecture is required to ensure scalable builds and strict interface boundaries.

The codebase is structured into three distinct layers across 22 modules:
- **Application (`1`)**: `:app` (Root DI wiring, `MainActivity`, `AppScreenNavigation`).
- **Core Platform (`7`)**: `:core:common`, `:core:model`, `:core:domain`, `:core:data`, `:core:ui`, `:core:designsystem`, `:core:navigation`.
- **Features (`14 = 7 API + 7 Impl`)**: target, ballistics, favorites, settings, shottimer, hitfactor, sniper.
