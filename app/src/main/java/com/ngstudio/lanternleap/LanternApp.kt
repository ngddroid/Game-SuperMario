package com.ngstudio.lanternleap

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.ngstudio.lanternleap.audio.Audio
import com.ngstudio.lanternleap.audio.Sfx
import com.ngstudio.lanternleap.audio.Song
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.game.Haptics
import com.ngstudio.lanternleap.game.Sound
import com.ngstudio.lanternleap.ui.theme.AudioBus

class LanternApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Save.init(this)
        com.ngstudio.lanternleap.level.LevelCache.warmUp()
        Audio.init(this)
        Audio.musicVolume = Save.music
        Audio.sfxVolume = Save.sfx
        val sfxValues = Sfx.entries.associateBy { it.name }
        val songValues = Song.entries.associateBy { it.name }
        Sound.sink = { s, pitch, vol, pan -> sfxValues[s.name]?.let { Audio.play(it, pitch, vol, pan) } }
        AudioBus.sfx = { n, p -> sfxValues[n]?.let { Audio.play(it, p) } }
        AudioBus.music = { n -> songValues[n]?.let { Audio.playMusic(it) } }
        AudioBus.jingle = { n -> songValues[n]?.let { Audio.playJingle(it) } }
        AudioBus.stop = { Audio.stopMusic() }
        AudioBus.tempoBoost = { Audio.setTempoBoost(it) }
        AudioBus.comet = { Audio.setCometLayer(it) }
        AudioBus.paused = { Audio.setPaused(it) }
        AudioBus.volumes = { m, s -> Audio.musicVolume = m; Audio.sfxVolume = s }
        val vib: Vibrator? = if (Build.VERSION.SDK_INT >= 31) (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else @Suppress("DEPRECATION") (getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        Haptics.sink = { ms -> if (Save.vibration) try { vib?.vibrate(VibrationEffect.createOneShot(ms.toLong(), if (ms > 30) 200 else 90)) } catch (_: Exception) {} }
    }
}
