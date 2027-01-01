package com.glitchik.app.rust

/**
 * JNI bridge to the Glitchik Rust core (`libglitchik_ffi.so`, built from
 * `rust/crates/glitchik-ffi`). The ABI is JSON-command based:
 *
 * ```
 * val handle = GlitchikRustBridge.newHandle()
 * val response = GlitchikRustBridge.command(handle, """{"op":"queue.status"}""")
 * // response: {"ok":true,"data":...} | {"ok":false,"error":"..."}
 * GlitchikRustBridge.free(handle)
 * ```
 *
 * When the native library is absent (e.g. a build without the Rust step),
 * every call degrades gracefully and [isAvailable] reports false — no crashes.
 */
object GlitchikRustBridge {
    private var loaded: Boolean = false

    init {
        loaded = try {
            System.loadLibrary("glitchik_ffi")
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** True when the native Rust core library loaded successfully. */
    val isAvailable: Boolean
        get() = loaded

    /** Native core version, or a marker string when unavailable. */
    fun version(): String = if (loaded) {
        try {
            glitchikVersion()
        } catch (_: Throwable) {
            "error"
        }
    } else {
        "unavailable"
    }

    /** Create an opaque core handle (0 when unavailable). */
    fun newHandle(): Long = if (loaded) {
        try {
            glitchikNew()
        } catch (_: Throwable) {
            0L
        }
    } else {
        0L
    }

    /** Release a handle created by [newHandle]. Safe with0. */
    fun free(handle: Long) {
        if (loaded && handle != 0L) {
            try {
                glitchikFree(handle)
            } catch (_: Throwable) {
                // Never crash the app on native cleanup.
            }
        }
    }

    /**
     * Dispatch one JSON command; always returns a JSON string
     * (`{"ok":true,...}` or `{"ok":false,"error":...}`), never throws.
     */
    fun command(handle: Long, json: String): String {
        if (!loaded || handle == 0L) {
            return """{"ok":false,"error":"Rust core недоступен в этой сборке"}"""
        }
        return try {
            glitchikCommand(handle, json)
        } catch (t: Throwable) {
            """{"ok":false,"error":"JNI: ${t.message ?: t.javaClass.simpleName}"}"""
        }
    }

    /**
     * Process-wide shared handle for long-lived core state (cobalt instance
     * configuration). Created lazily on first use and lives for the process.
     */
    private val sharedHandle: Long by lazy { newHandle() }

    /** Dispatch a command on the shared core handle. */
    fun coreCommand(json: String): String = command(sharedHandle, json)

    private external fun glitchikNew(): Long
    private external fun glitchikFree(handle: Long)
    private external fun glitchikCommand(handle: Long, input: String): String
    private external fun glitchikVersion(): String
}
