package dev.reptempo.app

import android.app.Application
import dev.reptempo.app.data.Repo
import dev.reptempo.app.play.AndroidFocus
import dev.reptempo.app.play.AndroidService
import dev.reptempo.app.play.CuePlayer
import dev.reptempo.app.play.LiveSetControl
import dev.reptempo.app.play.VoiceFiles

class App : Application() {
    lateinit var repo: Repo private set
    lateinit var service: AndroidService private set
    lateinit var control: LiveSetControl private set
    val player = CuePlayer()

    override fun onCreate() {
        super.onCreate()
        repo = Repo(filesDir)
        service = AndroidService(this)
        val voiceFiles = object : VoiceFiles {
            override fun folders() = assets.list("voice").orEmpty().toList()
            override fun open(path: String) = assets.open("voice/$path")
        }
        control = LiveSetControl(repo, player, AndroidFocus(this) { control.focusLost() }, service, voiceFiles) { mainExecutor.execute(it) }
    }
}
