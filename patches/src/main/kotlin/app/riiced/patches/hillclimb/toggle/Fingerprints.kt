package app.riiced.patches.hillclimb.toggle

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import com.android.tools.smali.dexlib2.AccessFlags

/** MainActivity.onItemClick: click listener of the More dialog (the About row is position 2). */
object OnMoreItemClickFingerprint : Fingerprint(
    definingClass = "Lcom/fingersoft/game/MainActivity;",
    name = "onItemClick",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf(
        "Landroid/widget/AdapterView;",
        "Landroid/view/View;",
        "I",
        "J"
    ),
    filters = listOf(
        methodCall(definingClass = "Landroid/app/Dialog;", name = "dismiss")
    )
)
