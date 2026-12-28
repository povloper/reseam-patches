<p align="center">
  <a href="https://reseam.app/add/?url=https%3A%2F%2Fgithub.com%2Fpovloper%2Freseam-patches">
    <img src=".github/assets/add-to-reseam.svg" alt="Add to Reseam">
  </a>
</p>

# Povloper Reseam patches

Personal Reseam patch bundle. Patches are grouped by app under `apps/<app>/patch/`; new apps get their own module. It currently has three YouTube Music patches and one TAaDA test patch.

## Patches

<!-- patches:start -->

### [fr.sd.taada](https://play.google.com/store/apps/details?id=fr.sd.taada)
<details>

| Patch | Description | Target version |
|:--|:--|:--|
| `Skip license` | Treat TaaDa access as active for local license enforcement testing. | ALL |
</details>

### [YouTube Music](https://play.google.com/store/apps/details?id=com.google.android.apps.youtube.music)
<details>

| Patch | Description | Target version |
|:--|:--|:--|
| `Compact side-card titles` | Reduces oversized titles in YouTube Music side-card rows without changing artwork or other layouts. | ALL |
| `Landscape player layout` | Improves the YouTube Music player layout for wide screens. | 9.15.51 |
| `Playlist download share resolver` | Uses the playlist ID returned by YouTube Music Share when the download command omits it. | 9.15.51 |
</details>

<!-- patches:end -->

## Build

Use JDK 17, Android SDK, and the Reseam CLI matching the plugin version in `settings.gradle.kts`.

```sh
./gradlew bundle
reseam bundle list build/reseam/povloper-reseam-patches.reseam
```

The landscape patch targets the original package `com.google.android.apps.youtube.music`. It does not rename the app package. To test alongside the existing clone, apply the separate package-name patch from the official Reseam bundle.

## Publish and import

The GitHub Actions workflow publishes signed releases when a `v*` tag is pushed. Add the private bundle signing key as the GitHub Actions secret `BUNDLE_SIGNING_KEY_B64`; never put the private key in this repository. Releases publish `patches.json`, which Reseam Manager reads from this repository URL:

```text
https://github.com/povloper/reseam-patches
```

The public signing key is listed in `patches.json`. Compare it with the key shown in Reseam Manager when adding the source.

Public key: `4eef95b006573204a913eac507a66bb674f95302ef435de3c7f5d79a2737a7c3`

## Licensing

The Reseam template and its release tooling are AGPL-3.0-or-later (`LICENSE`). The YouTube Music patch source is GPL-3.0-only (`LICENSES/GPL-3.0.txt`).
