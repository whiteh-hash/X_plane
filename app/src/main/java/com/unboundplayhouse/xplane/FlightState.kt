package com.unboundplayhouse.xplane

import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight fixed-step flight model. SI units internally; aviation units exposed to HUD.
 * This is an arcade/simulation hybrid, not a certified real-aircraft flight model.
 */
class FlightState {
    @Volatile var pitch: Float = 0f
    @Volatile var roll: Float = 0f
    @Volatile var throttle: Float = 0f
    @Volatile var flapSetting: Int = 1
    @Volatile var gearDown: Boolean = true
    @Volatile var paused: Boolean = false
    @Volatile var indicatedAirspeed: Float = 0f
    @Volatile var renderFps: Int = 0
    @Volatile var heapUsedMb: Int = 0
    @Volatile var frameTimeMs: Int = 0
    @Volatile var groundSpeedKnots: Float = 0f
    @Volatile var windSpeedKnots: Float = 8f
    @Volatile var windDirectionDegrees: Float = 110f
    @Volatile var altitudeFeet: Float = 0f
    @Volatile var headingDegrees: Float = 87f
    @Volatile var verticalSpeed: Float = 0f
    @Volatile var distanceMeters: Float = 0f
    @Volatile var phase: String = "PARKED"
    @Volatile var enginePercent: Int = 0
    @Volatile var onGround: Boolean = true
    @Volatile var stallWarning: Boolean = false
    @Volatile var overspeedWarning: Boolean = false
    @Volatile var landingScore: Int = 0
    @Volatile var cameraMode: Int = 0
    @Volatile var selectedAircraft: Int = 2
    @Volatile var selectedMission: Int = 0
    @Volatile var missionComplete: Boolean = false
    @Volatile var crash: Boolean = false
    @Volatile var modelDiagnostics: String = "MODELS: NOT LOADED"

    private var speedMps = 0f
    private var altitudeMeters = 0f
    private var verticalSpeedMps = 0f
    private var headingRadians = Math.toRadians(8.0)
    private var elapsed = 0f
    private var groundRollMeters = 0f

    val aircraftName: String
        get() = when (selectedAircraft) {
            1 -> "VINTAGE  /  TWIN PROPELLER"
            2 -> "SKYLINER 320  /  PASSENGER JET"
            3 -> "REGIONAL  /  TWIN JET"
            else -> "BUSH  /  HIGH-WING TRAINER"
        }

    val currentMission: HaitiMission
        get() = HaitiMissions.all[selectedMission.coerceIn(0,HaitiMissions.all.lastIndex)]

    val routeProgress: Float
        get() = (distanceMeters/currentMission.distanceMeters).coerceIn(0f,1f)

    fun resetFlight() {
        pitch = 0f; roll = 0f; throttle = 0f
        flapSetting = 1; gearDown = true; paused = false
        indicatedAirspeed = 0f; groundSpeedKnots = 0f; altitudeFeet = 0f; verticalSpeed = 0f
        distanceMeters = 0f; phase = "PARKED"; enginePercent = 0
        onGround = true; stallWarning = false; overspeedWarning = false
        landingScore = 0; missionComplete = false; crash = false
        speedMps = 0f; altitudeMeters = 0f; verticalSpeedMps = 0f
        headingRadians = Math.toRadians(currentMission.initialHeadingDegrees); headingDegrees=currentMission.initialHeadingDegrees.toFloat(); elapsed = 0f; groundRollMeters = 0f
    }

    fun update(dtInput: Float) {
        if (paused || crash || missionComplete) return
        val dt = dtInput.coerceIn(0.001f, 0.04f)
        elapsed += dt
        val maxSpeed = when (selectedAircraft) { 1 -> 145f; 2 -> 245f; 3 -> 225f; else -> 72f }
        val thrustAcceleration = when (selectedAircraft) { 1 -> 5.8f; 2 -> 7.2f; 3 -> 6.8f; else -> 3.2f }
        val dragCoefficient = when (selectedAircraft) { 1 -> 0.00040f; 2 -> 0.00012f; 3 -> 0.00014f; else -> 0.00055f }
        val thrust = throttle.coerceIn(0f,1f) * thrustAcceleration
        val drag = dragCoefficient * speedMps * speedMps
        val rollingResistance = if (onGround) 0.16f else 0.025f
        speedMps = (speedMps + (thrust - drag - rollingResistance) * dt).coerceIn(0f,maxSpeed)
        indicatedAirspeed = speedMps * 1.94384f
        enginePercent = (throttle.coerceIn(0f,1f)*100f).toInt()

        val stallSpeed = when (selectedAircraft) { 1 -> 34f; 2 -> 62f; 3 -> 60f; else -> 23f }
        val flapLift = 1f + flapSetting.coerceIn(0,3)*0.12f
        val liftRatio = (speedMps / stallSpeed).coerceIn(0f,1.6f)
        val liftAcceleration = liftRatio*liftRatio*9.81f*0.82f*flapLift
        val weightAcceleration = 9.81f
        val controlAuthority = (speedMps / 25f).coerceIn(0.15f,1f)
        val pitchInput = pitch.coerceIn(-0.45f,0.45f)
        val commandedVertical = pitchInput * 8.5f * controlAuthority
        val verticalAcceleration = if (onGround) 0f else {
            liftAcceleration - weightAcceleration + commandedVertical
        }
        verticalSpeedMps = (verticalSpeedMps + verticalAcceleration*dt).coerceIn(-18f,22f)
        if (onGround) {
            verticalSpeedMps = 0f
            altitudeMeters = 0f
            groundRollMeters += speedMps*dt
            if (speedMps > stallSpeed*1.22f && pitchInput > 0.10f) {
                onGround = false
                phase = "INITIAL CLIMB"
                verticalSpeedMps = 2.2f
            }
        } else {
            altitudeMeters = max(0f,altitudeMeters+verticalSpeedMps*dt)
            if (altitudeMeters <= 0.2f && verticalSpeedMps < 0f) {
                altitudeMeters = 0f
                onGround = true
                verticalSpeedMps = 0f
                val sink = kotlin.math.abs(verticalSpeed)*0.00508f
                landingScore = (100 - (sink*18f).toInt() - (if(gearDown) 0 else 100)).coerceIn(0,100)
                val landingLimit = when(selectedAircraft){2->165f;3->155f;1->105f;else->95f}
                if ((!gearDown && selectedAircraft!=0) || sink > 5.5f || indicatedAirspeed > landingLimit) crash = true
                else if (distanceMeters >= currentMission.distanceMeters) missionComplete = true
            }
        }
        stallWarning = !onGround && indicatedAirspeed < stallSpeed*1.18f
        overspeedWarning = indicatedAirspeed > when(selectedAircraft){1->280f;2->480f;3->450f;else->160f}
        val bank = roll.coerceIn(-0.7f,0.7f)
        val turnRate = (9.81f * kotlin.math.tan(bank.toDouble()) / max(speedMps,12f)).toFloat()
        headingRadians = (headingRadians + turnRate*dt + Math.PI*2) % (Math.PI*2)
        headingDegrees = Math.toDegrees(headingRadians).toFloat()
        val windRelative=Math.toRadians((windDirectionDegrees-headingDegrees).toDouble())
        val headwind=windSpeedKnots*0.514444f*kotlin.math.cos(windRelative).toFloat()
        val groundSpeed=(speedMps-headwind).coerceAtLeast(0f)
        groundSpeedKnots=groundSpeed*1.94384f
        if (!onGround) distanceMeters += groundSpeed*dt
        altitudeFeet = altitudeMeters*3.28084f
        verticalSpeed = verticalSpeedMps*196.85f
        phase = when {
            crash -> "FLIGHT INCIDENT"
            missionComplete -> "MISSION COMPLETE"
            onGround && speedMps < 1f -> "PARKED"
            onGround -> "TAKEOFF ROLL"
            stallWarning -> "STALL WARNING"
            distanceMeters >= currentMission.distanceMeters*0.85f && !onGround && verticalSpeedMps < 0f -> "FINAL APPROACH  /  " + currentMission.arrivalName
            distanceMeters >= currentMission.distanceMeters*0.85f && !onGround -> "ARRIVAL SECTOR  /  " + currentMission.arrivalName
            verticalSpeed > 150f -> "CLIMB"
            verticalSpeed < -150f -> "DESCENT"
            else -> "CRUISE"
        }
    }
}
