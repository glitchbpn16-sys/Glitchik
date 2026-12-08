package com.glitchik.app.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.exoplayer.ExoPlayer
import java.io.Closeable
import java.io.File
import java.io.InterruptedIOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicBoolean


@UnstableApi
private class SelectiveCachingDataSourceFactory(
    private val cacheFactory: DataSource.Factory,
    private val upstreamFactory: DataSource.Factory
) : DataSource.Factory {
    override fun createDataSource(): DataSource = SelectiveCachingDataSource(
        cacheFactory.createDataSource(),
        upstreamFactory.createDataSource()
    )
}

@UnstableApi
private class SelectiveCachingDataSource(
    private val cachedSource: DataSource,
    private val upstreamSource: DataSource
) : DataSource {
    private var activeSource: DataSource? = null

    override fun addTransferListener(transferListener: TransferListener) {
        cachedSource.addTransferListener(transferListener)
        upstreamSource.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val uri = dataSpec.uri
        activeSource = if (
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        ) {
            cachedSource
        } else {
            upstreamSource
        }
        return activeSource!!.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        (activeSource ?: throw IllegalStateException("DataSource must be opened before reading"))
            .read(buffer, offset, length)

    override fun getUri(): Uri? = activeSource?.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        activeSource?.responseHeaders ?: emptyMap()

    override fun close() {
        try {
            activeSource?.close()
        } finally {
            activeSource = null
        }
    }
}

/** Bounded Media3 disk cache shared by playback and next-item preloading. */
@UnstableApi
class CacheManager(
    context: Context,
    val maxCacheBytes: Long = DEFAULT_CACHE_BYTES,
    private val onPreloadCompleted: () -> Unit = {}
) : Closeable {
    private val appContext = context.applicationContext
    private val cacheDirectory = File(appContext.cacheDir, CACHE_DIRECTORY)
    private val preloadExecutor: ExecutorService =
        Executors.newSingleThreadExecutor { task ->
            Thread(task, "Glitchik-cache-preload").apply { isDaemon = true }
        }
    private val closed = AtomicBoolean(false)

    private val cache: SimpleCache = synchronized(CACHE_LOCK) {
        require(maxCacheBytes > 0L) { "Размер кэша должен быть положительным" }
        check(!cacheDirectory.exists() || cacheDirectory.isDirectory) {
            "Путь к кэшу занят не каталогом"
        }
        SimpleCache(
            cacheDirectory,
            LeastRecentlyUsedCacheEvictor(maxCacheBytes),
            StandaloneDatabaseProvider(appContext)
        )
    }

    private val upstreamFactory = DefaultDataSource.Factory(
        appContext,
        DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(CONNECT_TIMEOUT_MS)
            .setReadTimeoutMs(READ_TIMEOUT_MS)
            .setAllowCrossProtocolRedirects(false)
    )

    val cacheDataSourceFactory: CacheDataSource.Factory =
        CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    /**
     * Cache remote HTTPS streams only. Local file/content URIs use the normal
     * DataSource directly so the app does not duplicate its local music.
     */
    val playbackDataSourceFactory: DataSource.Factory =
        SelectiveCachingDataSourceFactory(cacheDataSourceFactory, upstreamFactory)

    val preloadConfiguration = ExoPlayer.PreloadConfiguration(PLAYLIST_PRELOAD_DURATION_US)

    @Volatile private var activeWriter: CacheWriter? = null
    @Volatile private var activeFuture: Future<*>? = null

    /** Warm a bounded prefix of the next HTTPS resource on a worker thread. */
    @Synchronized
    fun preloadNext(uri: Uri, maxBytes: Long = DEFAULT_NEXT_PREFIX_BYTES): Future<*>? {
        check(!closed.get()) { "CacheManager уже закрыт" }
        cancelPreloadLocked()
        if (!isRemoteHttps(uri) || maxBytes <= 0L) return null

        val writer = CacheWriter(
            cacheDataSourceFactory.createDataSource(),
            DataSpec.Builder()
                .setUri(uri)
                .setPosition(0L)
                .setLength(maxBytes.coerceAtMost(MAX_NEXT_PREFIX_BYTES))
                .build(),
            null,
            null
        )
        activeWriter = writer
        val future = preloadExecutor.submit {
            var completed = false
            try {
                writer.cache()
                completed = true
            } catch (_: InterruptedIOException) {
                // Expected when the queue changes or the service stops.
            } catch (_: Exception) {
                // Preloading is opportunistic; normal playback reports source errors.
            } finally {
                if (completed) runCatching { onPreloadCompleted() }
                synchronized(this) {
                    if (activeWriter === writer) {
                        activeWriter = null
                        activeFuture = null
                    }
                }
            }
        }
        activeFuture = future
        return future
    }

    @Synchronized
    fun cancelPreload() {
        cancelPreloadLocked()
    }

    private fun cancelPreloadLocked() {
        activeWriter?.cancel()
        activeWriter = null
        activeFuture?.cancel(true)
        activeFuture = null
    }

    fun cachedPrefixBytes(uri: Uri): Long {
        if (!isRemoteHttps(uri)) return 0L
        return runCatching {
            cache.getCachedLength(uri.toString(), 0L, MAX_QUERY_LENGTH).coerceAtLeast(0L)
        }.getOrDefault(0L)
    }

    fun hasCachedPrefix(uri: Uri, minimumBytes: Long = 1L): Boolean =
        minimumBytes > 0L && cachedPrefixBytes(uri) >= minimumBytes

    /**
     * Returns true only when the known full resource length is present.
     * A bounded preload prefix is deliberately not treated as an offline copy.
     */
    fun isFullyCached(uri: Uri): Boolean {
        if (!isRemoteHttps(uri)) return false
        return runCatching {
            val key = uri.toString()
            val contentLength = androidx.media3.datasource.cache.ContentMetadata
                .getContentLength(cache.getContentMetadata(key))
            contentLength > 0L && cache.isCached(key, 0L, contentLength)
        }.getOrDefault(false)
    }

    fun snapshot(): CacheSnapshot = CacheSnapshot(
        usedBytes = cache.cacheSpace.coerceAtLeast(0L),
        maximumBytes = maxCacheBytes,
        resourceCount = cache.keys.size
    )

    /** Must be called off the main thread. */
    fun clearCache(): Long {
        check(!closed.get()) { "CacheManager уже закрыт" }
        val bytesBefore = cache.cacheSpace.coerceAtLeast(0L)
        synchronized(CACHE_LOCK) {
            cache.keys.toList().forEach { key ->
                runCatching { cache.removeResource(key) }
            }
        }
        val bytesAfter = cache.cacheSpace.coerceAtLeast(0L)
        return (bytesBefore - bytesAfter).coerceAtLeast(0L)
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        synchronized(this) { cancelPreloadLocked() }
        preloadExecutor.shutdownNow()
        synchronized(CACHE_LOCK) {
            runCatching { cache.release() }
        }
    }

    private fun isRemoteHttps(uri: Uri): Boolean =
        uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()

    data class CacheSnapshot(
        val usedBytes: Long,
        val maximumBytes: Long,
        val resourceCount: Int
    ) {
        val usageRatio: Float
            get() = if (maximumBytes <= 0L) 0f
            else (usedBytes.toDouble() / maximumBytes.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    companion object {
        const val DEFAULT_CACHE_BYTES = 512L * 1024L * 1024L
        const val DEFAULT_NEXT_PREFIX_BYTES = 512L * 1024L
        const val MAX_NEXT_PREFIX_BYTES = 2L * 1024L * 1024L
        const val PLAYLIST_PRELOAD_DURATION_US = 5_000_000L
        private const val CACHE_DIRECTORY = "media3_audio_cache"
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_QUERY_LENGTH = 64L * 1024L * 1024L
        private val CACHE_LOCK = Any()
    }
}
