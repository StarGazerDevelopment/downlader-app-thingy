package com.stargazer.silo

import android.app.Application
import coil.ImageLoader
import coil.Coil
import coil.decode.VideoFrameDecoder
import com.stargazer.silo.data.MediaKind

class SiloApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .components { add(VideoFrameDecoder.Factory()) }
                .crossfade(true)
                .build()
        )
        AppGraph.init(this)
    }
}

/** Convenience: default kind for a URL that looks like a video page. */
internal val MediaKind.isVideo: Boolean get() = this == MediaKind.VIDEO
