// SPDX-License-Identifier: GPL-3.0-only

package app.povloper.patches.youtubemusic.player.layout

import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.method

private const val WATCH_WHILE_LAYOUT = "Lcom/google/android/apps/youtube/music/watchpage/ui/WatchWhileLayout;"
private const val CARD_VIEW = "Landroidx/cardview/widget/CardView;"

/** Matches the player transition that interpolates the artwork card's size and position. */
internal val playerArtworkTransitionFingerprint = method("playerArtworkTransitionFingerprint") {
    returns("V")
    calls { returns("V"); params("Landroid/view/View;", "I", "I") }
    accesses { owner(WATCH_WHILE_LAYOUT); type(CARD_VIEW) }
    custom {
        parameterTypes.size == 3 &&
            parameterTypes.last() == "F" &&
            parameterTypes[0] == parameterTypes[1] &&
            parameterTypes[0].startsWith("L")
    }
}

/** Finds the app helper that assigns a View's x/y coordinates and requests layout. */
internal val playerViewPositionFingerprint = method("playerViewPositionFingerprint") {
    returns("V")
    params("Landroid/view/View;", "I", "I")
    calls { owner("Landroid/view/View;"); name("setX"); params("F"); returns("V") }
    calls { owner("Landroid/view/View;"); name("setY"); params("F"); returns("V") }
    calls { owner("Landroid/view/View;"); name("requestLayout"); params(); returns("V") }
}
