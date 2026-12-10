// SPDX-License-Identifier: GPL-3.0-only

package app.povloper.patches.youtubemusic.player.layout

import app.reseam.patch.*
import app.povloper.patches.youtubemusic.YoutubeMusicPatchStrings

private const val WATCH_WHILE_LAYOUT = "Lcom/google/android/apps/youtube/music/watchpage/ui/WatchWhileLayout;"
private const val PLAYER_ARTWORK_SIZE_DP = 120f
private const val PLAYER_ARTWORK_TOP_ADJUSTMENT_DP = -32f
private const val PLAYER_METADATA_GAP_DP = 6f
private const val PLAYER_OVERFLOW_END_MARGIN_DP = 24f
private const val PLAYER_TITLE_SIZE_SP = 16f
private const val PLAYER_ARTIST_SIZE_SP = 12f
private const val PORTRAIT_METADATA_GAP_DP = 12f
private const val PORTRAIT_TITLE_SIZE_SP = 24f
private const val PORTRAIT_ARTIST_SIZE_SP = 16f
private val queueHeaderLayouts = listOf("queue_page_header", "santana_queue_page_header")

val landscapePlayerLayout = patch(YoutubeMusicPatchStrings.landscapePlayerLayout) {
    description(YoutubeMusicPatchStrings.landscapePlayerLayoutDescription)
    compatibleWith("com.google.android.apps.youtube.music"("9.15.51"))
    enabledByDefault(true)

    execute {
        val titleId = checkNotNull(resources.id("id", "title")) { "Missing player title ID" }
        val artistId = checkNotNull(resources.id("id", "artist")) { "Missing player artist ID" }
        val currentSongId = checkNotNull(resources.id("id", "current_song_view")) { "Missing current song row ID" }
        val actionBarId = checkNotNull(resources.id("id", "video_action_bar")) { "Missing player action row ID" }
        val contextualMenuId = checkNotNull(resources.id("id", "contextual_menu")) {
            "Missing player overflow menu ID"
        }
        val playerTopControlsId = checkNotNull(resources.id("id", "player_top_controls")) {
            "Missing player top controls ID"
        }
        val watchFragmentContainerId = checkNotNull(resources.id("id", "watch_fragment_container")) {
            "Missing player artwork container ID"
        }
        val switchId = checkNotNull(resources.id("id", "audio_video_switch_pill_container")) { "Missing audio/video switch ID" }
        val watchWhileLayout = klass(WATCH_WHILE_LAYOUT)
        val watchWhileLayoutOnLayout = watchWhileLayout.method("onLayout") {
            params("Z", "I", "I", "I", "I")
        }
        queueHeaderLayouts.forEach { layoutName ->
            val paths = resources.paths("layout", layoutName)
            check(paths.isNotEmpty()) { "Missing required queue header layout: layout/$layoutName" }
            val queueComponent = checkNotNull(resources.owningComponent("layout", layoutName)) {
                "No component defines layout/$layoutName"
            }
            paths.forEach { path ->
                files.component(queueComponent).editXml(path) {
                    root["android:visibility"] = "gone"
                }
            }
        }
        watchWhileLayoutOnLayout.after {
            enforceLandscapePlayerLayout(
                thisObject,
                watchFragmentContainerId.toInt(),
                currentSongId.toInt(),
                titleId.toInt(),
                artistId.toInt(),
                actionBarId.toInt(),
                switchId.toInt(),
                contextualMenuId.toInt(),
                playerTopControlsId.toInt(),
            )
        }

        playerArtworkTransitionFingerprint.after {
            val playerLayout = thisObject.fieldOfType(WATCH_WHILE_LAYOUT)
            enforceLandscapePlayerLayout(
                playerLayout,
                watchFragmentContainerId.toInt(),
                currentSongId.toInt(),
                titleId.toInt(),
                artistId.toInt(),
                actionBarId.toInt(),
                switchId.toInt(),
                contextualMenuId.toInt(),
                playerTopControlsId.toInt(),
            )
        }

        log.info("Landscape player: ${playerArtworkTransitionFingerprint.descriptor} sizes artwork to ${PLAYER_ARTWORK_SIZE_DP}dp square below the top controls and places the overflow menu at the left pane's right edge")
        log.info("Landscape player: hid the audio/video switch, action row, and queue header layouts")
    }
}

private fun CodeScope.enforceLandscapePlayerLayout(
    playerLayout: ValueRef,
    artworkId: Int,
    currentSongId: Int,
    titleId: Int,
    artistId: Int,
    actionBarId: Int,
    switchId: Int,
    contextualMenuId: Int,
    playerTopControlsId: Int,
) {
    val context = playerLayout.callVirtual(
        "Landroid/view/View;",
        "getContext",
        "()Landroid/content/Context;",
    )
    val configuration = context
        .callVirtual("Landroid/content/Context;", "getResources", "()Landroid/content/res/Resources;")
        .callVirtual("Landroid/content/res/Resources;", "getConfiguration", "()Landroid/content/res/Configuration;")
    val orientation = configuration.field(
        field("Landroid/content/res/Configuration;", "orientation", "I"),
    )
    whenNotEqual(orientation, int(2)) {
        restorePortraitPlayerLayout(
            playerLayout,
            artworkId,
            currentSongId,
            titleId,
            artistId,
            actionBarId,
            switchId,
            playerTopControlsId,
            contextualMenuId,
        )
        returnVoid()
    }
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
    val artworkGapPx = callStatic(
        "Ljava/lang/Math;",
        "round",
        "(F)I",
        callStatic(
            "Landroid/util/TypedValue;",
            "applyDimension",
            "(IFLandroid/util/DisplayMetrics;)F",
            int(1),
            float(PLAYER_ARTWORK_TOP_ADJUSTMENT_DP),
            metrics,
        ),
    )
    val playerTopControls = playerLayout.callVirtual(
        "Landroid/view/View;",
        "findViewById",
        "(I)Landroid/view/View;",
        int(playerTopControlsId),
    )
    whenNotNull(playerTopControls) {
        val layoutParams = playerTopControls.callVirtual(
            "Landroid/view/View;",
            "getLayoutParams",
            "()Landroid/view/ViewGroup\$LayoutParams;",
        )
        whenNotNull(layoutParams) {
            val halfWidthPx = callStatic("Ljava/lang/Math;", "floorDiv", "(II)I",
                playerLayout.callVirtual("Landroid/view/View;", "getWidth", "()I"), int(2))
            layoutParams.set(field("Landroid/view/ViewGroup\$LayoutParams;", "width", "I"), halfWidthPx)
            playerTopControls.callVirtual(
                "Landroid/view/View;",
                "setLayoutParams",
                "(Landroid/view/ViewGroup\$LayoutParams;)V",
                layoutParams,
            )
        }
        val controlsRow = playerTopControls
            .cast("Landroid/view/ViewGroup;")
            .callVirtual("Landroid/view/ViewGroup;", "getChildAt", "(I)Landroid/view/View;", int(0))
        whenNotNull(controlsRow) {
            controlsRow.cast("Landroid/widget/LinearLayout;")
                .callVirtual("Landroid/widget/LinearLayout;", "setGravity", "(I)V", int(8388627))
        }
    }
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
            layoutParams.set(widthField, artworkSizePx)
            layoutParams.set(heightField, artworkSizePx)
        artwork.callVirtual(
            "Landroid/view/View;",
            "setLayoutParams",
            "(Landroid/view/ViewGroup\$LayoutParams;)V",
            layoutParams,
        )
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
            val artworkTop = playerTopControls.callVirtual("Landroid/view/View;", "getBottom", "()I") + artworkGapPx
            call(playerViewPositionFingerprint, artwork, artworkLeft, artworkTop)
            val metadataGapPx = callStatic(
                "Ljava/lang/Math;",
                "round",
                "(F)I",
                callStatic(
                    "Landroid/util/TypedValue;",
                    "applyDimension",
                    "(IFLandroid/util/DisplayMetrics;)F",
                    int(1),
                    float(PLAYER_METADATA_GAP_DP),
                    metrics,
                ),
            )
            val currentSong = playerLayout.callVirtual(
                "Landroid/view/View;",
                "findViewById",
                "(I)Landroid/view/View;",
                int(currentSongId),
            )
            whenNotNull(currentSong) {
                val metadataTop = artworkTop + artworkSizePx + metadataGapPx
                call(
                    playerViewPositionFingerprint,
                    currentSong,
                    currentSong.callVirtual("Landroid/view/View;", "getLeft", "()I"),
                    metadataTop,
                )
            }
    }

    setTextSize(playerLayout, titleId, PLAYER_TITLE_SIZE_SP)
    setTextSize(playerLayout, artistId, PLAYER_ARTIST_SIZE_SP)
    hideView(playerLayout, actionBarId, false)
    hideView(playerLayout, switchId, false)
    alignOverflowMenu(playerLayout, contextualMenuId, playerTopControlsId, metrics)
}

private fun CodeScope.alignOverflowMenu(
    parent: ValueRef,
    contextualMenuId: Int,
    playerTopControlsId: Int,
    metrics: ValueRef,
) {
    val contextualMenu = parent.callVirtual(
        "Landroid/view/View;",
        "findViewById",
        "(I)Landroid/view/View;",
        int(contextualMenuId),
    )
    val playerTopControls = parent.callVirtual(
        "Landroid/view/View;",
        "findViewById",
        "(I)Landroid/view/View;",
        int(playerTopControlsId),
    )
    whenNotNull(contextualMenu) {
        whenNotNull(playerTopControls) {
            val marginPx = callStatic(
                "Ljava/lang/Math;",
                "round",
                "(F)I",
                callStatic(
                    "Landroid/util/TypedValue;",
                    "applyDimension",
                    "(IFLandroid/util/DisplayMetrics;)F",
                    int(1),
                    float(PLAYER_OVERFLOW_END_MARGIN_DP),
                    metrics,
                ),
            )
            val menuLeft = playerTopControls.callVirtual("Landroid/view/View;", "getWidth", "()I") -
                contextualMenu.callVirtual("Landroid/view/View;", "getWidth", "()I") - marginPx
            call(
                playerViewPositionFingerprint,
                contextualMenu,
                menuLeft,
                contextualMenu.callVirtual("Landroid/view/View;", "getTop", "()I"),
            )
        }
    }
}

private fun CodeScope.restorePortraitPlayerLayout(
    playerLayout: ValueRef,
    artworkId: Int,
    currentSongId: Int,
    titleId: Int,
    artistId: Int,
    actionBarId: Int,
    switchId: Int,
    playerTopControlsId: Int,
    contextualMenuId: Int,
) {
    // Let YouTube Music's own layout and transition code size and position the portrait artwork.
    val topControls = playerLayout.callVirtual("Landroid/view/View;", "findViewById", "(I)Landroid/view/View;", int(playerTopControlsId))
    whenNotNull(topControls) {
        val params = topControls.callVirtual("Landroid/view/View;", "getLayoutParams", "()Landroid/view/ViewGroup\$LayoutParams;")
        whenNotNull(params) {
            params.set(field("Landroid/view/ViewGroup\$LayoutParams;", "width", "I"), int(-1))
            topControls.callVirtual("Landroid/view/View;", "setLayoutParams", "(Landroid/view/ViewGroup\$LayoutParams;)V", params)
        }
    }
    val contextualMenu = playerLayout.callVirtual(
        "Landroid/view/View;",
        "findViewById",
        "(I)Landroid/view/View;",
        int(contextualMenuId),
    )
    whenNotNull(contextualMenu) {
        call(
            playerViewPositionFingerprint,
            contextualMenu,
            contextualMenu.callVirtual("Landroid/view/View;", "getLeft", "()I"),
            contextualMenu.callVirtual("Landroid/view/View;", "getTop", "()I"),
        )
    }
    val artwork = playerLayout.callVirtual("Landroid/view/View;", "findViewById", "(I)Landroid/view/View;", int(artworkId))
    val currentSong = playerLayout.callVirtual("Landroid/view/View;", "findViewById", "(I)Landroid/view/View;", int(currentSongId))
    whenNotNull(artwork) {
        whenNotNull(currentSong) {
            val metrics = artwork.callVirtual("Landroid/view/View;", "getContext", "()Landroid/content/Context;")
                .callVirtual("Landroid/content/Context;", "getResources", "()Landroid/content/res/Resources;")
                .callVirtual("Landroid/content/res/Resources;", "getDisplayMetrics", "()Landroid/util/DisplayMetrics;")
            val metadataGapPx = callStatic(
                "Ljava/lang/Math;",
                "round",
                "(F)I",
                callStatic(
                    "Landroid/util/TypedValue;",
                    "applyDimension",
                    "(IFLandroid/util/DisplayMetrics;)F",
                    int(1),
                    float(PORTRAIT_METADATA_GAP_DP),
                    metrics,
                ),
            )
            val artworkTranslationY = callStatic(
                "Ljava/lang/Math;",
                "round",
                "(F)I",
                artwork.callVirtual("Landroid/view/View;", "getTranslationY", "()F"),
            )
            val metadataTop = artwork.callVirtual("Landroid/view/View;", "getBottom", "()I") +
                artworkTranslationY + metadataGapPx
            call(
                playerViewPositionFingerprint,
                currentSong,
                currentSong.callVirtual("Landroid/view/View;", "getLeft", "()I"),
                metadataTop,
            )
        }
    }
    setTextSize(playerLayout, titleId, PORTRAIT_TITLE_SIZE_SP)
    setTextSize(playerLayout, artistId, PORTRAIT_ARTIST_SIZE_SP)
    hideView(playerLayout, actionBarId, false)
    hideView(playerLayout, switchId, false)
}

private fun CodeScope.setTextSize(parent: ValueRef, viewId: Int, sizeSp: Float) {
    val view = parent.callVirtual(
        "Landroid/view/View;",
        "findViewById",
        "(I)Landroid/view/View;",
        int(viewId),
    )
    whenNotNull(view) {
        view.cast("Landroid/widget/TextView;")
            .callVirtual("Landroid/widget/TextView;", "setTextSize", "(IF)V", int(2), float(sizeSp))
    }
}

private fun CodeScope.hideView(parent: ValueRef, viewId: Int, collapseHeight: Boolean) {
    val view = parent.callVirtual(
        "Landroid/view/View;",
        "findViewById",
        "(I)Landroid/view/View;",
        int(viewId),
    )
    whenNotNull(view) {
        view.callVirtual("Landroid/view/View;", "setVisibility", "(I)V", int(8))
        if (collapseHeight) {
            val params = view.callVirtual(
                "Landroid/view/View;",
                "getLayoutParams",
                "()Landroid/view/ViewGroup\$LayoutParams;",
            )
            whenNotNull(params) {
                val heightField = field("Landroid/view/ViewGroup\$LayoutParams;", "height", "I")
                params.set(heightField, int(0))
                view.callVirtual(
                    "Landroid/view/View;",
                    "setLayoutParams",
                    "(Landroid/view/ViewGroup\$LayoutParams;)V",
                    params,
                )
            }
        }
    }
}
