package app.riiced.patches.hillclimb.ad

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import com.android.tools.smali.dexlib2.AccessFlags

/**
 * CFirebaseAds.showBanners()V — public, no params. Displays the banner ad.
 *
 * CFirebaseBannerProvider.show(Z) is invoked from exactly this one method, so skipping it
 * kills the whole Java-side banner display path (MainActivity.showBanners()V only delegates).
 *
 * Filters in exact instruction order:
 *   0. iget-object ...CFirebaseAds->mFirebaseBanner
 *   1. invoke-interface ...CFirebaseBannerProvider->show
 */
object ShowBannersFingerprint : Fingerprint(
    definingClass = "Lcom/fingersoft/game/firebase/CFirebaseAds;",
    name = "showBanners",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf(),
    filters = listOf(
        fieldAccess(smali = "Lcom/fingersoft/game/firebase/CFirebaseAds;->mFirebaseBanner:Lcom/fingersoft/game/firebase/CFirebaseBannerProvider;"),
        methodCall(definingClass = "Lcom/fingersoft/game/firebase/CFirebaseBannerProvider;", name = "show")
    )
)

/**
 * CFirebaseAds.showInterstitial(String)V — public, one String param.
 *
 * CFirebaseInterstitial.show(String) is invoked from exactly this one method, so skipping it
 * kills the whole Java-side interstitial path (MainActivity.showInterstitialFromGame only delegates).
 *
 * Filters in exact instruction order:
 *   0. iget-object ...CFirebaseAds->mFirebaseInterstitial
 *   1. invoke-virtual ...CFirebaseInterstitial->show
 */
object ShowInterstitialFingerprint : Fingerprint(
    definingClass = "Lcom/fingersoft/game/firebase/CFirebaseAds;",
    name = "showInterstitial",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf("Ljava/lang/String;"),
    filters = listOf(
        fieldAccess(smali = "Lcom/fingersoft/game/firebase/CFirebaseAds;->mFirebaseInterstitial:Lcom/fingersoft/game/firebase/CFirebaseInterstitial;"),
        methodCall(definingClass = "Lcom/fingersoft/game/firebase/CFirebaseInterstitial;", name = "show")
    )
)
