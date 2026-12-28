// SPDX-License-Identifier: GPL-3.0-only

package app.povloper.patches.taada

import app.povloper.patches.taada.TaadaPatchStrings
import app.reseam.patch.alwaysReturn
import app.reseam.patch.patch

val skipLicense = patch(TaadaPatchStrings.skipLicense) {
    description(TaadaPatchStrings.skipLicenseDescription)
    compatibleWith("fr.sd.taada")

    execute {
        hasActiveEntitlement.alwaysReturn(true)
        log.info("Skip license: ${hasActiveEntitlement.descriptor} now reports active access.")
    }
}
