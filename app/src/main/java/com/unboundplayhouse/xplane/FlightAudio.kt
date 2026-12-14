package com.unboundplayhouse.xplane

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Locally synthesized engine bed and cockpit warning tones; no downloaded audio or service. */
class FlightAudio {
    private val sampleRate=22050
    private var track: AudioTrack?=null
    private var tones: ToneGenerator?=null
    private var lastPower=-1f
    private var lastStall=false
    private var lastOverspeed=false
    private var active=false

    init {
        try {
            val frames=sampleRate*2
            val pcm=ShortArray(frames)
            for(i in pcm.indices) {
                val t=i.toDouble()/sampleRate
                val wave=sin(2.0*PI*72.0*t)*0.20+
                    sin(2.0*PI*144.0*t)*0.075+
                    sin(2.0*PI*216.0*t)*0.025+
                    sin(2.0*PI*31.0*t)*0.035
                pcm[i]=(wave*Short.MAX_VALUE).toInt().toShort()
            }
            track=AudioTrack(
                AudioManager.STREAM_MUSIC,sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,
                pcm.size*2,AudioTrack.MODE_STATIC
            ).apply {
                write(pcm,0,pcm.size)
                setLoopPoints(0,pcm.size,-1)
                setVolume(0.12f)
            }
            tones=ToneGenerator(AudioManager.STREAM_MUSIC,55)
        } catch (_: Exception) {
            track?.release(); track=null
        }
    }

    fun start() {
        active=true
        try { if(track?.playState!=AudioTrack.PLAYSTATE_PLAYING) track?.play() } catch (_: Exception) {}
    }

    fun update(throttle: Float, stall: Boolean, overspeed: Boolean) {
        if(!active) return
        val power=throttle.coerceIn(0f,1f)
        if(lastPower<0f || abs(power-lastPower)>0.025f) {
            try {
                track?.setPlaybackRate((sampleRate*(0.82f+power*0.48f)).toInt())
                track?.setVolume(0.10f+power*0.48f)
            } catch (_: Exception) {}
            lastPower=power
        }
        if(stall && !lastStall) tones?.startTone(ToneGenerator.TONE_PROP_BEEP2,420)
        if(overspeed && !lastOverspeed) tones?.startTone(ToneGenerator.TONE_PROP_BEEP,260)
        lastStall=stall
        lastOverspeed=overspeed
    }

    fun pause() {
        try { if(track?.playState==AudioTrack.PLAYSTATE_PLAYING) track?.pause() } catch (_: Exception) {}
    }

    fun resume() {
        if(active) try { if(track?.playState!=AudioTrack.PLAYSTATE_PLAYING) track?.play() } catch (_: Exception) {}
    }

    fun release() {
        active=false
        try { track?.stop() } catch (_: Exception) {}
        track?.release(); track=null
        tones?.release(); tones=null
    }
}
