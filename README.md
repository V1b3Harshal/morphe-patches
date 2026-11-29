# 🧩 V1b3Harshal Morphe Patches

Custom patch bundle for [Morphe](https://morphe.software). Currently ships one patch:

## VPN Gate (`com.giamping.sevpn`)

**Enable premium** — removes all ads and unlocks unlimited VPN session time.

Supported versions: `20261111`, `20261202`.

What the patch does:

- Pins `BaseViewModel.isZeroAds` to `true` (unlimited session time, no `(ads)` labels, startup ad preload skipped).
- Stubs every `Ads.load*` loader, because the dashboard and server-list observers call them without checking the entitlement flag.
- Redirects `ScreenLoadingViewModel.initializeAdMobSdk` / `requestConsentInformation` straight to `initializeNext`, so startup cannot hang on an unavailable Google ads service.
- Pins `Utils.getPackageSignature` to the original Play certificate SHA-256, so the config endpoint still answers a re-signed build.
- Stubs the post-connect telemetry coroutine (`sendConnectLog`). On 20261202 the server answers `INVALID` for a premium session without a purchase order id, and the app then stops the tunnel, sets the `DATA-INVALID` lockout flag and closes itself. The tunnel is already running at that point, so skipping this telemetry keeps the connection alive.

No purchase order id, token or server reply is fabricated. The patch only changes client-side readers.

### Add to Morphe

<a href="https://morphe.software/add-source?github=V1b3Harshal/morphe-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

Or add this source manually in Morphe Manager / Morphe Desktop:

```
https://github.com/V1b3Harshal/morphe-patches
```

Then pick the latest release's `.mpp` bundle.

## 🛠️ Building locally

```bash
./gradlew buildAndroid
```

The bundle is written to `patches/build/libs/patches-*.mpp`.

## 📜 License

GPL-3.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

Not affiliated with the Morphe project. "Morphe" is referenced only to describe compatibility.
