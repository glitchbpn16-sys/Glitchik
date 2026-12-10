package com.glitchik.app.integration

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

/**
 * Receives Spotify's registered app-link redirect and forwards only the
 * OAuth response parameters to the in-app connection screen.
 */
class SpotifyRedirectActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        forwardCallback(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        forwardCallback(intent)
    }

    private fun forwardCallback(callbackIntent: Intent?) {
        val payload = callbackIntent?.dataString?.let(::parseSpotifyRedirectPayload)
        val target = Intent(this, SpotifyConnectActivity::class.java).apply {
            action = SpotifyConnectActivity.ACTION_AUTH_CALLBACK
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(SpotifyConnectActivity.EXTRA_CODE, payload?.code.orEmpty())
            putExtra(SpotifyConnectActivity.EXTRA_STATE, payload?.state.orEmpty())
            putExtra(SpotifyConnectActivity.EXTRA_ERROR, payload?.error.orEmpty())
        }
        startActivity(target)
        finish()
    }
}
