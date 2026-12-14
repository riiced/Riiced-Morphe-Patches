/*
 * Copyright (C) 2026 hxreborn
 * SPDX-License-Identifier: GPL-3.0-only
 */
package app.riiced.patches.blockit.shared.pairip

import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.riiced.patches.blockit.shared.Constants

private const val BLOCKIT_LICENSE_CLIENT_CLASS = "Lcom/pairip/licensecheck/LicenseClient;"

val removeBlockitPairipProtectionPatch: Patch = patch {
    compatibleWith(Constants.BLOCKIT)

    execute {
        if (classDefByOrNull(BLOCKIT_LICENSE_CLIENT_CLASS) == null) return@execute
        InitializeLicenseCheckFingerprint.method.returnEarly()
    }
}
