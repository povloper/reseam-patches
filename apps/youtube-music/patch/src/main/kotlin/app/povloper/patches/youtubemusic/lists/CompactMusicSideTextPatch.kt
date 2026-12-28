// SPDX-License-Identifier: GPL-3.0-only

package app.povloper.patches.youtubemusic.lists

import app.povloper.patches.youtubemusic.YoutubeMusicPatchStrings
import app.reseam.patch.*

private const val COMPACT_TITLE_STYLE = "@style/TextAppearance.YouTubeMusic.ListItemTitle"
private const val SIDE_CARD_LAYOUT = "music_card_thumbnail_to_the_side_container"

val compactMusicSideText = patch(YoutubeMusicPatchStrings.compactMusicSideText) {
    description(YoutubeMusicPatchStrings.compactMusicSideTextDescription)
    compatibleWith("com.google.android.apps.youtube.music")
    enabledByDefault(true)

    execute {
        val paths = resources.paths("layout", SIDE_CARD_LAYOUT)
        check(paths.isNotEmpty()) { "Missing required layout: layout/$SIDE_CARD_LAYOUT" }
        resources.editXml("layout", SIDE_CARD_LAYOUT) {
            val title = findByTag("com.google.android.libraries.youtube.common.ui.YouTubeTextView")
                .singleOrNull { it["android:maxLines"] == "2" }
                ?: error("Expected one title in layout/$SIDE_CARD_LAYOUT")
            title["android:textAppearance"] = COMPACT_TITLE_STYLE
            title.removeAttribute("android:textSize")
        }

        log.info("Compact list text: set the side-card title in layout/$SIDE_CARD_LAYOUT to $COMPACT_TITLE_STYLE; other layouts and artwork are unchanged.")
    }
}
