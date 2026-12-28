# Povloper Reseam patches

## Repository decisions

- This is the user's independent, public Reseam bundle for custom patches across multiple Android apps. Keep it separate from upstream Anddea, Morphe, and Reseam repositories.
- Follow Reseam's bundle template and release format so Reseam Manager can import the repository URL and discover apps and patches through the published `patches.json`.
- Keep one app module per `apps/<app-name>/patch/`. Add future YouTube or other app patches in their own module; do not copy whole upstream patch sets into this bundle.
- The bundle identity is `povloper-reseam-patches`; keep it stable after publication. The Reseam Gradle plugin is pinned in `settings.gradle.kts` and must match the CLI/engine release line.
- Preserve each patch's upstream license and attribution. The template/release tooling is AGPL-3.0-or-later; both YouTube Music patches are GPL-3.0-only.
- Never store signing keys, GitHub secrets, tokens, or APKs here. The private bundle key stays outside the repo and is supplied to GitHub Actions as `BUNDLE_SIGNING_KEY_B64` only when the user configures publishing.
- Do not commit or push without explicit user authorization. A local GitHub release is not available until the user authorizes publishing and configures the signing secret.

## Current patch

- `apps/youtube-music/patch/` contains the landscape player layout patch, playlist download share resolver, and compact playlist shelf title patch.
- `apps/taada/patch/` contains `Skip license`, a local license-enforcement test patch for `fr.sd.taada`. Keep it scoped to the app's active-entitlement decision and do not broaden it to purchase or server-validation code without new evidence.
- The YouTube Music patches target only 9.15.51 (`com.google.android.apps.youtube.music`); they do not rename packages or add the clone's identity. Keep the compatibility pin at 9.15.51 unless the user asks to expand it.
- The TAaDA patch baseline is APKPure 2.9.1 (`fr.sd.taada`, version code 108). Its fingerprint resolves the subscription-state enum by `NO_SUBSCRIPTION`, `FREE_TRIAL`, `SUBSCRIBED`, and `LIFETIME`, then identifies the sole Boolean predicate in that class. Recheck the target against each APK before expanding compatibility.
- Keep this patch's behavior focused on the player layout: in landscape, show square artwork below the top controls and place the title and artist beneath it; in portrait, leave artwork sizing to YouTube Music and place the title and artist below the artwork. Keep the collapse and overflow controls at opposite ends, hide the audio/video switch and action row, and remove the queue header while retaining the track list.
- Runtime target discovery must use semantic Reseam fingerprints. Do not hardcode obfuscated class or method names.
- Keep helpers local to the patch until another app patch needs them, then move genuinely shared logic into a shared module.
- `apps/youtube-music/patch/src/main/kotlin/app/povloper/patches/youtubemusic/downloads/PlaylistDownloadShareResolverPatch.kt` is an addon to Anddea RVX `Native downloads` v5.0.0-dev.2. It depends on that patch and targets only 9.15.51. Preserve the dependency and its trusted signer unless the user asks to update the RVX baseline.
- The playlist resolver extension lives in `apps/youtube-music/extensions/downloads/`. It caches an ID only after parsing a real Share endpoint and uses it only for a later `premium_upsell` command, with a 30-second lifetime. Keep downloads subject to YouTube Music's own offlineability and account/catalog rules.
- `apps/youtube-music/patch/src/main/kotlin/app/povloper/patches/youtubemusic/lists/CompactMusicSideTextPatch.kt` changes only the `title` text size in `music_card_thumbnail_to_the_side_container`, whose source XML explicitly sets it to 24sp. Do not edit other layouts, global text styles, or artwork for this issue. Verify portrait scrolling on a device before claiming it is fixed.

## Build and publish

- Read the workspace-root `AGENTS.md` and the Reseam and Reseam patch-design skills before editing or adding patches.
- Build with `./gradlew bundle`; the bundle is written under `build/reseam/`.
- Inspect bundle metadata with `reseam bundle list build/reseam/povloper-reseam-patches.reseam`.
- The GitHub workflow publishes a signed release on a `v*` tag and updates the README's app-grouped patch list. The public repo URL is `https://github.com/povloper/reseam-patches`.
- Reseam Manager imports the repository URL after a release has published its `patches.json`; adding the URL before the first release cannot show a bundle yet.

## Reseam documentation source

- Use the official Reseam documentation in the workspace checkout at `../reseam/docs/` as a reference source. Upstream: <https://github.com/Reseam/reseam/tree/main/docs>.
- The bundle pins Reseam Gradle plugin `1.4.1`; check the documentation/API matching that version before using APIs from newer docs.
- For a new patch, read the matching sections for patch declaration, target queries, code changes, and app resources before implementation.
