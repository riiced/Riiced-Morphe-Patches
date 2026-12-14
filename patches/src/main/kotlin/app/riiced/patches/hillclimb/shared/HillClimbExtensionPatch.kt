package app.riiced.patches.hillclimb.shared

import app.morphe.patcher.patch.patch

/** Smali descriptor of the runtime helper in extensions/hillclimb. */
internal const val HCR_EXTENSION = "Lapp/riiced/extension/hillclimb/HcrMod;"

/** Merges the compiled extension (HcrMod) into the patched app. */
internal val hillClimbExtensionPatch = patch {
    extendWith("extensions/hillclimb.mpe")
}
