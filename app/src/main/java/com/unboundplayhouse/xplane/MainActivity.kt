package com.unboundplayhouse.xplane

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.opengl.GLSurfaceView

class MainActivity : Activity() {
    private lateinit var surface: GLSurfaceView
    private lateinit var hud: ProHudView
    private val flightState = FlightState()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )
        surface = GLSurfaceView(this).apply {
            setEGLContextClientVersion(3)
            setRenderer(FlightRenderer(flightState))
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            preserveEGLContextOnPause = true
        }
        hud = ProHudView(this, flightState)
        val root = FrameLayout(this)
        root.addView(surface, FrameLayout.LayoutParams(-1, -1))
        root.addView(hud, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

    }

    override fun onResume() { super.onResume(); surface.onResume() }
    override fun onPause() { surface.onPause(); super.onPause() }
}
