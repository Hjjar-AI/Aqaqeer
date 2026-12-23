# Baseline Profile generation

Follow [repository rules](../AGENTS.md), [Android implementation rules](../app/AGENTS.md), [pinned build instructions](../docs/build.md). [Performance plan](../docs/plan.md#performance-tooling--planned) owns scope/priorities. Hosted workflow changes: also [CI rules](../.github/AGENTS.md).

- Generation isolated + opt-in; explicit Standard/Demo selectors. Standard journeys for any shipped-to-pharmacies profile. Outside ordinary builds, automatic CI, production signing, release version reservations.
- Deterministic journeys: startup, Home browsing/search, section switching, medication detail (public local or Demo data). Each journey verified to reach intended screen/state before retaining profile.
- Separate authorization for test authoring/packaging/emulator use/workflow dispatch. Authorized hosted run: owned emulator + existing target identity/cleanup rules.
- Intended app artifact verified to contain profile. Generated profile + source/artifact provenance + opt-in regeneration instructions/triggers retained. Completed generation/packaging evidence in [validation](../docs/validation.md).
- Generation/packaging results reported. Speed/timing comparisons separate work; adoption doesn't depend on them (current plan).
