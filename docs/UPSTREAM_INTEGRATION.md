# Upstream integration checkpoint

Target: official SimpMusic v2.7.0 (2026-11-27), app commit
`30a8614ab5849f0d7f33b29b8292c04a532d5898`, Core
`36db877b583bd262f70d716bb5db81366c9dd256`.
Previous upstream merge base: `51c883608d48f5f4a50d8dc348639b704b894cfe`;
previous Core: `8413a257cbe45d102a9f101f2760e35b549e4d9e`.

Integration Lab 108 merges the upstream tag with Stable 107. The original
Core now owns external Next/Previous dispatch; Enhanced retains the explicit
Repeat One cancellation but no longer repeats the backport. Existing Core
patches and Python regression checks pass on the new pinned checkout.
Upstream selectable app icons are hidden in Enhanced builds to preserve
the distinct Stable and Lab artwork.

Signed Lab 108 CI 48033143484 passed (source fa31510bc849da7edbb2987dc3cf339813a7d130).
Phone acceptance completed 2026-12-13: Enhanced queue restoration and refill,
Like synchronization, normal Shuffle, player lyrics offset, Bluetooth Previous
and device-specific lyrics offset. Chromecast was not retested and is not a release
blocker. User approved Stable 109 promotion on 2026-12-13.

Stable 109 uses the tested integration tree plus the retired privileged PR workflow
cleanup (7bf94e9abbdacd912966ad35af0f7c87d445cf14), with only the versionCode and
release documentation updated. Stable build/signing/publication verification is
pending at this checkpoint. No Sleep Timer changes in this release.
