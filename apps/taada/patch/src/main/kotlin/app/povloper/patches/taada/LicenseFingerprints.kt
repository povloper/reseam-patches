// SPDX-License-Identifier: GPL-3.0-only

package app.povloper.patches.taada

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

internal val subscriptionState =
    klass("subscriptionState") {
        enumConstants("NO_SUBSCRIPTION", "FREE_TRIAL", "SUBSCRIBED", "LIFETIME")
    }

internal val hasActiveEntitlement =
    method("hasActiveEntitlement") {
        inClass(subscriptionState)
        returns(Type.Boolean)
    }
