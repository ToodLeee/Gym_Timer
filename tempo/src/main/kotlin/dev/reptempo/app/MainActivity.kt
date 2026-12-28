package dev.reptempo.app

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.reptempo.app.play.SetState
import dev.reptempo.app.play.headphoneKey
import dev.reptempo.app.play.headphoneSession
import dev.reptempo.app.play.phoneListener
import dev.reptempo.app.ui.Host
import dev.shared.design.DesignTheme
import dev.shared.design.isLight
import dev.shared.design.tokensFor

class MainActivity : ComponentActivity() {
    private val app get() = application as App
    private val askForNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed -> if (allowed) app.service.notifyAgain() }

    /** The exercise in the editor, for the headphone button. */
    private var openExercise: String? = null

    private val phone = phoneListener { app.control.phoneRings() }

    /** For sounds to listen to. A running set has its own receiver in the service. */
    private val unplugged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { if (app.control.state.value !is SetState.Running) app.control.unplugged() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        setContent {
            val settings by app.repo.settings.collectAsStateWithLifecycle()
            val state by app.control.state.collectAsStateWithLifecycle()
            val sideways = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
            LaunchedEffect(settings.design, state is SetState.Idle, sideways) {
                val t = tokensFor(settings.design)
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = isLight(if (state is SetState.Idle) t.background else t.activeBackground)
                    // Sideways every line counts, and in Deco no icon color would suit both halves.
                    if (sideways && state !is SetState.Idle) hide(WindowInsetsCompat.Type.statusBars()) else show(WindowInsetsCompat.Type.statusBars())
                    isAppearanceLightNavigationBars = isLight(if (state is SetState.Idle) t.card else t.activeBackground)
                }
            }
            LaunchedEffect(state) {
                val running = state as? SetState.Running
                val keepOn = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                if (running?.settings?.screenOn == true) window.addFlags(keepOn) else window.clearFlags(keepOn)
                if (running != null && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED && firstTime())
                    askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            // While the app is visible, the headphone button starts a set. During a set the service listens.
            val listening = settings.headphoneButton && state !is SetState.Running
            LifecycleStartEffect(listening) {
                val session = if (listening) headphoneSession(this@MainActivity, playing = false) { app.control.headphoneButton(exerciseToStart(), it) } else null
                onStopOrDispose { session?.release() }
            }
            LifecycleStartEffect(Unit) {
                val audio = getSystemService(AudioManager::class.java)
                registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
                audio.addOnModeChangedListener(mainExecutor, phone)
                onStopOrDispose { unregisterReceiver(unplugged); audio.removeOnModeChangedListener(phone) }
            }
            DesignTheme(settings.design) { Host(app.repo, app.control, app.control.voices, onOpen = { openExercise = it }) }
        }
    }

    /** True once: a refusal is final, and a set works without the notification. */
    private fun firstTime(): Boolean {
        val asked = getPreferences(MODE_PRIVATE)
        return !asked.getBoolean("askedForNotifications", false).also { asked.edit().putBoolean("askedForNotifications", true).apply() }
    }

    /** The one just finished, else the one in the editor, else the last used one. */
    private fun exerciseToStart() = (app.control.state.value as? SetState.Ended)?.exercise?.id ?: openExercise ?: app.repo.lastUsed().id

    override fun onStop() {
        super.onStop()
        app.control.quiet()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val button = headphoneKey(event.keyCode) ?: return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) return app.control.headphoneButton(exerciseToStart(), button) || super.dispatchKeyEvent(event)
        return app.repo.settings.value.headphoneButton || super.dispatchKeyEvent(event)
    }
}
