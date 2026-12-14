package app.riiced.patches.hillclimb.ad

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.riiced.patches.hillclimb.shared.Constants.COMPATIBILITY_HILLCLIMB
import app.riiced.patches.hillclimb.shared.HCR_EXTENSION
import app.riiced.patches.hillclimb.shared.hookMethodStart
import app.riiced.patches.hillclimb.toggle.hillClimbModTogglePatch
import com.android.tools.smali.dexlib2.AccessFlags

private const val MAIN_ACTIVITY = "Lcom/fingersoft/game/MainActivity;"

/**
 * Hill Climb Racing — Instant Rewarded Video Rewards
 *
 * 1. CFirebaseAds.isRewardedVideoLoaded() reports "ready" while the mod is on, so the engine
 *    never shows the "Is your Internet connection enabled?" dialog (ad networks blocked).
 * 2. MainActivity.playRewardedVideoAd(String, int) skips the ad and fires the same two native
 *    callbacks the ad SDK would (onVideoStartedSuccess, onVideoCompletedSuccess). These are
 *    stable JNI entry points, unlike the compiler-numbered synthetic lambdas.
 *
 * The two native methods are looked up in the dex at patch time and must be static no-arg
 * methods; if they are not, patching fails with a clear message instead of producing an APK
 * that crashes at runtime.
 */
@Suppress("unused")
val hillClimbRewardedVideoPatch = bytecodePatch(
    name = "Hill Climb Racing Instant Rewarded Video Rewards",
    description = "Rewarded ads pay out instantly — no video plays; the game gives you the reward as if you had watched the whole ad.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)
    dependsOn(hillClimbModTogglePatch)

    execute {
        val mainClass = PlayRewardedVideoAdFingerprint.classDef as MutableClass

        fun requireStaticNative(name: String) {
            val method = mainClass.methods.firstOrNull { it.name == name && it.parameterTypes.isEmpty() }
                ?: throw PatchException("MainActivity.$name() not found - is the APK really version 1.75.0?")
            if (!AccessFlags.STATIC.isSet(method.accessFlags)) {
                throw PatchException("MainActivity.$name() is not static, cannot call it from playRewardedVideoAd.")
            }
        }
        requireStaticNative("onVideoStartedSuccess")
        requireStaticNative("onVideoCompletedSuccess")

        hookMethodStart(
            method = IsRewardedVideoLoadedFingerprint.method,
            classDef = IsRewardedVideoLoadedFingerprint.classDef as MutableClass,
            neededLocals = 1,
            smali = """
                invoke-static {}, $HCR_EXTENSION->isEnabled()Z
                move-result v0
                if-eqz v0, :real_loaded
                const/4 v0, 0x1
                return v0
                :real_loaded
                nop
            """.trimIndent()
        )

        hookMethodStart(
            method = PlayRewardedVideoAdFingerprint.method,
            classDef = mainClass,
            neededLocals = 1,
            smali = """
                invoke-static {}, $HCR_EXTENSION->isEnabled()Z
                move-result v0
                if-eqz v0, :real_rewarded
                invoke-static {}, $MAIN_ACTIVITY->onVideoStartedSuccess()V
                invoke-static {}, $MAIN_ACTIVITY->onVideoCompletedSuccess()V
                return-void
                :real_rewarded
                nop
            """.trimIndent()
        )
    }
}
