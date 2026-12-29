package dev.reptempo.app.play

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.PowerManager
import android.util.Log
import android.view.KeyEvent
import dev.reptempo.app.App
import dev.reptempo.app.MainActivity
import dev.reptempo.app.R
import dev.reptempo.app.domain.Exercise
import dev.reptempo.app.domain.Settings

/** Keeps a set alive with the screen off, and listens for the headphones and the phone while it runs. */
class SetService : Service() {
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val control get() = (application as App).control
    private var session: MediaSession? = null
    private var wakeLock: PowerManager.WakeLock? = null
    /** The set this service was started for. */
    private var own: SetState? = null

    private val unplugged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = control.unplugged()
    }
    private val phone = phoneListener { control.phoneRings() }

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Even a service that is no longer wanted has to show its notification once, or Android ends the app.
        val set = (application as App).service.waiting
        startForeground(1, notification(set?.exercise ?: (control.state.value as? SetState.Running)?.exercise), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        if (intent?.action == STOP) control.stop()
        else if (set != null) {
            listen(set.exercise, set.settings)
            own = control.state.value
            (application as App).service.ready()
            return START_NOT_STICKY
        }
        if (control.state.value !is SetState.Running) stopSelf()
        return START_NOT_STICKY
    }

    private fun listen(e: Exercise, s: Settings) {
        quiet()
        registerReceiver(unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        audio.addOnModeChangedListener(mainExecutor, phone)
        wakeLock = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "reptempo:set").apply {
            setReferenceCounted(false)
            @Suppress("WakelockTimeout") acquire()   // an endless set may have no limit; released when the set ends
        }
        if (s.headphoneButton) session = headphoneSession(this, playing = true) { control.headphoneButton(null, it) }
        Log.i(TAG, "set started: ${e.id}")
    }

    private fun quiet() {
        runCatching { unregisterReceiver(unplugged) }
        runCatching { audio.removeOnModeChangedListener(phone) }
        session?.release()
        session = null
        wakeLock?.release()
        wakeLock = null
    }

    private fun notification(e: Exercise?): Notification {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.channel_set), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, SetService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle(e?.name ?: getString(R.string.app_name)).setContentText(getString(R.string.set_running))
            .setContentIntent(open).setOngoing(true).setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_notification), getString(R.string.stop), stop).build())
            .build()
    }

    /** Swiped out of the overview. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        control.stop()
        control.close()
    }

    override fun onDestroy() {
        quiet()
        if (control.state.value === own) control.stop()   // a newer set has its own service
    }

    companion object {
        const val TAG = "RepTempo"
        private const val STOP = "stop"
        private const val CHANNEL = "set"
    }
}

/** Null: not a headphone button. */
fun headphoneKey(keyCode: Int): HeadphoneKey? = when (keyCode) {
    KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> HeadphoneKey.TOGGLE
    KeyEvent.KEYCODE_MEDIA_PLAY -> HeadphoneKey.PLAY
    KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_STOP -> HeadphoneKey.PAUSE
    else -> null
}

fun phoneListener(onCall: () -> Unit) = AudioManager.OnModeChangedListener { mode ->
    if (mode == AudioManager.MODE_RINGTONE || mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION) onCall()
}

/** Wireless headphones send their button to a media session, not to the screen. Android chooses the app that played sound last. */
fun headphoneSession(context: Context, playing: Boolean, onButton: (HeadphoneKey) -> Unit) = MediaSession(context, "set").apply {
    setCallback(object : MediaSession.Callback() {
        override fun onMediaButtonEvent(intent: Intent): Boolean {
            val key = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java) ?: return false
            val button = headphoneKey(key.keyCode) ?: return false
            if (key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 0) onButton(button)
            return true
        }
    })
    val actions = PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_STOP
    setPlaybackState(PlaybackState.Builder().setActions(actions)
        .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build())
    isActive = true
}

class AndroidService(private val context: Context) : ServiceSwitch {
    class Waiting(val exercise: Exercise, val settings: Settings, val onReady: () -> Unit)

    var waiting: Waiting? = null
        private set
    private var running = false

    override fun start(exercise: Exercise, settings: Settings, onReady: () -> Unit) {
        waiting = Waiting(exercise, settings, onReady)
        context.startForegroundService(Intent(context, SetService::class.java))
    }

    /** Called by the service once it is in the foreground. */
    fun ready() {
        val set = waiting ?: return
        waiting = null
        running = true
        set.onReady()
    }

    /** The first time, the permission for the notification comes only after it was sent. */
    fun notifyAgain() { if (running) context.startService(Intent(context, SetService::class.java)) }

    override fun stop() {
        waiting = null
        // A service that was asked for but hasn't come up yet ends itself; stopping it now would crash the app.
        if (running) context.stopService(Intent(context, SetService::class.java))
        running = false
    }
}

class AndroidFocus(context: Context, private val onLost: () -> Unit) : Focus {
    private val audio = context.getSystemService(AudioManager::class.java)
    private var held: AudioFocusRequest? = null

    override fun request() {
        if (held != null) return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(CuePlayer.ATTRIBUTES)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) onLost()
            }.build()
        held = request
        audio.requestAudioFocus(request)   // refused: play anyway
    }

    override fun release() {
        held?.let(audio::abandonAudioFocusRequest)
        held = null
    }
}
