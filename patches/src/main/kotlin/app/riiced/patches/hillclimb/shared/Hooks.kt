package app.riiced.patches.hillclimb.shared

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.util.cloneMutable
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.Method

/** Number of non-parameter registers (v0..vN) the method already has. */
private fun Method.localRegisterCount(): Int {
    val impl = implementation ?: return 0
    var parameterRegisters = if (AccessFlags.STATIC.isSet(accessFlags)) 0 else 1
    for (type in parameterTypes) {
        parameterRegisters += if (type.toString() == "J" || type.toString() == "D") 2 else 1
    }
    return impl.registerCount - parameterRegisters
}

/**
 * Injects [smali] at the very start of [method].
 *
 * The injected code may freely use v0..v[neededLocals-1]: those registers are dead at method
 * entry. If the method has fewer locals than that, it is cloned with extra registers first
 * (cloneMutable copies the parameters back into their old registers right after our block,
 * so the original body keeps working).
 *
 * The block must end with a label followed by `nop`, which is where the original code resumes.
 */
internal fun hookMethodStart(
    method: MutableMethod,
    classDef: MutableClass,
    neededLocals: Int,
    smali: String,
) {
    val missing = neededLocals - method.localRegisterCount()
    if (missing <= 0) {
        method.addInstructions(0, smali)
        return
    }

    val clone = method.cloneMutable(additionalRegisters = missing)
    clone.addInstructions(0, smali)
    classDef.methods.remove(method)
    classDef.methods.add(clone)
}
