/*
 * Copyright (C) 2026 hxreborn
 * SPDX-License-Identifier: GPL-3.0-only
 */
package app.riiced.patches.blockit.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    val BLOCKIT = Compatibility(
        name = "Blockit",
        packageName = "com.hypenet.focused",
        apkFileType = ApkFileType.APKS,
        appIconColor = 0xE3E1DD,
        signatures = setOf(
            "2ae4c0e21d3b244c69d6f122c2a1df907ac4c8d08f21c74425ff63c2b74efb1b",
        ),
        targets = listOf(
            AppTarget(version = "2.2.9", versionCode = 154, minSdk = 28),
        ),
    )
}
