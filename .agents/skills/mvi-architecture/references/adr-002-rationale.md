# Module rationale

The 22-module layout separates the app assembly, seven shared core modules and seven
feature API/implementation pairs. Public contracts allow the app to compose features
without introducing direct cross-feature implementation dependencies.

More modules require explicit dependency and DI maintenance. Package names are not
module boundaries: some implementations use ui.<feature> rather than .impl packages.
Current feature implementation dependencies on core/data must not be mistaken for
a fully enforced domain-only dependency graph. AppModuleKoinTest verifies DI creation;
review Gradle edges/imports separately. See [llms.txt](../../../../llms.txt).
