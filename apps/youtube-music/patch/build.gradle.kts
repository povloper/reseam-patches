reseamStrings { objectName = "app.povloper.patches.youtubemusic.YoutubeMusicPatchStrings" }

reseam {
    bundle(
        index = "https://github.com/anddea/revanced-patches/releases/download/v5.0.0-dev.2/patches.json",
        version = "5.0.0-dev.2",
        signer = "db2e5a51daef4effaae1e8bf487aa7483e56f706f2428f123174f0dea663241e",
    )
}

dependencies {
    reseamExtensions(project(":apps:youtube-music:extensions:downloads"))
}
