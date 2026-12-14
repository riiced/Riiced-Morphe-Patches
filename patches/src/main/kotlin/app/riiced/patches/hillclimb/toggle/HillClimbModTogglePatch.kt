package app.riiced.patches.hillclimb.toggle

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.riiced.patches.hillclimb.shared.Constants.COMPATIBILITY_HILLCLIMB
import app.riiced.patches.hillclimb.shared.HCR_EXTENSION
import app.riiced.patches.hillclimb.shared.hillClimbExtensionPatch

/**
 * Hill Climb Racing — Mod Toggle
 *
 * Inserts two instructions at the very start of MainActivity.moreApps() (static, no arguments):
 *
 *     HcrMod.onMoreApps()
 *     return
 *
 * No registers are used, so nothing the original method needs can be overwritten. The game's
 * native More screen calls this method when "More apps" is tapped, so tapping it toggles the
 * mod instead of opening the Play Store. All the logic lives in the HcrMod extension.
 */
@Suppress("unused")
val hillClimbModTogglePatch = bytecodePatch(
    name = "Hill Climb Racing Mod Toggle",
    description = "Tap \"More apps\" in the More menu to switch the Hill Climb patches on/off without reinstalling. They are OFF by default.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)
    dependsOn(hillClimbExtensionPatch)

    execute {
        MoreAppsFingerprint.method.addInstructions(
            0,
            """
                invoke-static {}, $HCR_EXTENSION->onMoreApps()V
                return-void
            """.trimIndent()
        )
    }
}
