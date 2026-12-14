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
private const val MOD_PREFS = "hcr_morphe_mod"
private const val MOD_KEY = "enabled"
private const val DEBUG_TAG = "HCR_MOD_DEBUG"

/** Adds a reliable one-tap About switch based on the APK's real onItemClick callback. */
@Suppress("unused")
val hillClimbModTogglePatch = bytecodePatch(
    name = "Hill Climb Racing Mod Toggle",
    description = "Tap About in the More menu to toggle the selected HCR patches without restarting the game.",
    default = true
) {
    compatibleWith(COMPATIBILITY_HILLCLIMB)

    execute {
        val activity = OnMoreItemClickFingerprint.classDef as MutableClass
        addHelperMethods(activity)
        val dismissMatch = OnMoreItemClickFingerprint.instructionMatches.first()
        OnMoreItemClickFingerprint.method.addInstructions(
            dismissMatch.index,
            """
                const-string v1, "[01] onItemClick hook reached|"
                invoke-virtual {p0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                const/4 v0, 0x2
                if-ne p3, v0, :real_about_click
                invoke-virtual {p0}, $MAIN_ACTIVITY->toggleHcrMod()V
                :real_about_click
                nop
            """.trimIndent()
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
                    const-string v1, "[02] isHcrModEnabled entered|"
                    invoke-virtual {v0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    const-string v1, "[03] activity instance nonnull|"
                    invoke-virtual {v0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    const-string v1, "$MOD_PREFS"
                    const/4 v2, 0x0
                    invoke-virtual {v0, v1, v2}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;
                    move-result-object v0
                    const-string v1, "[04] mod preferences opened|"
                    invoke-virtual {v0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    const-string v1, "$MOD_KEY"
                    const/4 v2, 0x0
                    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z
                    move-result v0
                    sget-object v2, $MAIN_ACTIVITY->mActivityInstance:$MAIN_ACTIVITY
                    const-string v1, "[05] mod preference read|"
                    invoke-virtual {v2, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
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
                    const-string v0, "[06] toggleHcrMod entered|"
                    invoke-virtual {p0, v0}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    const-string v0, "[07] opening mod preferences|"
                    invoke-virtual {p0, v0}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    const-string v0, "$MOD_PREFS"
                    const/4 v1, 0x0
                    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;
                    move-result-object v0
                    const-string v1, "[08] mod preferences opened in toggle|"
                    invoke-virtual {p0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    const-string v1, "$MOD_KEY"
                    const/4 v2, 0x0
                    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z
                    move-result v2
                    xor-int/lit8 v2, v2, 0x1
                    move v3, v2
                    const-string v1, "[09] new toggle state calculated|"
                    invoke-virtual {p0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    invoke-interface {v0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences${'$'}Editor;
                    move-result-object v0
                    const-string v1, "$MOD_KEY"
                    invoke-interface {v0, v1, v2}, Landroid/content/SharedPreferences${'$'}Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences${'$'}Editor;
                    move-result-object v0
                    invoke-interface {v0}, Landroid/content/SharedPreferences${'$'}Editor;->apply()V
                    const-string v1, "[10] toggle preference saved|"
                    invoke-virtual {p0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    if-nez v2, :show_toggle_state
                    const-string v1, "[11] clearing adfree state|"
                    invoke-virtual {p0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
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
                    const-string v1, "[12] adfree state cleared|"
                    invoke-virtual {p0, v1}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
                    :show_toggle_state
                    if-eqz v3, :mod_off
                    const-string v1, "Hill Climb mod: ON"
                    goto :show_toast
                    :mod_off
                    const-string v1, "Hill Climb mod: OFF"
                    :show_toast
                    const-string v0, "[13] showing toggle toast|"
                    invoke-virtual {p0, v0}, $MAIN_ACTIVITY->writeHcrDebugLog(Ljava/lang/String;)V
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

    if (activity.methods.none { it.name == "writeHcrDebugLog" }) {
        activity.methods.add(
            ImmutableMethod(
                MAIN_ACTIVITY,
                "writeHcrDebugLog",
                listOf(ImmutableMethodParameter("Ljava/lang/String;", null, null)),
                "V",
                AccessFlags.PUBLIC.value,
                null,
                null,
                MutableMethodImplementation(5)
            ).toMutable().apply {
                addInstructions(0, """
                    const/4 v0, 0x0
                    invoke-virtual {p0, v0}, Landroid/content/Context;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;
                    move-result-object v0
                    const-string v1, "hcr_mod_debug.txt"
                    new-instance v2, Ljava/io/File;
                    invoke-direct {v2, v0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V
                    new-instance v0, Ljava/io/FileOutputStream;
                    const/4 v1, 0x1
                    invoke-direct {v0, v2, v1}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;Z)V
                    invoke-virtual {p1}, Ljava/lang/String;->getBytes()[B
                    move-result-object v1
                    invoke-virtual {v0, v1}, Ljava/io/FileOutputStream;->write([B)V
                    invoke-virtual {v0}, Ljava/io/FileOutputStream;->close()V
                    return-void
                """.trimIndent())
            }
        )
    }

}
