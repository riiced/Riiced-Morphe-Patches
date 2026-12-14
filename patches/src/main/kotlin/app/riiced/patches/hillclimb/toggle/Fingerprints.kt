package app.riiced.patches.hillclimb.toggle

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags

/** MainActivity.onMessage: builds the More/About ListView and installs its click listener. */
object OnMoreDialogFingerprint : Fingerprint(
    definingClass = "Lcom/fingersoft/game/MainActivity;",
    name = "onMessage",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf("I", "Ljava/lang/String;"),
    filters = listOf(
        string("More"),
        methodCall(definingClass = "Landroid/widget/ListView;", name = "setAdapter"),
        methodCall(definingClass = "Landroid/widget/AdapterView;", name = "setOnItemClickListener")
    )
)

/** MainActivity.onItemClick: the APK dispatches the About row as position 2. */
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
