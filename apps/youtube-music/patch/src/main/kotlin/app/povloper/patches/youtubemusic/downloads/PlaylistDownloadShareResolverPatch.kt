// SPDX-License-Identifier: GPL-3.0-only

package app.povloper.patches.youtubemusic.downloads

import app.morphe.patches.music.interaction.downloads.nativeDownloadsPatch
import app.povloper.patches.youtubemusic.YoutubeMusicPatchStrings
import app.povloper.patches.youtubemusic.downloads.bindings.PlaylistShareDownload
import app.reseam.patch.*

val playlistDownloadShareResolverPatch = patch(YoutubeMusicPatchStrings.playlistDownloadShareResolver) {
    description(YoutubeMusicPatchStrings.playlistDownloadShareResolverDescription)
    compatibleWith("com.google.android.apps.youtube.music"("9.15.51"))
    dependsOn(nativeDownloadsPatch)

    execute {
        musicCommandResolver.before {
            val replacement = PlaylistShareDownload.resolveCommand(param(0))
            whenNotNull(replacement) {
                param(0).assign(replacement.cast(musicCommandResolver.parameterTypes.first()))
            }
        }

        log.info("Playlist downloads: ${musicCommandResolver.descriptor} uses the recent Share endpoint when a playlist upsell has no ID.")
    }
}
