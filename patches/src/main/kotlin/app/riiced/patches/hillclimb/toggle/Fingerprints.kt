package app.riiced.patches.hillclimb.toggle

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

/**
 * MainActivity.moreApps()V — public static, no parameters.
 *
 * The game's native More screen (libgame.so) calls it through JNI when "More apps" is tapped;
 * the original code only opens the Play Store search for Fingersoft. The Java "More" dialog
 * (onMessage case 8 / onItemClick) is no longer shown by the game, so it cannot be used.
 */
object MoreAppsFingerprint : Fingerprint(
    definingClass = "Lcom/fingersoft/game/MainActivity;",
    name = "moreApps",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf()
)
