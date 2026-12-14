package com.unboundplayhouse.xplane

class FlightState {
    @Volatile var pitch: Float = 0f
    @Volatile var roll: Float = 0f
    @Volatile var throttle: Float = 0.62f
    @Volatile var flapSetting: Int = 0
    @Volatile var gearDown: Boolean = true
    @Volatile var paused: Boolean = false
    @Volatile var indicatedAirspeed: Float = 118f
    @Volatile var altitudeFeet: Float = 3500f
    @Volatile var headingDegrees: Float = 87f
    @Volatile var verticalSpeed: Float = 420f
}
