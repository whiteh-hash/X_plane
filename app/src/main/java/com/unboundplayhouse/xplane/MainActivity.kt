package com.unboundplayhouse.xplane

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.opengl.GLSurfaceView

class MainActivity : Activity() {
    private lateinit var surface: GLSurfaceView
    private lateinit var hud: ProHudView
    private lateinit var menu: HangarMenuView
    private lateinit var flightAudio: FlightAudio
    private val flightState = FlightState()

    @Suppress("DEPRECATION")
    private fun immersiveMode() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        immersiveMode()
        flightAudio = FlightAudio()
        flightState.paused = true
        surface = GLSurfaceView(this).apply {
            setEGLContextClientVersion(3)
            setRenderer(FlightRenderer(this@MainActivity,flightState))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            preserveEGLContextOnPause = true
        }
        hud = ProHudView(this, flightState, flightAudio) {
            flightState.paused = true
            hud.visibility = View.GONE
            menu.visibility = View.VISIBLE
        }.apply { visibility = View.GONE }
        menu = HangarMenuView(this, flightState) {
            flightState.resetFlight()
            flightState.paused = false
            flightAudio.start()
            hud.visibility = View.VISIBLE
            menu.visibility = View.GONE
        }
        val root = FrameLayout(this)
        root.addView(surface, FrameLayout.LayoutParams(-1, -1))
        root.addView(hud, FrameLayout.LayoutParams(-1, -1))
        root.addView(menu, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if(hasFocus) immersiveMode()
    }

    override fun onResume() { super.onResume(); surface.onResume(); if(::flightAudio.isInitialized && hud.visibility==View.VISIBLE) flightAudio.resume() }
    override fun onPause() { if(::flightAudio.isInitialized) flightAudio.pause(); surface.onPause(); super.onPause() }
    override fun onDestroy() { if(::flightAudio.isInitialized) flightAudio.release(); super.onDestroy() }
}
