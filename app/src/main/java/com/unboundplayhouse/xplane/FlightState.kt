package com.unboundplayhouse.xplane

import kotlin.math.max

class FlightState {
    @Volatile var pitch: Float = 0f
    @Volatile var roll: Float = 0f
    @Volatile var throttle: Float = 0.35f
    @Volatile var flapSetting: Int = 1
    @Volatile var gearDown: Boolean = true
    @Volatile var paused: Boolean = false
    @Volatile var indicatedAirspeed: Float = 0f
    @Volatile var altitudeFeet: Float = 0f
    @Volatile var headingDegrees: Float = 8f
    @Volatile var verticalSpeed: Float = 0f
    @Volatile var distanceMeters: Float = 0f
    @Volatile var phase: String = "PARKED"
    private var speedMps = 0f

    fun update(dtInput: Float) {
        if (paused) return
        val dt = dtInput.coerceIn(0.001f, 0.05f)
        val thrust = throttle * 100f
        val drag = 0.018f * speedMps * speedMps + 0.9f
        speedMps = max(0f, speedMps + (thrust - drag) * dt)
        indicatedAirspeed = speedMps * 1.94384f
        val liftFactor = (speedMps / 42f).coerceIn(0f, 1.25f)
        val lift = liftFactor * liftFactor * (0.45f + flapSetting * 0.12f)
        val canFly = indicatedAirspeed > 78f && !gearDown
        val verticalAcceleration = if (canFly) (lift + pitch * 1.9f - 0.48f) else -0.65f
        verticalSpeed = (verticalSpeed + verticalAcceleration * dt * 420f).coerceIn(-2400f, 2600f)
        altitudeFeet = max(0f, altitudeFeet + verticalSpeed * dt / 60f)
        if (altitudeFeet <= 0f && verticalSpeed < 0f) {
            verticalSpeed = 0f
            if (indicatedAirspeed < 35f) speedMps = max(0f, speedMps - 4f * dt)
        }
        headingDegrees = (headingDegrees + roll * dt * 18f + 360f) % 360f
        distanceMeters += speedMps * dt
        phase = when {
            distanceMeters >= 130000f && altitudeFeet < 1800f -> "ARRIVED  /  CAP-HAÏTIEN"
            altitudeFeet > 80f -> if (verticalSpeed < -180f) "DESCENDING" else "AIRBORNE"
            indicatedAirspeed > 35f -> "TAKEOFF ROLL"
            else -> "PARKED"
        }
    }
}
