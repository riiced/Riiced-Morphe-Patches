/*
 * Copyright (C) 2026 hxreborn
 * SPDX-License-Identifier: GPL-3.0-only
 */
package app.riiced.patches.blockit.shared

import app.morphe.patcher.patch.patch

internal val blockitFreeParachutesExtensionPatch = patch {
    extendWith("extensions/blockit.mpe")
}
