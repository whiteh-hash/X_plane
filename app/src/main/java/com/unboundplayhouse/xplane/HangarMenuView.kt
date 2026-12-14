package com.unboundplayhouse.xplane

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/** Operational flight-planning screen. The live OpenGL scene remains visible behind the glass UI. */
class HangarMenuView(
    context: Context,
    private val flight: FlightState,
    private val onLaunch: () -> Unit
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cyan = Color.rgb(76, 224, 236)
    private val amber = Color.rgb(255, 183, 65)
    private val white = Color.rgb(241, 247, 252)
    private val muted = Color.rgb(174, 198, 214)
    private val aircraft = arrayOf(
        "CESSNA 172  /  HIGH-WING",
        "VINTAGE TWIN  /  PROP",
        "AIRBUS-CLASS  /  PASSENGER",
        "REGIONAL JET  /  TWIN"
    )
    private val classNames = arrayOf("BUSH TRAINER", "CLASSIC AIRLINER", "PASSENGER JET", "REGIONAL AIRLINER")
    private val performance = arrayOf("STALL 45 KT  •  CRUISE 95 KT", "STALL 66 KT  •  CRUISE 155 KT", "STALL 120 KT  •  CRUISE 280 KT", "STALL 116 KT  •  CRUISE 250 KT")

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width / 960f, height / 540f)
        val save = canvas.save()
        canvas.scale(s, s)
        val w = width / s
        val h = height / s

        // Translucent cinematic treatment intentionally reveals the real-time 3D airfield.
        paint.shader = LinearGradient(0f, 0f, w, h,
            Color.argb(178, 3, 13, 29), Color.argb(205, 5, 28, 48), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        paint.color = Color.argb(42, 80, 205, 225)
        for (i in 0..15) canvas.drawLine(w * .48f + i * 43f, 0f, w * .18f + i * 43f, h, paint)

        // Brand and flight-operation status.
        panel(canvas, 22f, 18f, 430f, 116f)
        label(canvas, "VERTIL  /  FLIGHT SIMULATOR", 42f, 46f, 13f, cyan, true)
        label(canvas, "HAITI AIR OPERATIONS", 42f, 83f, 30f, white, true)
        label(canvas, "FLY  •  EXPLORE  •  DISCOVER", 44f, 105f, 11f, amber, true)
        panel(canvas, w - 250f, 18f, w - 22f, 116f)
        label(canvas, "FLIGHT STATUS", w - 228f, 45f, 11f, cyan, true)
        label(canvas, "READY  /  " + flight.aircraftName, w - 228f, 70f, 11f, white, true)
        label(canvas, "MTPP  •  PORT-AU-PRINCE", w - 228f, 93f, 10f, muted)

        // Mission briefing and Haiti navigation card.
        panel(canvas, w - 330f, 148f, w - 22f, 345f)
        label(canvas, "HAITI  /  MISSION BRIEFING", w - 306f, 177f, 13f, cyan, true)
        val mission = flight.currentMission
        label(canvas, mission.departureName, w - 306f, 215f, 18f, white, true)
        label(canvas, "DEPARTURE  •  " + mission.departureAirportCode, w - 306f, 235f, 9f, muted)
        label(canvas, "↓", w - 302f, 264f, 22f, amber, true)
        label(canvas, mission.arrivalName, w - 274f, 264f, 18f, white, true)
        label(canvas, "ARRIVAL  •  " + mission.arrivalAirportCode, w - 274f, 283f, 9f, muted)
        drawRouteLine(canvas, w - 300f, 308f, w - 55f, 308f)
        label(canvas, "ROUTE  " + (mission.distanceMeters / 1000f).toInt() + " KM", w - 306f, 335f, 11f, amber, true)

        // Aircraft selection.
        panel(canvas, 22f, 148f, w - 352f, 345f)
        label(canvas, "AIRCRAFT  /  FLEET SELECTION", 44f, 178f, 13f, cyan, true)
        label(canvas, aircraft[flight.selectedAircraft], 44f, 222f, 24f, white, true)
        label(canvas, classNames[flight.selectedAircraft], 46f, 247f, 11f, amber, true)
        label(canvas, performance[flight.selectedAircraft], 46f, 274f, 11f, muted)
        label(canvas, "ENGINE  •  " + when (flight.selectedAircraft) { 0 -> "SINGLE PISTON"; 1 -> "TWIN PISTON"; 2 -> "TWIN TURBOFAN"; else -> "TWIN TURBOFAN" }, 46f, 301f, 10f, white)
        label(canvas, "CONFIGURATION  •  " + if (flight.selectedAircraft == 0) "FIXED GEAR" else "RETRACTABLE GEAR", 46f, 322f, 10f, white)

        // Simulated weather is labelled as simulation data, not a live weather feed.
        panel(canvas, 22f, h - 82f, 440f, h - 18f)
        label(canvas, "SIMULATED FLIGHT CONDITIONS", 42f, h - 57f, 10f, cyan, true)
        label(canvas, "WIND  " + flight.windDirectionDegrees.toInt() + "°  /  " + flight.windSpeedKnots.toInt() + " KT", 42f, h - 34f, 13f, white, true)
        label(canvas, "HAITI  •  OFFLINE FLIGHT SCENARIO", 250f, h - 34f, 10f, muted)

        // Real actions only: cycle aircraft, cycle route, launch flight.
        actionCard(canvas, 478f, h - 82f, 142f, 64f, "HANGAR", "CHANGE AIRCRAFT", cyan)
        actionCard(canvas, 630f, h - 82f, 142f, 64f, "ROUTE", "CHANGE MISSION", amber)
        actionCard(canvas, 782f, h - 82f, w - 804f, 64f, "START FLIGHT", "ENTER COCKPIT", amber, true)
        canvas.restoreToCount(save)
    }

    private fun panel(c: Canvas, l: Float, t: Float, r: Float, b: Float) {
        paint.shader = LinearGradient(l, t, r, b, Color.argb(224, 4, 20, 37), Color.argb(190, 5, 35, 55), Shader.TileMode.CLAMP)
        c.drawRoundRect(l, t, r, b, 13f, 13f, paint)
        paint.shader = null
        paint.color = Color.argb(205, 66, 165, 190)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.2f
        c.drawRoundRect(l, t, r, b, 13f, 13f, paint)
        paint.style = Paint.Style.FILL
    }

    private fun label(c: Canvas, value: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false) {
        paint.color = color; paint.textSize = size
        paint.typeface = Typeface.create("sans-serif-condensed", if (bold) Typeface.BOLD else Typeface.NORMAL)
        c.drawText(value, x, y, paint)
    }

    private fun actionCard(c: Canvas, x: Float, y: Float, w: Float, h: Float, title: String, sub: String, accent: Int, primary: Boolean = false) {
        paint.color = if (primary) Color.argb(238, 22, 66, 87) else Color.argb(218, 5, 26, 44)
        c.drawRoundRect(x, y, x + w, y + h, 9f, 9f, paint)
        paint.color = accent; paint.style = Paint.Style.STROKE; paint.strokeWidth = if (primary) 2f else 1.2f
        c.drawRoundRect(x, y, x + w, y + h, 9f, 9f, paint); paint.style = Paint.Style.FILL
        label(c, title, x + 12f, y + 25f, 14f, white, true)
        label(c, sub, x + 12f, y + 45f, 9f, muted)
    }

    private fun drawRouteLine(c: Canvas, x1: Float, y: Float, x2: Float, y2: Float) {
        paint.color = Color.argb(130, 71, 220, 177); paint.strokeWidth = 2f
        val path = Path().apply { moveTo(x1, y); lineTo(x2, y2) }
        c.drawPath(path, paint)
        paint.color = amber; c.drawCircle(x1, y, 4f, paint); c.drawCircle(x2, y2, 4f, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val s = min(width / 960f, height / 540f)
        val x = event.x / s
        val y = event.y / s
        val w = width / s
        val h = height / s
        if (y > h - 90f && x in 460f..625f) flight.selectedAircraft = (flight.selectedAircraft + 1) % aircraft.size
        else if (y > h - 90f && x in 625f..778f) flight.selectedMission = (flight.selectedMission + 1) % HaitiMissions.all.size
        else if (y > h - 90f && x > 778f && x < w) onLaunch()
        invalidate()
        return true
    }
}
