package app.riiced.patches.hillclimb.ad

import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.riiced.patches.hillclimb.shared.Constants.COMPATIBILITY_HILLCLIMB
import app.riiced.patches.hillclimb.shared.HCR_EXTENSION
import app.riiced.patches.hillclimb.shared.hookMethodStart
import app.riiced.patches.hillclimb.toggle.hillClimbModTogglePatch

/**
 * Hill Climb Racing — Ad Removal (banners + interstitials)
 *
 * Both display methods get a guard at their first instruction:
 *
 *     if (HcrMod.isEnabled()) return;
 *
 * so no banner / interstitial is ever shown while the mod is on. The patch never writes the
 * persistent `adfree` purchase flag, so switching the mod off restores the real game state.
 */
@Suppress("unused")
val hillClimbAdRemovalPatch = bytecodePatch(
    name = "Hill Climb Racing Ad Removal",
    description = "Removes banner and pop-up ads while the About switch is on; never writes a fake ad-free purchase.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)
    dependsOn(hillClimbModTogglePatch)

    execute {
        hookMethodStart(
            method = ShowBannersFingerprint.method,
            classDef = ShowBannersFingerprint.classDef as MutableClass,
            neededLocals = 1,
            smali = """
                invoke-static {}, $HCR_EXTENSION->isEnabled()Z
                move-result v0
                if-eqz v0, :real_banners
                return-void
                :real_banners
                nop
            """.trimIndent()
        )

        hookMethodStart(
            method = ShowInterstitialFingerprint.method,
            classDef = ShowInterstitialFingerprint.classDef as MutableClass,
            neededLocals = 1,
            smali = """
                invoke-static {}, $HCR_EXTENSION->isEnabled()Z
                move-result v0
                if-eqz v0, :real_interstitial
                return-void
                :real_interstitial
                nop
            """.trimIndent()
        )
    }
}
