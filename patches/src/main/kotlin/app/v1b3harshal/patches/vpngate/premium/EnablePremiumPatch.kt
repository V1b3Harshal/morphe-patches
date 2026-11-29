package app.v1b3harshal.patches.vpngate.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.v1b3harshal.patches.vpngate.shared.Constants.COMPATIBILITY_VPN_GATE
import app.v1b3harshal.patches.vpngate.shared.Constants.PLAY_CERT_SHA256

/**
 * Enables VPN Gate premium and removes ads.
 *
 * Two independent pins, because 20261202 split the behaviour:
 *
 * 1. BaseViewModel.isZeroAds is pinned true. This is the app's single
 *    entitlement reader: it unlocks unlimited VPN sessions (requestStartVpn
 *    takes the vpnTime = -1 branch), hides the "(ads)" labels, and gates
 *    the startup ad preload. It is a reader pin, not a forged purchase: no
 *    order id, token, or server reply is fabricated.
 *
 * 2. Ads.load* are pinned to return-void. The dashboard and server-list
 *    lifecycle observers (ScreenDashboardKt$ScreenDashboard$2$1 and
 *    ScreenServersKt$ScreenServers$1$1) call every loader unconditionally
 *    and never consult isZeroAds, so the reader pin alone still leaves
 *    banners, natives, interstitials and app-open ads running.
 *
 * 3. ScreenLoadingViewModel.initializeAdMobSdk is redirected straight to
 *    initializeNext. It normally initialises MobileAds + IronSource
 *    synchronously before navigating; when the Google ads service is
 *    unavailable that call never returns and the app hangs on
 *    "Connecting...". Skipping it also means no ad SDK is initialised at
 *    all (loadAds stays skipped because the guard remains false).
 *
 * 4. ScreenLoadingViewModel.requestConsentInformation is redirected to
 *    initializeAdMobSdk. The UMP consent callback also never fires when
 *    the Google ads service is unavailable, which hangs startup in the
 *    same way; skipping it removes that second failure mode.
 *
 * 5. The connect-log coroutine
 *    (ScreenDashboardViewModel$requestStartVpn$sendConnectLog$1$1) is
 *    stubbed out. 20261202 treats "premium time without a purchase
 *    order id" as tampering: the server replies INVALID and the app
 *    stops the VPN, writes the DATA-INVALID lockout flag and finishes
 *    the activity. The tunnel is already up at that point, so skipping
 *    this telemetry coroutine keeps the connection alive without
 *    forging an order id or a server reply.
 *
 * 6. Utils.getPackageSignature is pinned to the original Play
 *    certificate SHA-256. The startup config request reports the
 *    installed signer; a test-key build sends the wrong hash, the
 *    endpoint returns nothing usable, and startup never leaves
 *    "Connecting...". This only identifies the client build, it does
 *    not fabricate entitlement.
 *
 * Verified against VPN Gate 20261111 and 20261202 by dex read.
 */
@Suppress("unused")
val enablePremiumPatch = bytecodePatch(
    name = "Enable premium",
    description = "Enables premium: removes all ads and unlocks unlimited VPN session time " +
        "(free sessions are capped at 30 to 60 minutes). VPN Gate 20261111 and 20261202.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_VPN_GATE)

    execute {
        IsZeroAdsFingerprint.method.addInstructions(
            0,
            """
                const/4 v0, 0x1
                return v0
            """,
        )

        PackageSignatureFingerprint.method.addInstructions(
            0,
            """
                const-string v0, "$PLAY_CERT_SHA256"
                return-object v0
            """,
        )

        RequestConsentInformationFingerprint.method.addInstructions(
            0,
            """
                invoke-direct {p0, p1, p2}, Lcom/giamping/sevpn/ScreenLoadingViewModel;->initializeAdMobSdk(Landroid/app/Activity;Lcom/giamping/sevpn/viewMain;)V
                return-void
            """,
        )

        InitializeAdMobSdkFingerprint.method.addInstructions(
            0,
            """
                invoke-direct {p0, p1, p2}, Lcom/giamping/sevpn/ScreenLoadingViewModel;->initializeNext(Landroid/app/Activity;Lcom/giamping/sevpn/viewMain;)V
                return-void
            """,
        )

        AdLoadFingerprints.forEach { fingerprint ->
            fingerprint.method.addInstructions(0, "return-void")
        }

        SendConnectLogFingerprint.method.addInstructions(
            0,
            """
                sget-object v0, Lpe5;->a:Lpe5;
                return-object v0
            """,
        )
    }
}
