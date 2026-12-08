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
the distinct Stable and Lab artwork. This is not a Stable release.

Remaining: signed CI / Kotlin compilation, APK identity/signature, upgrade
of existing Lab, playback/queue/restore/external media controls/lyrics and
new upstream features. Stable main and its release must remain unchanged
until the user approves promotion. For the next stable build increment
versionCode and add accurate stable notes; record the integrated SHAs here.
