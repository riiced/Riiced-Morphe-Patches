package app.riiced.patches.hillclimb.toggle

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.riiced.patches.hillclimb.shared.Constants.COMPATIBILITY_HILLCLIMB
import app.riiced.patches.hillclimb.shared.HCR_EXTENSION
import app.riiced.patches.hillclimb.shared.hillClimbExtensionPatch

/**
 * Hill Climb Racing — Mod Toggle
 *
 * Adds one static call at the very first instruction of MainActivity.onItemClick:
 *
 *     HcrMod.onMoreItemClick(this, adapterView, view, position)
 *
 * It needs NO registers of its own (invoke-static/range straight on p0..p3), so it cannot
 * overwrite anything the original method uses. The old version injected code right before
 * Dialog.dismiss() and clobbered v0/v1, which the original code still needed there. That made
 * the bytecode verifier reject MainActivity and the game crashed on launch.
 *
 * All the real work (preferences, toast) is plain Java in the HcrMod extension.
 */
@Suppress("unused")
val hillClimbModTogglePatch = bytecodePatch(
    name = "Hill Climb Racing Mod Toggle",
    description = "Tap About in the More menu to switch the Hill Climb patches on/off without reinstalling. They are OFF by default.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)
    dependsOn(hillClimbExtensionPatch)

    execute {
        OnMoreItemClickFingerprint.method.addInstructions(
            0,
            """
                invoke-static/range { p0 .. p3 }, $HCR_EXTENSION->onMoreItemClick(Landroid/content/Context;Landroid/widget/AdapterView;Landroid/view/View;I)V
            """.trimIndent()
        )
    }
}
