# SimpMusic Enhanced — What's New

SimpMusic Enhanced is a community fork of [the original SimpMusic](https://github.com/maxrave-dev/SimpMusic). It keeps the original music player and adds an optional **Enhanced 2+1** listening mode, improvements to the player and notifications, and other usability changes.

**This is the changelog for the Enhanced fork**, not the upstream SimpMusic release history. Changes below are listed by *our Android build number and build label*, not only by upstream's version name. Each new stable build should get a new entry here.

**Latest stable APK:** [Download SimpMusic Enhanced](https://github.com/aenorbiko/SimpMusic/releases/download/enhanced-latest/SimpMusic-Enhanced-arm64.apk)  
**Source:** [aenorbiko/SimpMusic](https://github.com/aenorbiko/SimpMusic)  
**Experimental builds:** [GitHub Releases](https://github.com/aenorbiko/SimpMusic/releases) (not all experiments are included in Stable)

## How is Enhanced different from the original SimpMusic?

- **Enhanced 2+1 shuffle:** play two songs from your own selected collection, followed by one YouTube Music radio recommendation. It uses radio suggestions for both source songs when deciding what to play.
- **Works with collections:** Liked Music, YouTube playlists, albums, local playlists and supported library lists.
- **One three-state shuffle control:** Off → Shuffle → Enhanced. The main player, playlist screen and Android notification stay in sync.
- **Recommendations are identifiable:** a small star next to recommended songs in the queue and notification.
- **One Like button:** the player and notification use the YouTube Music like state rather than a separate local favourite toggle.
- **Queue navigation improvements:** normal scrolling does not accidentally swipe songs away; the current track and playback position are kept when changing shuffle modes within the same collection.
- **Finite, replenishing 2+1 queue:** more pairs are added as you approach the end of a loaded block, without repeating previously used recommendations. The source playlist does not silently become an endless unrelated radio.
- **Clear build identity:** app name `SimpMusic Enhanced`, plus channel and short Git commit ID in queue screenshots.

The recommendation engine is a practical approximation based on YouTube Music's per-song radio results, **not** an official YouTube Music API that accepts two songs together. It requires connectivity and available radio results; occasionally a pair may have no usable recommendation.

## Sleep Timer Lab

### Android build 111 — Sleep Timer Lab icon fix (2026-12-17)

**What's new**

- Fixed the Liquid Glass home-screen icon so it uses the active Lab launcher icon.

**Technical details**

- Continues Sleep Timer Lab 110; no timer behavior changes.
- Lab only. Stable remains unchanged.

### Android build 110 — Sleep Timer Lab (2026-12-13)

**What's new**

- Select **Finish current song** with a preset or custom duration. After time runs out, manual Next changes which song will finish.
- Connecting a new Bluetooth audio output cancels this mode, including while the last song is playing.

**Technical details**

- Based on signed Stable 109 (6c9ee6b2, CI 49085855898). Lab only, pending phone acceptance.
- Use elapsed time through pauses and the player end event after seeks. Guard automatic advance, Repeat One, Crossfade, AutoMix and the Cast queue. Remote behavior needs a receiver test.
- Leave the default timed fade and the separate End of song preset unchanged.

## Upstream integration Lab (not Stable)

### Android build 108 — Upstream 2.7.0 Integration Lab (2026-12-08)

**What's new**

- Integrates official SimpMusic 2.7.0 and its pinned Core.
- Preserves Enhanced controls, queue and separate update channels for regression testing.
- The official Core now contains single-owner Next/Previous navigation.

**Technical details**

- Upstream app: 30a8614ab5849f0d7f33b29b8292c04a532d5898; Core: 36db877b583bd262f70d716bb5db81366c9dd256.
- Signed Lab CI 48033143484 passed; phone acceptance and Stable promotion approved on 2026-12-13.

## Stable releases

### Android build 109 — SimpMusic 2.7.0 integration (2026-12-13)

**What's new**

- Updated to official SimpMusic 2.7.0.
- Integrated the upstream player and navigation improvements into Enhanced.

**Technical details**

- Based on Integration Lab 108 (fa31510b, signed CI 48033143484) and the workflow security cleanup (7bf94e9a). No new playback logic.
- Phone acceptance: Enhanced queue recovery and refill, Like synchronization, player lyrics offset, regular Shuffle, Bluetooth Previous and device-specific lyrics offset. Chromecast was not retested; user accepted promotion on 2026-12-13.
- Stable uses its existing package, signing and update feed. Upstream app and Core SHAs are recorded in docs/UPSTREAM_INTEGRATION.md.

### Android build 107 — Navigation fix (2026-12-08)

**What's new**

- Fixed Previous and Next from Bluetooth, car controls and other external media controllers.
- Prevented duplicate track navigation commands.

**Technical details**

- Backport upstream core single-owner navigation (0ff232e28), preserving explicit Next cancellation of Repeat One and the existing Previous threshold and queue behavior. Temporary Lab traces are excluded from Stable.
- Navigation Fix Lab commit c80df0ee, signed CI 47468723640 passed. Log on 2026-12-08 confirmed 12 Next and 6 Previous commands, with correct behavior; three days of use without reported problems. Chromecast navigation was not separately tested. Stable promotion approved on 2026-12-08.

### Android build 106 — Lyrics offset reset (2026-12-05)

**What's new**

- Reset default and Bluetooth lyrics offsets directly in their settings dialogs.
- Shorter lyrics timing help text.

**Technical details**

- Default Reset sets the shared default to 0 ms; Bluetooth Reset removes only the captured device's explicit offset, so it inherits the current default. Both apply immediately and close the dialog; Reset is hidden when not needed. Remove the separate device reset Settings item. Existing storage, input validation and route tracking remain unchanged.
- Signed Lyrics Offset Reset Lab build 105, revision 47243961739, commit 997ca789, passed CI. Phone acceptance on 2026-12-04: standalone default +5 ms reset to 0; soundcore Q30 override +50 ms reset to inherited default +5 ms, with player showing +5 ms and the Reset action absent on reopening. Resetting the default to 0 ms then updated both the inherited Q30 offset and the player to 0 ms. Other device profiles and Cancel were not separately phone-tested. User approved Stable promotion on 2026-12-04.
- Chromecast connection and initial playback confirmed in Lab; a later background playback interruption and mismatched paused phone track remain a separate observation, not a confirmed cause or fix. Per-song correction and Previous remain separate tasks.

### Android build 105 — Bluetooth lyrics timing profiles (2026-12-04)

**What's new**

- Remember lyrics timing separately for each Bluetooth audio device.
- Set a default offset and individual device offsets in Settings.

**Technical details**

- Keep the existing global lyrics offset as the default. Use an independent stored offset for the selected Bluetooth media output when one is configured, otherwise inherit the default. Do not sum the device and default offsets.
- Share event-driven media-route monitoring across lyric surfaces and Settings. Prefer stable device addresses; use product names as a best-effort fallback when no usable address is exposed. No new Bluetooth permission prompts, scans, periodic polling, or network requests.
- Store device offsets in the existing settings DataStore, already included in backups. Retain global and device offset editing and device reset to default in Settings; current lyric-panel adjustment still edits the active device/default offset. Per-song correction and Previous behavior are independent follow-up tasks.
- Signed Bluetooth Lyrics Lab build 104, revision 47091063976, commit 5f47fdc9, passed CI. Phone acceptance on 2026-12-04: Hands Free System and B8 recognized independently; default 0 ms, car +650 ms, B8 +2000 ms. First connection to B8 inherited the default, then its own value was set; disconnect returned to 0 ms and reconnect restored +2000 ms in Settings and player. Reconnecting the car restored +650 ms in both. Player adjustments updated Settings without changing the default. Fullscreen adjustment from +650 to +200 ms appeared in normal lyrics on return. User confirmed persistence after Force stop for one device. User approved Stable promotion on 2026-12-04. Simultaneous connected-device route switching, backup/restore round-trip, and older Android routes were not separately phone-tested; name fallback may not distinguish identical device names. Current lyric-panel Reset sets the active offset to zero; changing controls to song-specific correction is a separate approved feature.

### Android build 104 — More varied and reliable Enhanced recommendations (2026-12-03)

**What's new**

- Get an Enhanced recommendation even if one of the two radios fails.
- Discover more variety with random picks from the top four single-radio recommendations.

**Technical details**

- Preserve the three A+B relevance tiers and their ranking. If no eligible match exists, prefer B; use A if B has no eligible candidates. Draw once from up to four eligible tracks after exclusions, using a uniform random index. If neither radio is eligible, skip the recommendation and report both reasons.
- Record single-radio selection counts, fallback reasons, candidate pool size and selected rank through the existing batched pair event. Preserve paging, cache, duplicate exclusions, Full Track and session behavior.
- Signed Radio Fallback Lab build 103, revision 47016363893, commit 7a893558, passed CI. Phone acceptance on 2026-12-03: 77 pairs decided, 77 selected and committed, zero missing in the process. Five failed radio first pages were handled: two B failures used A (Chasing Grace, rank 4; Chase The Sun, rank 2), three A failures used B. 54 single-radio choices (2 A-only, 52 B-only; 49 B-only without an A+B match), all with pool size four; selected ranks 1/2/3/4: 15/9/16/14. Exact matches, strict title+artist (Porcelain) and shared-artist priorities observed. All four ranks observed; sample does not prove statistical uniformity, which follows from the implemented uniform random index and deterministic regression coverage. Smaller pools and both radios unavailable covered by automated tests, not observed in phone sample. Persistent totals retained historical three missing recommendations. Process: 285 completed network page requests, 60 successful statistics saves, zero pending/unrecorded events or failed flushes, one owner, 64 live cache entries, 85 capacity evictions, selection avg/max 13/52 ms, diagnostics 22/75 ms. Three additional Full Track searches returned NO_MATCH. Workload/network conditions differ from earlier tests; no controlled battery or CPU comparison. User explicitly approved Stable promotion on 2026-12-03.

### Android build 103 — External song links (2026-11-29)

**What's new**

- Fix reopening the same song link.
- Prevent outdated link requests from replacing newer playback.

**Technical details**

- Route supported song links as separate playback requests, consume Android intents, and guard delayed results using the existing Start Radio request revision. Coordinate cold-start queue restoration with external requests.
- External Links Lab build 102 r46207822609 (b7e4112) passed signed CI. Phone checks accepted for ordinary/repeated links, cold start, SimpMusic links and unavailable songs. Rapid A/B links and switching to a playlist before a link resolves could not be exercised manually because links resolved almost immediately. User explicitly accepted this limitation and approved promotion on 2026-11-29; no additional artificial-delay build requested.
- Missing videoDetails metadata and full-playlist load errors are separate issues; this release does not fix them.

### Android build 102 — Single Enhanced owner (2026-11-29)

**What's new**

- Fix duplicate Enhanced recommendations and missing stars after Bluetooth recovery or reopening the app.

**Technical details**

- Keep the existing application-wide Koin ViewModel module registered for the process lifetime; Activity creation and destruction no longer recreate the Enhanced owner. Add process-local owner count to diagnostics; recommendation rules and cache unchanged.
- Signed Single Owner Lab r46203045345 (b3c6e253) passed automated regressions. Phone acceptance: Bluetooth cold recovery preserved Enhanced and stars; first refill processed 7 pairs, committed 5 recommendations, 2 missing due to radio B failure. After closing/reopening the UI with playback continuing, another 7 pairs and 7 recommendations were committed, with no new missing pairs and exactly 28 additional radio page requests. Owner count stayed 1; cumulative process totals 14 decided, 12 committed, 2 missing. User approved Stable promotion on 2026-11-29. Stable 102 publication verified (bd4bcd2, CI 46207756796); separate Stable upgrade acceptance not explicitly reported.

### Android build 101 — Faster Enhanced analysis (2026-11-28)

**What's new**

- Speed up Enhanced recommendation analysis and diagnostics.

**Technical details**

- Reuse normalized metadata and existing selection analysis; avoid repeated comparisons when generating the detailed diagnostic report. Preserve selection rules, exclusions and diagnostic information.
- Signed Analysis Reuse Lab r46134282761 (0083e8cd) passed automated regressions. Phone test selected and committed all 14 recommendations; detailed reports covered exact overlaps on first and second pages, shared artist selection, exclusions and B fallback. Title-and-artist matching covered by automated tests, not observed in this phone sample.
- Observed selection mean/max 15/28 ms versus 43/58 ms; diagnostics 25/45 ms versus 153/192 ms. Workloads and cache/page counts differ, so these are observational wall-time measurements, not controlled CPU, battery or network improvements.

### Android build 100 — Expired radio cache cleanup (2026-11-28)

**What's new**

- Remove expired radio cache entries automatically.

**Technical details**

- Keep the fixed 60-minute TTL and 64-entry capacity. Prune during existing cache and statistics operations, without timers, wakeups or new network requests. Preserve pinned in-flight page snapshots and continuation matching.
- Cache Memory Lab r46122047793 (91b9fcab) passed automated regressions. Temporary 10-minute Lab r46130066201 (8e81acb6) confirmed expiry on the phone twice: 13 + 14 entries and 1,267 + 1,287 track records removed, with process counters preserved and no additional Enhanced requests during each expiry interval. Temporary TTL was not merged.
- Whole-process memory measurements do not establish cache-only retained size. User chose not to pursue further cache optimization or instrumentation. One earlier hour-long playback test ended with a process restart; cause unverified, tracked separately.

### Android build 99 — Compact Enhanced sessions (2026-11-28)

**What's new**

- Save Enhanced sessions in a smaller format.
- Restore existing sessions without losing queue order.

**Technical details**

- Store source metadata once and shuffled order as video IDs; read legacy schema 1 and compact schema 2. Preserve exact metadata with legacy fallback for ambiguous IDs.
- Keep the existing persistence key, save cadence and restoration validation. Cold Bluetooth notification star bootstrap supports both schemas. Older builds cannot read compact schema 2.
- Signed Compact Session Lab r46119527495 (fe43c374) passed CI. Phone upgrade preserved the visible queue, Enhanced mode and stars; force-stop/reopen restored the compact session and persistent statistics without radio requests.
- Comparable restored session payload decreased from 358,502 to 183,651 UTF-16 code units (48.8%); observed encoding time 275 to 53 ms. Subsequent compact restoration: 183,679 units, 82 ms. Not a controlled battery or RAM comparison.

### Android build 98 — Batched statistics (2026-11-28)

**What's new**

- Save Enhanced statistics less often.
- Keep missing recommendation counts across restarts.

**Technical details**

- Load the persistent aggregate once, flush after eight accepted events, on the next event after five seconds, at block completion/cancellation or when opening statistics. No periodic timer or extra requests.
- Keep pending aggregates on storage failure; retain existing history, reset and clock handling. A hard process stop can lose unsaved events.
- Signed Lab r46115748331 (bccd3652) passed CI and phone tests: 27 requests / 6 saves and 25 requests / 5 saves, zero pending or failed events at report. Compared with the earlier 28-save block, 79–82% fewer logical statistics saves. Force-stop/reopen preserved 25 requests, 7 pairs and one missing reason.
- Queue selection and session format unchanged.

### Android build 97 — Performance diagnostics (2026-11-28)

**What's new**

- Show Enhanced performance and missing recommendation reasons.
- Show build numbers in updates and diagnostic reports.

**Technical details**

- Event-driven, process-local counters for selection and diagnostic wall time, managed heap samples, report-time process PSS, whole-process CPU time, logical statistics/session writes and cache residency. No extra network requests, periodic timers or diagnostic disk writes.
- Bounded local history of the last ten missing pairs. Selection, scheduling and cache policy unchanged.
- Lab build 96 r46112717816 (2ed58513) passed CI and phone tests: 14 pairs, 13 recommendations committed, one missing due to radio B failure. Baseline reports and limitations recorded in backlog. Battery consumption and exact cache-only heap not measured; new diagnostic counters reset on process death.
- Add installed/offered build identity to updater and build identity to copied diagnostics; update dialog will be verified on the next real update.
- User approved promotion and prioritized write/memory optimizations before external-link work. No new playback features in this release.

### Android build 96 — Radio cache and updates (2026-11-28)

**What's new**

- Faster Enhanced recommendations with a one-hour radio cache.
- SimpMusic Lab can now update from within the app.
- Shorter update notes.

**Technical details**

- Keep up to 64 anonymous per-song radio snapshots in process memory for a fixed 60 minutes. Store all returned first-page metadata immediately and cache the optional matching continuation on success. No audio is stored; invalid deferred continuations trigger bounded refresh without mixing snapshots.
- Report cache hits, deferred continuation outcomes, recovery requests and evictions separately from network request statistics. Preserve selection, exclusions and progressive delivery.
- Phone acceptance on Lab 7bb3468f confirmed first-page and continuation reuse, two successful deferred continuation requests, six avoided requests in the targeted test, and a 57 ms first cached pair decision. The one-hour configuration passed signed Lab CI run 46099381052; extended one-hour phone testing was not required by the user.
- Independent Lab feed and compact update dialog: phone update preserved authorization, settings, queue, current track and pause state. Stable keeps its existing package, signing and release channel.
- Existing playback failures for a private/unavailable YouTube recording were reproduced in Stable 95 without Enhanced and are tracked separately; no extractor changes in this release.
- Bundle approved PRs #27, #28 and #29 in one Stable build; publication and Stable phone acceptance are separate checkpoints.

### Android build 95 — Distinct Stable and Lab icons (2026-11-28)

**What's new**

- New Enhanced icon with blue stars.
- Purple LAB badge on the test app icon.

**Technical details**

- Reuse the original launcher artwork with adaptive vector overlays, including round and monochrome variants. Select icons by the existing build channel and shared Lab property.
- The revised Launcher Icons Lab passed automated checks and was visually accepted on the phone; Stable appearance will be verified after installation.
- Refresh the feature backlog, including the verified Repeat One behavior, without a separate documentation-only APK build.

### Android build 94 — Radio button on the player (2026-11-28)

**What's new**

- Start radio directly from the Classic player using the new Radio button beside the playlist and queue controls.
- Song comments are available in the three-dot menu, leaving the main controls less cluttered.
- Future development builds update the same SimpMusic Lab app, keeping its settings and account separate from Stable.

**Technical details**

- The Radio button calls the existing protected current-song radio handler from build 93. Other player styles and recommendation algorithms are unchanged.
- Reuse the installed Start Radio Lab package and permanent signing key for future feature Labs; retain branch-specific build labels and APK release destinations.
- The final signed Player Radio Lab passed automated tests and all six phone checks, including updating the existing Lab without losing its data.

### Android build 93 — Start Radio without interrupting playback (2026-11-27)

**What's new**

- Start Radio for the currently playing song keeps its playback position and replaces only the upcoming songs.
- If the song is paused, starting its radio keeps it paused.
- If you switch songs before radio finishes loading, the outdated response will not interrupt your new song.
- Starting radio for another song still plays that song. Switching from Enhanced to ordinary radio ends the Enhanced session.

**Technical details**

- Route the current-song menu action through the shared in-place queue mutation used by Enhanced; retain the active track and history.
- Guard radio requests with shared playback and request revisions, including the final check after metadata loading for a selected song. Android and JVM handlers use the same queue planning and request validity helpers.
- Regression tests and signed Start Radio Lab build passed. All nine phone checks passed across the two Lab revisions, including the stale-response check on the final revision.

### Android build 92 — Clearer updates and shared build infrastructure (2026-11-27)

**What's new**

- Update messages now explain what has changed in plain language.
- The full version history includes easy-to-read summaries of earlier updates.
- Internal build improvements make future updates easier to prepare and verify. Music playback and Enhanced recommendations are unchanged.

**Technical details**

- Generate Stable release notes from the matching changelog entry, retaining the Android build and source commit metadata required by the updater and version gate.
- Share signed ARM64 assembly, caching, package verification and regression tests between Stable and new Labs; keep release destinations isolated. The signed validation run for PR #23 succeeded without publishing an APK.
- No changes to Android playback or recommendation logic. Start Radio remains a separate planned fix.

### Android build 91 — Shared queue management (2026-11-27)

**What's new**

- Updated the way the app manages upcoming songs, laying the groundwork for future playback improvements.
- Enhanced, Shuffle and playback controls continue to work as before.

**Technical details**

- Extract the existing in-place Shuffle/Enhanced queue-tail mutation into a common MediaPlayerHandler extension. Reject mismatched active-track or queue snapshots before removal; preserve played history, current playback, recommendation badges and the existing append sequence.
- Add JVM behavior tests for ordered removal, queue metadata and continuation, recommendation badge ordering, stale snapshots and empty tails. Signed ARM64 Queue Management Lab 90 (`b2ad6ae6`) passed the existing regression suite and new tests.
- Phone testing confirmed uninterrupted playback, pause and position preservation, notification Enhanced activation, queue replenishment and restoration with further replenishment after Force stop. One missing recommendation was observed; unchanged code can omit a recommendation when no eligible candidate is found, but the specific cause was not established.
- No changes to Start Radio, recommendation selection, statistics or the existing asynchronous player operation semantics. Atomic queue replacement and cross-feature cancellation are not part of this refactor.

### Android build 90 — Complete playlist sources and statistics clock fix (2026-11-27)

**What's new**

- Shuffle and Enhanced now use the complete playlist, including songs beyond the first 100, when started from the player or notification.
- Fixed a problem that could reset Enhanced radio statistics when requests finished out of order.

**Technical details**

- Load remaining remote playlist pages before enabling shuffle/Enhanced from the player or notification, preserving the current track and rejecting incomplete or stale source loads. Phone tests in signed Lab 89 exceeded the previous 100 first-page request limit (182 from player, 168 from notification).
- Distinguish delayed asynchronous radio completion writes from actual wall-clock rollback. Keep observation start and aggregate counters, retain recent history on late writes, and report the start timestamp in UTC. A genuine clock rollback clears only the repeat history and adjusts elapsed observation by the observed clock change. Late event timestamps are clamped to the history watermark; repeat windows remain estimates. Old lost history cannot be reconstructed.
- No change to recommendation selection, Full Track, radio concurrency or cache. Stable publication is gated by the existing JVM regressions plus complete-source and clock regression tests. Ordinary listening can verify the new statistics.

### Android build 87 — Full Track recommendations (2026-11-26)

**What's new**

- Enhanced can look for a longer version when it recommends a song shorter than 90 seconds.
- If no suitable longer version is found, the original recommendation is kept.

**Technical details**

- Only selected Enhanced recommendations shorter than 90 seconds receive an additional Songs search. A different eligible audio result must have the same normalized title and complete artist set and be at least 25% longer; otherwise the original is retained. Search timeout is 10 seconds including slot wait.
- Local diagnostics show result and search duration; aggregate Full Track counters persist with radio statistics. Normal playback and anonymous paired radios are unchanged. No radio cache.
- Signed Lab 87 (`d7bca8dc`) passed automated tests. Two phone lookups correctly preserved short complete tracks (~2.5 seconds each); a real successful replacement has not yet been observed. Approved for merge by the user. The existing incomplete playlist source bug and clock reset issue remain separate fixes.

### Android build 85 — Enhanced duplicate protection and reliable queue refill (2026-11-26)

**What's new**

- Reduced repeated recommendations, including different uploads of the same song.
- Fixed overlapping queue refills when skipping through songs quickly.
- Added a reset option for Enhanced radio statistics in Settings.

**Technical details**

- Exclude recommendations with the same video ID or strict normalized title and complete artist set as source tracks or earlier recommendations, including earlier batches and restored sessions. Distinct remixes and versions remain eligible; incomplete or differing metadata can prevent matching.
- Serialize Enhanced batch generation through queue append and session checkpoint so rapid near-end track selection cannot generate overlapping batches. Retain progressive 2+1 ordering and existing four-pair/eight-request radio concurrency.
- Reset local Enhanced radio statistics in Settings → About us → Enhanced statistics, with confirmation.
- Development APKs now build only ARM64; standard Gradle dependency and task-output caching enabled, with a cache-free manual verification option. Existing permanent signing, APK ABI validation and regression tests retained. No radio request cache added.
- Based on successful signed Lab build 84 (`bcfdcc2f`), tested on the phone: repeated near-end taps added one seven-recommendation block at a time; stars survived restart. Three logged blocks selected 21 distinct titles with no request failures. Strict alternate-ID metadata exclusion is covered by automated tests, not independently established by the phone log.

### Android build 78 — Local Enhanced radio request statistics (2026-11-25)

**What's new**

- Added Enhanced radio statistics in Settings > About us, including request counts, errors and repeated requests.
- Statistics are stored locally and survive app restarts.

**Technical details**

- Settings → About us → Enhanced statistics → Copy statistics: report completed first-page radio requests, continuation requests, errors/empty results and cumulative repeats within 20 minutes, 1 hour and 24 hours.
- Local bounded history of recent successful seed IDs and aggregate counters; no titles, IDs, account data or continuation tokens in copied reports. No telemetry or radio cache. Repeat counts estimate potential savings, not actual cache hits.
- Statistics survive process restart and Force stop, verified on the phone with Radio Statistics Lab build 77. Existing anonymous four-tier selection, queue ordering, playback and signing are unchanged. Abrupt process termination can lose outstanding asynchronous writes.

### Android build 76 — Anonymous radio and four-tier Enhanced recommendations (2026-11-25)

**What's new**

- Enhanced now requests radio suggestions anonymously without changing your signed-in account or likes.
- Improved recommendations by comparing song titles and artists as well as exact matches.
- Recommendation stars are restored when playback resumes via Bluetooth.

**Technical details**

- Anonymous YouTube Music radio requests for the two Enhanced seeds, with signed-in account operations unchanged.
- Four-tier selection: exact videoId, normalized title and artist, shared artist with a different song, then the first eligible track from radio B. Random shuffle and 2+1 ordering are preserved.
- Fetch a second page only when no eligible exact overlap exists on page one; compare up to 100 returned tracks per radio. Four nearest pairs and eight concurrent radio requests, with ordered progressive delivery.
- Restore recommendation stars before Bluetooth Media3 recovery. Keep session-only blue-star Copy/Copy all diagnostics for field testing. No radio cache or persistent repeat-request statistics yet.
- Based on phone-tested Anonymous Radio Lab build 75. Shared artist credits may sometimes include soundtrack/project names.

### Android build 68 — Restore Enhanced after process death and Bluetooth resume (2026-11-21)

**What's new**

- Enhanced remembers its queue and recommendation stars after the app closes or the phone restarts.
- Music can resume from a Bluetooth play command without opening the app.

**Technical details**

- **Enhanced 2+1 resumes after Android process eviction or device reboot**, including the original source queue, recommendation markers and later queue prefetch.
- **Bluetooth media resumption can start playback without opening SimpMusic**, as verified by phone testing. The resumed song may restart from the beginning.
- Preserves original shuffle/Enhanced behavior, playback controls, account, playlists and update channel; recommendation relevance is unchanged and remains a separate experiment.
- Supersedes the accidental same-version Stable build 67 publication after PR #8. Build 68 allows the existing in-app updater to detect the new APK.

### Android build 67 — Clear Enhanced and original SimpMusic credits (2026-11-17)

**What's new**

- The About page now identifies the Enhanced version and its build number, with links to its history and the original developer.

**Technical details**

- **About/Credits now clearly identifies SimpMusic Enhanced** with its own Android build number, build channel and short Git revision, separately from the original SimpMusic v2.5.0.
- **Original developer: maxrave-dev** remains credited with a working link; original project description, links, licence and legal disclaimer are preserved under **About the original SimpMusic**.
- Added links from About to our [Enhanced changelog](https://github.com/aenorbiko/SimpMusic/blob/main/CHANGELOG.md) and [fork source code](https://github.com/aenorbiko/SimpMusic).
- Settings → About us → Version displays `SimpMusic Enhanced · build 67 · Enhanced Stable`; upstream/unlabelled builds keep their original About identity. An Update Lab-only test button is hidden from unrelated Labs.
- No changes to playback, Enhanced recommendation selection or queue loading.
- About Lab `ec2afcd1` was reviewed from user-provided Android screenshots; the corrected About Lab `c467c2c0` passed CI. The user explicitly approved this layout. Stable build 67 also enables testing the **66 → 67** update prompt from our GitHub release channel.


### Android build 66 — Enhanced-only update checks (2026-11-17)

**What's new**

- Stable now checks for updates to SimpMusic Enhanced itself rather than the original app.
- Experimental versions remain separate and do not offer Stable updates.

**Technical details**

- **Fork-aware updates:** Stable SimpMusic Enhanced checks only signed APK releases in [our own GitHub repository](https://github.com/aenorbiko/SimpMusic/releases), never the original SimpMusic GitHub/F-Droid update feeds.
- **Correct version comparison:** compare Android build numbers (66, 67, ...) instead of treating the original project's version `2.5.0` as a newer or older Enhanced release.
- **Safer download prompts:** only accept an existing, expected ARM64 APK from our `enhanced-latest` release; the update button opens that APK, and Android verifies its package ID and signing certificate during installation. Nothing is installed silently.
- **Separate Labs:** experimental applications have different Android package IDs and do not offer the stable Enhanced APK as an update.
- **Settings:** the update source is fixed to SimpMusic Enhanced GitHub Releases while automatic update checks can still be turned off. The original SimpMusic project and other developer builds retain their original update settings.
- Tested in a separate Update Lab (`3d55c513`) on 17 November: it correctly reported Stable build 65 without offering an incompatible APK. The in-place Stable 65 → 66 upgrade and future 66 → 67 prompt still require observation on an actual phone.

### Android build 65 — Changelog and public release information (2026-11-16)

**What's new**

- Added a What's New link in Settings > About us so you can follow the development of Enhanced.

**Technical details**

- **What's New** link added under **Settings → About us**, opening this maintained changelog.
- GitHub stable-release notes link directly here so friends who receive the APK can see how the fork differs from original SimpMusic.
- No change to the Enhanced recommendation algorithm in this release.

### Android build 64 — Faster Enhanced queue (2026-11-16)

**What's new**

- Enhanced starts adding recommendations sooner, without waiting for the whole first group of songs.
- More recommendations appear automatically in the correct order.

**Technical details**

- **Progressive 2+1 loading:** the first pair and its recommendation appear without waiting for the entire first batch of 14 source songs.
- Additional groups append in correct order as each pair's radio results become available.
- Preserves the current song without restarting playback, keeps the four-request concurrency limit, retains the previous recommendation choices, and cancels old work when switching modes or collections.
- **Phone testing:** on a Liked playlist with 300+ songs, the first group appeared in ~3 seconds instead of ~10 seconds previously. Rapid Next, switching off Enhanced, and near-end queue refill were checked successfully.
- First published Stable build identity: `Enhanced Stable · 87ff4de8`.

### Android build 63 — Stable Enhanced name and screenshot identity (2026-11-16)

**What's new**

- The app is now called SimpMusic Enhanced.
- The queue screen shows which build you are using.

**Technical details**

- Renamed the stable Android app label from **SimpMusic Dev** to **SimpMusic Enhanced**, without changing its Android app ID or signing key; existing installs can be upgraded.
- Added a visible **Enhanced Stable · <commit>** build stamp in the queue so screenshots identify exactly which build is being tested.
- Standardised the permanent signed ARM64 APK release.

### Earlier Enhanced features — Through 2026-11-15

- Added Enhanced 2+1 radio recommendations and consistent Off/Shuffle/Enhanced toggling.
- Extended Enhanced mode from Liked Music to playlists, albums and other supported collections.
- Redesigned the Enhanced shuffle icon using the original-size shuffle arrows with two small stars.
- Unified the YouTube Music Like control between the main player and Android notification; removed the duplicate local-favourite control.
- Marked recommendations with stars in the queue and notification.
- Fixed the notification controls' synchronization and kept Previous instead of replacing it with Repeat.
- Prevented accidental song dismissal when scrolling the queue.
- Kept current playback when changing modes, stopped automatically at the source collection's end and added queue refill near the end of a block.

## Experimental features — Not in the current Stable build

These builds are deliberately separate and **must not be described as shipped Stable features**:

- **Relevance Lab:** the original signed-in, top-15 experiment was superseded by the anonymous four-tier engine in build 76; that older experiment is not the Stable algorithm.
- **Radio Cache Lab:** temporary in-memory caching of radio metadata. Older experimental branch; not ported to current Stable.
- **Per-device Lyrics Offset:** earlier unfinished prototype; not yet in Stable.

For the current list of work and acceptance tests, see [Enhanced feature backlog](ENHANCED_FEATURE_BACKLOG.md).

## Original project and credits

SimpMusic Enhanced is built on [SimpMusic by maxrave-dev](https://github.com/maxrave-dev/SimpMusic). The underlying original app, external services and their respective licences remain credited to their authors. The changes described here are specific to this fork.

**Maintainer note:** whenever a new Stable APK is released, increment Android `versionCode` and add a dated entry above **before publishing**. Keep experiment-only changes out of the Stable section until they have actually been merged and built.
