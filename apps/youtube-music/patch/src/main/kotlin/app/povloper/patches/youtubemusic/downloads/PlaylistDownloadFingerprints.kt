// SPDX-License-Identifier: GPL-3.0-only

package app.povloper.patches.youtubemusic.downloads

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.dex.AccessFlags

private val musicCommandRouter = klass("musicCommandRouter") {
    strings("MusicCommandRouter.java")
}

internal val musicCommandResolver = method("musicCommandResolver") {
    inClass(musicCommandRouter)
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns("V")
    paramCount(2)
    param(1, "Ljava/util/Map;")
    stringsStartingWith("Unknown command not resolved;")
}
