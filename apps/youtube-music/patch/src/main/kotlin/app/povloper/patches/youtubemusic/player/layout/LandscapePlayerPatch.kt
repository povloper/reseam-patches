// SPDX-License-Identifier: GPL-3.0-only

package app.povloper.patches.youtubemusic.player.layout

import app.reseam.patch.*
import app.povloper.patches.youtubemusic.YoutubeMusicPatchStrings

private const val PLAYER_LAYOUT = "watch_while_layout"
private const val PLAYER_CONTROLS_LAYOUT = "music_controls_overlay"
private const val WATCH_WHILE_LAYOUT = "Lcom/google/android/apps/youtube/music/watchpage/ui/WatchWhileLayout;"
private const val PLAYER_ARTWORK_SIZE_DP = 140f
private const val PLAYER_ARTWORK_TOP_DP = 24f
private const val PLAYER_TITLE_TRANSLATION_DP = 140

val landscapePlayerLayout = patch(YoutubeMusicPatchStrings.landscapePlayerLayout) {
    description(YoutubeMusicPatchStrings.landscapePlayerLayoutDescription)
    compatibleWith("com.google.android.apps.youtube.music"("9.15.51"))
    enabledByDefault(true)

    execute {
        val titleId = checkNotNull(resources.id("id", "title")) { "Missing player title ID" }
        val artistId = checkNotNull(resources.id("id", "artist")) { "Missing player artist ID" }
        val currentSongId = checkNotNull(resources.id("id", "current_song_view")) { "Missing current song row ID" }
        val actionBarId = checkNotNull(resources.id("id", "video_action_bar")) { "Missing player action row ID" }
        val collapseButtonId = checkNotNull(resources.id("id", "player_collapse_button")) {
            "Missing player collapse button ID"
        }
        val contextualMenuId = checkNotNull(resources.id("id", "contextual_menu")) {
            "Missing player overflow menu ID"
        }
        val watchFragmentContainerId = checkNotNull(resources.id("id", "watch_fragment_container")) {
            "Missing player artwork container ID"
        }
        val switchId = checkNotNull(resources.id("id", "audio_video_switch_pill_container")) { "Missing audio/video switch ID" }
        val watchWhileLayout = klass(WATCH_WHILE_LAYOUT)
        val watchWhileLayoutOnLayout = watchWhileLayout.method("onLayout") {
            params("Z", "I", "I", "I", "I")
        }
        val paths = resources.paths("layout", PLAYER_LAYOUT)
        check(paths.isNotEmpty()) { "Missing required layout: layout/$PLAYER_LAYOUT" }
        val component = checkNotNull(resources.owningComponent("layout", PLAYER_LAYOUT)) {
            "No component defines layout/$PLAYER_LAYOUT"
        }

        paths.forEach { path ->
            files.component(component).editXml(path) {
                val title = root.descendants()
                    .singleOrNull { resourceRef(it["android:id"].orEmpty()) == titleId }
                    ?: error("Missing or ambiguous player title in $path")
                val artist = root.descendants()
                    .singleOrNull { resourceRef(it["android:id"].orEmpty()) == artistId }
                    ?: error("Missing or ambiguous player artist in $path")
                val actionBar = root.descendants()
                    .singleOrNull { resourceRef(it["android:id"].orEmpty()) == actionBarId }
                    ?: error("Missing or ambiguous player action row in $path")
                val watchFragmentContainer = root.descendants()
                    .singleOrNull { resourceRef(it["android:id"].orEmpty()) == watchFragmentContainerId }
                    ?: error("Missing or ambiguous player artwork container in $path")
                val switch = root.descendants()
                    .singleOrNull { resourceRef(it["android:id"].orEmpty()) == switchId }
                    ?: error("Missing or ambiguous audio/video switch in $path")
                val currentSong = root.descendants()
                    .singleOrNull { resourceRef(it["android:id"].orEmpty()) == currentSongId }
                    ?: error("Missing or ambiguous current song row in $path")
                val collapseButton = root.descendants()
                    .singleOrNull { resourceRef(it["android:id"].orEmpty()) == collapseButtonId }
                    ?: error("Missing or ambiguous player collapse button in $path")
                val controlRow = checkNotNull(collapseButton.parent) { "Missing player control row in $path" }
                check(controlRow.children.any { resourceRef(it["android:id"].orEmpty()) == contextualMenuId }) {
                    "Player overflow menu is not in the collapse button row in $path"
                }
                val flexibleSpace = controlRow.children.singleOrNull { it.tag == "Space" }
                    ?: error("Missing or ambiguous flexible spacer in the player control row in $path")

                title["android:textSize"] = "20sp"
                artist["android:textSize"] = "14sp"
                currentSong["android:translationY"] = "${PLAYER_TITLE_TRANSLATION_DP}dp"
                flexibleSpace["android:layout_width"] = "0dp"
                flexibleSpace["android:layout_weight"] = "1"
                // The player resets visibility while binding the action buttons. Keep the
                // container at zero height so that reset cannot make the row reappear.
                actionBar["android:layout_height"] = "0dp"
                actionBar["android:visibility"] = "gone"
                watchFragmentContainer["android:layout_width"] = "${PLAYER_ARTWORK_SIZE_DP}dp"
                watchFragmentContainer["android:layout_height"] = "${PLAYER_ARTWORK_SIZE_DP}dp"
                watchFragmentContainer["android:layout_gravity"] = "center_horizontal"
                switch["android:layout_width"] = "0dp"
                switch["android:layout_height"] = "0dp"
                switch["android:visibility"] = "gone"
            }
        }

        val controlsPaths = resources.paths("layout", PLAYER_CONTROLS_LAYOUT)
        check(controlsPaths.isNotEmpty()) { "Missing required layout: layout/$PLAYER_CONTROLS_LAYOUT" }
        val controlsComponent = checkNotNull(resources.owningComponent("layout", PLAYER_CONTROLS_LAYOUT)) {
            "No component defines layout/$PLAYER_CONTROLS_LAYOUT"
        }
        controlsPaths.forEach { path ->
            files.component(controlsComponent).editXml(path) {
                val switch = root.descendants()
                    .singleOrNull { resourceRef(it["android:id"].orEmpty()) == switchId }
                    ?: error("Missing or ambiguous audio/video switch in $path")
                switch["android:layout_width"] = "0dp"
                switch["android:layout_height"] = "0dp"
                switch["android:minHeight"] = "0dp"
                switch["android:visibility"] = "gone"
            }
        }

        watchWhileLayoutOnLayout.after {
            enforceLandscapePlayerLayout(thisObject, watchFragmentContainerId.toInt(), currentSongId.toInt())
        }

        playerArtworkTransitionFingerprint.after {
            val playerLayout = thisObject.fieldOfType(WATCH_WHILE_LAYOUT)
            enforceLandscapePlayerLayout(playerLayout, watchFragmentContainerId.toInt(), currentSongId.toInt())
        }

        log.info("Landscape player: ${playerArtworkTransitionFingerprint.descriptor} places ${PLAYER_ARTWORK_SIZE_DP}dp artwork ${PLAYER_ARTWORK_TOP_DP}dp below the top and positions the title at ${PLAYER_TITLE_TRANSLATION_DP}dp")
        log.info("Landscape player: hid the audio/video switch and action row")
    }
}

private fun XmlElement.descendants(): Sequence<XmlElement> =
    sequenceOf(this) + children.asSequence().flatMap { it.descendants() }

private fun CodeScope.enforceLandscapePlayerLayout(playerLayout: ValueRef, artworkId: Int, currentSongId: Int) {
    val context = playerLayout.callVirtual(
        "Landroid/view/View;",
        "getContext",
        "()Landroid/content/Context;",
    )
    val metrics = context
        .callVirtual("Landroid/content/Context;", "getResources", "()Landroid/content/res/Resources;")
        .callVirtual("Landroid/content/res/Resources;", "getDisplayMetrics", "()Landroid/util/DisplayMetrics;")
    val artworkSizePx = callStatic(
        "Ljava/lang/Math;",
        "round",
        "(F)I",
        callStatic(
            "Landroid/util/TypedValue;",
            "applyDimension",
            "(IFLandroid/util/DisplayMetrics;)F",
            int(1),
            float(PLAYER_ARTWORK_SIZE_DP),
            metrics,
        ),
    )
    val artworkTopPx = callStatic(
        "Ljava/lang/Math;",
        "round",
        "(F)I",
        callStatic(
            "Landroid/util/TypedValue;",
            "applyDimension",
            "(IFLandroid/util/DisplayMetrics;)F",
            int(1),
            float(PLAYER_ARTWORK_TOP_DP),
            metrics,
        ),
    )
    val artwork = playerLayout.callVirtual(
        "Landroid/view/View;",
        "findViewById",
        "(I)Landroid/view/View;",
        int(artworkId),
    )
    whenNotNull(artwork) {
        val layoutParams = artwork.callVirtual(
            "Landroid/view/View;",
            "getLayoutParams",
            "()Landroid/view/ViewGroup\$LayoutParams;",
        )
        whenNotNull(layoutParams) {
            val widthField = field("Landroid/view/ViewGroup\$LayoutParams;", "width", "I")
            val heightField = field("Landroid/view/ViewGroup\$LayoutParams;", "height", "I")
            whenNotEqual(layoutParams.field(widthField), artworkSizePx) {
                layoutParams.set(widthField, artworkSizePx)
                layoutParams.set(heightField, artworkSizePx)
                artwork.callVirtual(
                    "Landroid/view/View;",
                    "setLayoutParams",
                    "(Landroid/view/ViewGroup\$LayoutParams;)V",
                    layoutParams,
                )
            }
        }
            val artworkParent = artwork
                .callVirtual("Landroid/view/View;", "getParent", "()Landroid/view/ViewParent;")
                .cast("Landroid/view/View;")
            val artworkLeft = callStatic(
                "Ljava/lang/Math;",
                "floorDiv",
                "(II)I",
                artworkParent.callVirtual("Landroid/view/View;", "getWidth", "()I"),
                int(4),
            ) - callStatic("Ljava/lang/Math;", "floorDiv", "(II)I", artworkSizePx, int(2))
            call(playerViewPositionFingerprint, artwork, artworkLeft, artworkTopPx)
    }

    val currentSong = playerLayout.callVirtual(
        "Landroid/view/View;",
        "findViewById",
        "(I)Landroid/view/View;",
        int(currentSongId),
    )
    whenNotNull(currentSong) {
        val titleTranslationPx = callStatic(
            "Landroid/util/TypedValue;",
            "applyDimension",
            "(IFLandroid/util/DisplayMetrics;)F",
            int(1),
            float(PLAYER_TITLE_TRANSLATION_DP.toFloat()),
            metrics,
        )
        currentSong.callVirtual("Landroid/view/View;", "setTranslationY", "(F)V", titleTranslationPx)
    }
}
