# 🧩 V1b3Harshal Morphe Patches

Morphe patch bundle for **VPN Gate** (`com.giamping.sevpn`): removes all ads and
unlocks unlimited VPN session time.

Supported versions: see [`patches/.../shared/Constants.kt`](patches/src/main/kotlin/app/v1b3harshal/patches/vpngate/shared/Constants.kt).

<a href="https://morphe.software/add-source?github=V1b3Harshal/morphe-patches">
  <img src="https://img.shields.io/badge/Add%20to-Morphe-4A7FC8?style=for-the-badge" alt="Add to Morphe">
</a>

## Use it

Add this source in Morphe Manager / Morphe Desktop:

```
https://github.com/V1b3Harshal/morphe-patches
```

Or open <https://morphe.software/add-source?github=V1b3Harshal/morphe-patches>.

## Work from any computer

Requirements: `git`, `java` 17+, `curl`, `unzip`, `jar`, `python3`.

```bash
git clone https://github.com/V1b3Harshal/morphe-patches
cd morphe-patches
./tools/build.sh          # builds dist/patches-$(cat VERSION).mpp
```

The first build downloads the Morphe patcher and the Kotlin compiler into
`.tools/` (git-ignored). Nothing machine-specific is stored in the repo, so the
same clone works on any OS with the tools above.

Test a build against an app bundle before releasing:

```bash
./tools/check.sh /path/to/VPN-Gate.apk
```

## Release a new version

```bash
./tools/release.sh 1.0.1 --notes "Support 20270101"
```

That command builds the `.mpp`, regenerates `patches-list.json`, bumps
`VERSION` and `patches-bundle.json`, updates `CHANGELOG.md`, commits, tags,
pushes, and publishes the GitHub release with the `.mpp` asset.

Set `GITHUB_TOKEN` (or have a `git` credential for github.com) so the release
step can call the GitHub API. Add `--no-push` to test the flow locally.

## Updating the patch for a new app version

1. Add the new version string at the top of `SUPPORTED_VERSIONS` in
   `patches/src/main/kotlin/app/v1b3harshal/patches/vpngate/shared/Constants.kt`.
2. Run `./tools/check.sh /path/to/new-VPN-Gate.apk`.
   - Applies cleanly → go to step 4.
   - A fingerprint misses → the error names it; update only that entry in
     `premium/Fingerprints.kt` (class, method, strings), then rerun step 2.
3. If the app changed behaviour (new ad path, new exit check), adjust
   `premium/EnablePremiumPatch.kt`. The patch is written as independent pins, so
   each behaviour is one small block.
4. `./tools/release.sh 1.0.1 --notes "Support <version>"`.

## What the patch does

- `BaseViewModel.isZeroAds` → `true` (unlimited time, no `(ads)` labels).
- Every `Ads.load*` → `return-void` (banner, native, interstitial, app-open, rewarded).
- `initializeAdMobSdk` / `requestConsentInformation` → `initializeNext` (startup
  cannot hang when the Google ads service is unavailable).
- `Utils.getPackageSignature` → original Play certificate SHA-256 (the config
  endpoint needs the official signer hash).
- `sendConnectLog` coroutine → stubbed. On 20261202 the server answers `INVALID`
  for a premium session without a purchase order id, after which the app stops
  the tunnel, sets the `DATA-INVALID` lockout and closes itself. The tunnel is
  already running at that point, so skipping the telemetry keeps it alive.

No purchase order id, token or server reply is fabricated.

## Layout

```
patches/src/main/kotlin/app/v1b3harshal/patches/vpngate/
├── premium/
│   ├── EnablePremiumPatch.kt   # patch body (the pins)
│   └── Fingerprints.kt         # what to match in the app
└── shared/Constants.kt         # supported versions, cert hash, compatibility
tools/                          # portable build / check / release scripts
patches-list.json               # generated patch index
patches-bundle.json             # release metadata for indexers
```

## License

GPL-3.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

Not affiliated with the Morphe project.
