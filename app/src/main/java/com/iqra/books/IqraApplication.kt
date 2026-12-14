package com.iqra.books

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.allowHardware
import coil3.request.crossfade
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.iqra.books.data.remote.BookSearchService
import com.iqra.books.data.remote.FirebaseConfigGuard

class IqraApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        BookSearchService.initCache(cacheDir)

        if (FirebaseConfigGuard.isConfigured()) {
            runCatching {
                val settings = firestoreSettings {
                    setLocalCacheSettings(
                        persistentCacheSettings {
                            setSizeBytes(100L * 1024L * 1024L)
                        },
                    )
                }
                Firebase.firestore.firestoreSettings = settings
            }
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("iqra_cover_cache"))
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .allowHardware(true)
            .crossfade(180)
            .build()
    }
}
