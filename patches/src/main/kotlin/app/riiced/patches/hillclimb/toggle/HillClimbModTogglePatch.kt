package app.riiced.patches.hillclimb.toggle

import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.patch.bytecodePatch
import app.riiced.patches.hillclimb.shared.Constants.COMPATIBILITY_HILLCLIMB
import app.riiced.patches.hillclimb.shared.HCR_EXTENSION
import app.riiced.patches.hillclimb.shared.hillClimbExtensionPatch
import app.riiced.patches.hillclimb.shared.hookMethodStart

/**
 * Hill Climb Racing — Mod Toggle
 *
 * Hooks the start of MainActivity.openUrl(String), which the game's native menu calls for its
 * link buttons. The hook asks the extension whether the URL is the TikTok link:
 *
 *     if (HcrMod.onOpenUrl(url)) return;   // toggled the mod, do not open TikTok
 *
 * Every other URL goes on to the original code untouched. hookMethodStart makes sure the
 * method has a free register for the result, so nothing the original code needs is overwritten.
 * All the logic lives in the HcrMod extension.
 */
@Suppress("unused")
val hillClimbModTogglePatch = bytecodePatch(
    name = "Hill Climb Racing Mod Toggle",
    description = "Tap the TikTok button in the game menu to switch the Hill Climb patches on/off without reinstalling. They are OFF by default.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)
    dependsOn(hillClimbExtensionPatch)

    execute {
        hookMethodStart(
            method = OpenUrlFingerprint.method,
            classDef = OpenUrlFingerprint.classDef as MutableClass,
            neededLocals = 1,
            smali = """
                invoke-static { p0 }, $HCR_EXTENSION->onOpenUrl(Ljava/lang/String;)Z
                move-result v0
                if-eqz v0, :hcr_open_normally
                return-void
                :hcr_open_normally
                nop
            """.trimIndent()
        )
    }
}
