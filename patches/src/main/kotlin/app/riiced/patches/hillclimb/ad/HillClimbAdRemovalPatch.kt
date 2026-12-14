package app.riiced.patches.hillclimb.ad

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.patch.bytecodePatch
import app.riiced.patches.hillclimb.shared.Constants.COMPATIBILITY_HILLCLIMB
import app.riiced.patches.hillclimb.toggle.hillClimbModTogglePatch

/**
 * Hill Climb Racing — Complete Ad Removal (banners + interstitials + ad-free)
 *
 * Two runtime-gated layers, verified against the supplied 1.75.0 APK:
 *
 * 1. Banner suppression: CFirebaseAds.showBanners()V is bypassed only while
 *    MainActivity.isHcrModEnabled() is true.
 *    CFirebaseBannerProvider.show(Z) is only ever called from this method, so
 *    no banner can be displayed. MainActivity.showBanners()V simply delegates.
 *
 * 2. Interstitial suppression: CFirebaseAds.showInterstitial(String)V is
 *    bypassed only while the switch is enabled. CFirebaseInterstitial.show(String) is only ever
 *    called from this method, so no interstitial can be displayed. The JNI
 *    entry MainActivity.showInterstitialFromGame(...) simply delegates.
 *
 * The patch never writes the persistent `adfree` purchase flag, so disabling
 * the switch restores the game's real ad/purchase state.
 */
@Suppress("unused")
val hillClimbAdRemovalPatch = bytecodePatch(
    name = "Hill Climb Racing Ad Removal",
    description = "Removes banner and pop-up ads only while the About long-press switch is enabled; never writes a fake ad-free purchase.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)
    dependsOn(hillClimbModTogglePatch)

    execute {
        val banners = ShowBannersFingerprint.method.cloneMutable(additionalRegisters = 1)
        banners.addInstructionsWithLabels(0, """
            invoke-static {}, Lcom/fingersoft/game/MainActivity;->isHcrModEnabled()Z
            move-result v0
            if-eqz v0, :real_banners
            return-void
            :real_banners
            nop
        """.trimIndent())
        val bannerClass = mutableClassDefBy(ShowBannersFingerprint.definingClass)
        bannerClass.methods.remove(ShowBannersFingerprint.method)
        bannerClass.methods.add(banners)

        val interstitial = ShowInterstitialFingerprint.method.cloneMutable(additionalRegisters = 1)
        interstitial.addInstructionsWithLabels(0, """
            invoke-static {}, Lcom/fingersoft/game/MainActivity;->isHcrModEnabled()Z
            move-result v0
            if-eqz v0, :real_interstitial
            return-void
            :real_interstitial
            nop
        """.trimIndent())
        val interstitialClass = mutableClassDefBy(ShowInterstitialFingerprint.definingClass)
        interstitialClass.methods.remove(ShowInterstitialFingerprint.method)
        interstitialClass.methods.add(interstitial)
    }
}
