package app.riiced.patches.hillclimb.toggle

import app.riiced.patches.hillclimb.shared.Constants.COMPATIBILITY_HILLCLIMB
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter

private const val MAIN_ACTIVITY = "Lcom/fingersoft/game/MainActivity;"
private const val LONG_CLICK_INTERFACE = "Landroid/widget/AdapterView\$OnItemLongClickListener;"
private const val MOD_PREFS = "hcr_morphe_mod"
private const val MOD_KEY = "enabled"

/** Adds the hidden About long-press switch used by the other HCR runtime patches. */
@Suppress("unused")
val hillClimbModTogglePatch = bytecodePatch(
    name = "Hill Climb Racing Mod Toggle",
    description = "Hold About in Settings to toggle the selected HCR patches without restarting the game.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)

    execute {
        val activity = OnMoreDialogFingerprint.classDef as MutableClass
        if (!activity.interfaces.contains(LONG_CLICK_INTERFACE)) {
            activity.interfaces.add(LONG_CLICK_INTERFACE)
        }

        addHelperMethods(activity)
        OnMoreDialogFingerprint.method.addInstructions(
            OnMoreDialogFingerprint.instructionMatches[2].index + 1,
            "invoke-virtual {p1, p0}, Landroid/widget/AdapterView;->setOnItemLongClickListener(Landroid/widget/AdapterView\$OnItemLongClickListener;)V"
        )
    }
}

private fun addHelperMethods(activity: MutableClass) {
    if (activity.methods.none { it.name == "isHcrModEnabled" }) {
        activity.methods.add(
            ImmutableMethod(
                    MAIN_ACTIVITY,
                    "isHcrModEnabled",
                    emptyList(),
                    "Z",
                    AccessFlags.PUBLIC.value or AccessFlags.STATIC.value,
                    null,
                    null,
                    MutableMethodImplementation(3)
                ).toMutable().apply {
                addInstructions(0, """
                    sget-object v0, $MAIN_ACTIVITY->mActivityInstance:$MAIN_ACTIVITY
                    if-eqz v0, :disabled
                    const-string v1, "$MOD_PREFS"
                    const/4 v2, 0x0
                    invoke-virtual {v0, v1, v2}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;
                    move-result-object v0
                    const-string v1, "$MOD_KEY"
                    const/4 v2, 0x0
                    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z
                    move-result v0
                    return v0
                    :disabled
                    const/4 v0, 0x0
                    return v0
                """.trimIndent())
            }
        )
    }

    if (activity.methods.none { it.name == "toggleHcrMod" }) {
        activity.methods.add(
            ImmutableMethod(
                    MAIN_ACTIVITY,
                    "toggleHcrMod",
                    emptyList(),
                    "V",
                    AccessFlags.PUBLIC.value,
                    null,
                    null,
                    MutableMethodImplementation(5)
                ).toMutable().apply {
                addInstructions(0, """
                    const-string v0, "$MOD_PREFS"
                    const/4 v1, 0x0
                    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;
                    move-result-object v0
                    const-string v1, "$MOD_KEY"
                    const/4 v2, 0x0
                    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z
                    move-result v2
                    xor-int/lit8 v2, v2, 0x1
                    move v3, v2
                    invoke-interface {v0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences${'$'}Editor;
                    move-result-object v0
                    const-string v1, "$MOD_KEY"
                    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences${'$'}Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences${'$'}Editor;
                    move-result-object v0
                    invoke-interface {v0}, Landroid/content/SharedPreferences${'$'}Editor;->apply()V
                    if-nez v2, :show_toggle_state
                    const-string v0, "iap_db"
                    const/4 v1, 0x0
                    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;
                    move-result-object v0
                    invoke-interface {v0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences${'$'}Editor;
                    move-result-object v0
                    const-string v1, "adfree"
                    const/4 v2, 0x0
                    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences${'$'}Editor;->putInt(Ljava/lang/String;I)Landroid/content/SharedPreferences${'$'}Editor;
                    move-result-object v0
                    invoke-interface {v0}, Landroid/content/SharedPreferences${'$'}Editor;->apply()V
                    sput v2, Lcom/fingersoft/game/InAppPurchaseStore;->mAdFree:I
                    :show_toggle_state
                    if-eqz v3, :mod_off
                    const-string v1, "Hill Climb mod: ON"
                    goto :show_toast
                    :mod_off
                    const-string v1, "Hill Climb mod: OFF"
                    :show_toast
                    const/4 v2, 0x0
                    invoke-static {p0, v1, v2}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;
                    move-result-object v0
                    invoke-virtual {v0}, Landroid/widget/Toast;->show()V
                    :toggle_done
                    return-void
                """.trimIndent())
            }
        )
    }

    if (activity.methods.none { it.name == "onItemLongClick" }) {
        activity.methods.add(
            ImmutableMethod(
                    MAIN_ACTIVITY,
                    "onItemLongClick",
                    listOf(
                        ImmutableMethodParameter("Landroid/widget/AdapterView;", null, null),
                        ImmutableMethodParameter("Landroid/view/View;", null, null),
                        ImmutableMethodParameter("I", null, null),
                        ImmutableMethodParameter("J", null, null)
                    ),
                    "Z",
                    AccessFlags.PUBLIC.value,
                    null,
                    null,
                    MutableMethodImplementation(8)
                ).toMutable().apply {
                addInstructions(0, """
                    const/4 v0, 0x2
                    if-ne p3, v0, :not_about
                    invoke-virtual {p0}, $MAIN_ACTIVITY->toggleHcrMod()V
                    const/4 v0, 0x1
                    return v0
                    :not_about
                    const/4 v0, 0x0
                    return v0
                """.trimIndent())
            }
        )
    }
}
