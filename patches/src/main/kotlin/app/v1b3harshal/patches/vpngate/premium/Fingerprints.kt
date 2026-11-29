package app.v1b3harshal.patches.vpngate.premium

import app.morphe.patcher.Fingerprint

/**
 * The app's single premium gate: BaseViewModel.isZeroAds(Context).
 *
 * The "remove ads" package (Play Billing day codes, 30/90/180/365 days,
 * or a redeemed GPA order id) persists entitlement in local preferences;
 * this method returns true iff the DATA-ZEROADS preference is a non-empty
 * string. Everything premium flows through it: ad loading at startup
 * (ScreenLoadingViewModel.loadAds), banner ads on the dashboard and
 * server list, the connect-dialog interstitials, and
 * ScreenDashboardViewModel.requestStartVpn, which branches on it to set
 * the VPN session time to -1 (the unlimited sentinel; free users get
 * 1800s on GP servers / 3600s on SE servers from DATA-TIMEGP/DATA-TIMESE).
 *
 * Verified against VPN Gate 20261111 and 20261202 (com.giamping.sevpn)
 * by dex read: the method body loads the "DATA-ZEROADS" preference via
 * Utils.loadPrefs and returns its non-emptiness (20261202 additionally
 * requires a non-empty "DATA-ORDERID"); the string literal is part of
 * the fingerprint so a same-named method elsewhere cannot match.
 */
object IsZeroAdsFingerprint : Fingerprint(
    definingClass = "Lcom/giamping/sevpn/BaseViewModel;",
    name = "isZeroAds",
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;"),
    strings = listOf("DATA-ZEROADS"),
)

/**
 * The startup ad-SDK bootstrap: ScreenLoadingViewModel.initializeAdMobSdk.
 *
 * It is called unconditionally after the consent step and, on entry,
 * flips its AtomicBoolean guard, initialises Google MobileAds
 * synchronously, then initialises IronSource/Unity and only afterwards
 * calls initializeNext (which navigates to the dashboard). If the
 * Google ads service is unavailable the init never returns, leaving the
 * app stuck on "Connecting...". The patch replaces the body with a
 * direct call to initializeNext, which also skips loadAds because the
 * guard stays false.
 */
object InitializeAdMobSdkFingerprint : Fingerprint(
    definingClass = "Lcom/giamping/sevpn/ScreenLoadingViewModel;",
    name = "initializeAdMobSdk",
    returnType = "V",
    parameters = listOf("Landroid/app/Activity;", "Lcom/giamping/sevpn/viewMain;"),
    strings = listOf("Initializing..."),
)

/**
 * The Google UMP consent step: ScreenLoadingViewModel.requestConsentInformation.
 *
 * Called after the startup config fetch. It drives the UMP SDK, which
 * needs a working Google ads service; when that service is unavailable
 * the callback never fires and the app sits on "Connecting..." forever.
 * The patch redirects it to initializeAdMobSdk, which is itself
 * redirected to initializeNext, so startup always completes.
 */
object RequestConsentInformationFingerprint : Fingerprint(
    definingClass = "Lcom/giamping/sevpn/ScreenLoadingViewModel;",
    name = "requestConsentInformation",
    returnType = "V",
    parameters = listOf("Landroid/app/Activity;", "Lcom/giamping/sevpn/viewMain;"),
)

/**
 * The post-connect telemetry coroutine:
 * ScreenDashboardViewModel$requestStartVpn$sendConnectLog$1$1.invokeSuspend.
 *
 * After the tunnel starts, requestStartVpn sends magicnum=6 ("CONNECT")
 * with the order id and the session time. 20261202 rejects a premium
 * session with no purchase order id with "INVALID", then does three
 * things that break a patched build: it stops the VPN
 * (requestStopVpn), it calls handleAuthFailure which writes
 * DATA-INVALID=1 and clears DATA-ZEROADS, and it calls
 * finishAffinity(1000) so the activity disappears. DATA-INVALID then
 * makes every later launch take the "launched too quickly" branch and
 * close after three seconds.
 *
 * The telemetry reply has no effect on the tunnel itself (the VPN
 * service is already running), so the patch stubs this coroutine out:
 * no connect log is sent, the reply is never inspected, and the tunnel
 * stays up. Manual disconnect and startup cleanup use different code
 * paths and are unaffected.
 */
object SendConnectLogFingerprint : Fingerprint(
    definingClass = "Lcom/giamping/sevpn/ScreenDashboardViewModel\$requestStartVpn\$sendConnectLog\$1\$1;",
    name = "invokeSuspend",
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    strings = listOf("magicnum=6&", "INVALID"),
)

/**
 * The APK signature the startup config request reports: Utils.getPackageSignature.
 *
 * It hashes the installed signing certificate and sends it to the config
 * endpoint. A build signed with a test key therefore sends the wrong hash
 * and the endpoint never returns usable config, so startup stays on
 * "Connecting..." (observed on 20261202). The patch pins the value to the
 * original Play certificate SHA-256 that the server expects. This does not
 * forge a purchase or an order id: it only tells the config server which
 * official build the client is derived from.
 */
object PackageSignatureFingerprint : Fingerprint(
    definingClass = "Lcom/giamping/sevpn/Utils;",
    name = "getPackageSignature",
    returnType = "Ljava/lang/String;",
    parameters = listOf("Landroid/content/Context;"),
)

/**
 * Every ad loader in com.giamping.sevpn.Ads.
 *
 * 20261202 loads ads from the dashboard and server-list lifecycle
 * observers without consulting isZeroAds, so pinning the premium reader
 * is not enough. Pinning each loader to return-void means no ad request
 * is ever made and no ad slot is ever populated.
 */
val AdLoadFingerprints = listOf(
    "loadAppOpen",
    "loadBannerA",
    "loadBannerB",
    "loadBannerIsA",
    "loadBannerIsB",
    "loadInterA",
    "loadInterB",
    "loadInterIsA",
    "loadInterIsB",
    "loadNativeA",
    "loadNativeB",
    "loadNativeIs",
    "loadRewarded",
    "loadRewardedInter",
    "loadRewardedIs",
).map { name ->
    Fingerprint(
        definingClass = "Lcom/giamping/sevpn/Ads;",
        name = name,
        returnType = "V",
        parameters = listOf("Landroid/app/Activity;"),
    )
}
