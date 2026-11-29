# Changelog

## 1.0.1

Rebuild with the portable toolchain (Morphe 2.4.0). No patch behaviour change.

## 1.0.0

### ✨ New Features

- **VPN Gate** (`com.giamping.sevpn`) 20261111 and 20261202: **Enable premium** patch.
  - Removes banner, native, interstitial, app-open and rewarded ads.
  - Unlocks unlimited VPN session time.
  - Keeps startup working when the Google ads service is unavailable.
  - Keeps the tunnel alive after connect on 20261202, which otherwise rejects a
    premium session without a purchase order id, stops the VPN and closes the app.
