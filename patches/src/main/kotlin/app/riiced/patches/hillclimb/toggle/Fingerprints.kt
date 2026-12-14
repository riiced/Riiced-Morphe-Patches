package app.riiced.patches.hillclimb.toggle

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

/**
 * MainActivity.openUrl(String)V — public static.
 *
 * The native engine (libgame.so) calls it through JNI to open links such as the TikTok,
 * Facebook, Instagram and Discord buttons of the game menu. The original code just starts an
 * ACTION_VIEW intent. The Java "More" dialog (onMessage case 8 / onItemClick) is no longer
 * shown by the game, and there is no visible "More apps" or "Share" button, so this is the hook.
 */
object OpenUrlFingerprint : Fingerprint(
    definingClass = "Lcom/fingersoft/game/MainActivity;",
    name = "openUrl",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf("Ljava/lang/String;")
)
