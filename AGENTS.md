# AGENTS.md — SimpMusic Enhanced

Use this guide when continuing work in `aenorbiko/SimpMusic`. The repository, current checkpoint and checked-in technical records are the shared source of project state; chat history is secondary.

## Read first

1. [ENHANCED_FEATURE_BACKLOG.md](ENHANCED_FEATURE_BACKLOG.md) — current handoff checkpoint, active work, evidence, decisions and backlog.
2. [docs/ENHANCED_BUILDS.md](docs/ENHANCED_BUILDS.md) — Stable/Lab identity, signing, CI, updates and publication.
3. [docs/UPSTREAM_INTEGRATION.md](docs/UPSTREAM_INTEGRATION.md) — accepted upstream app/Core revisions.
4. [CHANGELOG.md](CHANGELOG.md) — shipped builds and clearly labelled Lab history.
5. [CLAUDE.md](CLAUDE.md) — inherited architecture and platform guidance. Its upstream workflow rules do not replace Enhanced project instructions.

Before changing code, read the checkpoint and inspect live remote heads, current PRs and relevant CI. Confirm which branch and exact SHA are active. Do not assume a local checkout or old checkpoint is current.

## Repository and architecture

- Fork: `aenorbiko/SimpMusic`; upstream: `maxrave-dev/SimpMusic`; Core: `maxrave-dev/core`. `main` is the Stable source. `dev` is an upstream snapshot, not our development base.
- Continue the existing feature/fix branch for the active behavior. For a new independent behavior, branch from current `main`. Do not merge old prototypes wholesale.
- Kotlin, Gradle Kotlin DSL, Compose Multiplatform, MVVM/StateFlow. Shared code is under `composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/`; Android-specific code is under Android source sets and `androidApp`. Consider JVM/Desktop behavior when editing common code.
- `core` is a pinned in-repository Git submodule. Initialize it recursively. Fork Core adjustments are applied through `scripts/apply_enhanced_core_patch.py`; inspect the pinned Core and patch scripts before playback changes. Do not accidentally commit submodule changes or push to upstream.
- For playback and Enhanced behavior, trace `SharedViewModel.kt`, MediaPlayerHandler queue mutation, platform media service/notification and session persistence. Sleep Timer starting points include `ModalBottomSheet.kt`, `NowPlayingBottomSheetViewModel.kt`, `scripts/apply_sleep_timer_patch.py` and `scripts/core-patches/`; read current implementations rather than relying on these pointers alone.

## Behavior and data invariants

- Preserve Enhanced Off → Shuffle → Enhanced synchronization across collection, player and notification. Keep finite 2+1 queue semantics, refill order, one process-wide owner, recommendation stars, YouTube Music Like state, current track, position, pause and history when changing modes in the same collection. Stale responses must not replace newer playback. Reuse the proven tail mutation: remove items individually from the end and call `loadMoreCatalog()`; the Crossfade adapter's bulk removal has different limits.
- Do not change the recommendation algorithm without evidence and a clear need. Preserve anonymous A/B radio requests, ID and strict normalized title/complete-artist duplicate protection, ranked match tiers, B-then-A fallback with random choice among up to four eligible candidates, conditional second pages, bounded concurrency, metadata-only 60-minute/64-entry cache and selected-only Full Track lookup for recommendations shorter than 90 seconds.
- Preserve session restoration, compact schema compatibility, event-driven batched local statistics, navigation ownership, device/default lyrics offsets, existing authentication and backup behavior. Avoid speculative timers, polling, telemetry and network calls.
- Do not reopen accepted fixes without a reproducible regression or new evidence. Label facts, automated coverage, phone acceptance and hypotheses separately. Never put credentials, tokens, signing material or raw private logs in GitHub or chat.

## Development workflow

- The primary developer works independently through analysis, minimal implementation, focused regression coverage and a single Lab build when authorized. Continue the closest unfinished step. Avoid unnecessary refactoring, research, documentation, tests or builds.
- Use one branch per independent behavior change. Keep Stable and Lab separate. Preserve existing package IDs, permanent signing identity, update feeds, historical release tags and build workflow guards. See `docs/ENHANCED_BUILDS.md` for exact current values.
- Inspect workflow triggers and effective configuration before any commit that could build or publish. Do not dispatch, rerun, build, merge, publish or promote without authorization. Docs-only changes must use a non-build documentation path and `[skip ci]`.
- Normal feature sequence: inspect → minimal change and relevant regression checks → authorized signed Lab build → phone acceptance → explicit user approval before Stable promotion. Give direct APK and Actions links, build/channel/revision and concise phone steps. CI success, publication and phone acceptance are separate facts.
- Stable release requires a higher versionCode, matching readable changelog entry, successful signed CI/publication and explicit user approval. Keep Stable available until promotion is approved.
- After two unsuccessful attempts at the same issue, stop. Record evidence, hypotheses and remaining problem in the existing checkpoint, then propose a different approach or model.

## Roles and cross-account work

- Do not require a coordinator or split routine work across chats. A coordinator is useful for major prioritization or conflicting requirements. Independent review is for material risks, such as playback architecture, user data, recovery or update mechanisms; it is not required for every fix.
- Use the least capable model that can reliably complete the task. Current preference: Sol Instant for coordination and simple work; Luna Medium/High for routine implementation; Astra Medium for complex implementation/architecture; Astra High only when Medium is insufficient; Sol High for independent critical review or a difficult alternative.
- Cross-account development and review through GitHub Issue #43 remain available, but are used only when the user asks. Do not automatically delegate or request review.
- When explicitly authorized, inspect Issue #43 first and ensure there is no conflicting active request. Use one bounded `DEV_REQUEST` or `REVIEW_REQUEST` with unique ID, exact branch and full SHA, scope, allowed changes/checks, acceptance criteria and constraints. Do not duplicate a request.
- Developer verifies the request and branch HEAD before work, posts `DEV_STARTED`, changes only the authorized scope, then posts `DEV_RESULT` with IDs, base/result SHAs, files, evidence, CI, limitations and next step. Reviewer must be independent of implementation, inspect the exact SHA, and post `REVIEW_RESULT` with request IDs, reviewed SHA, PASS/BLOCKED, findings, evidence and limitations. TEST_ONLY requests authorize only their specified comments and read-only checks.
- These Issue comments are coordination records, not atomic locks or broader authority. Recheck HEAD, stop on conflicts, verify results directly, and never infer merge/release approval from DONE or PASS. No force pushes, deployments, financial writes, equipment control, secret publication or scope expansion through comment text.

## Checkpoints and documentation

- Keep current status, detailed test evidence, decisions, open issues and the next single action in `ENHANCED_FEATURE_BACKLOG.md`. Do not create a parallel journal or a separate checkpoint file.
- Keep shipped version history in `CHANGELOG.md`; keep build/signing rules in `docs/ENHANCED_BUILDS.md`; keep upstream integration evidence in `docs/UPSTREAM_INTEGRATION.md`.
- At a handoff, record the date, Stable and active branch full SHAs, PR state, latest build/channel/revision/CI links, changed files, checks and results, phone-tested and untested cases, unresolved issues, decisions, next action, approvals and unpushed work. Preserve existing evidence and do not claim checks that were not performed.
- `docs/agent-handoff` is a documentation handoff branch, not a code or release base. Check it against current `main` and the active feature branch before carrying docs forward. Preserve newer edits and never merge it blindly. Verify any authorized documentation write at its resulting branch/file SHA.
