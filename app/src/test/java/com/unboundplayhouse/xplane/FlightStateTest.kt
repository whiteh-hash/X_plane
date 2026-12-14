package com.unboundplayhouse.xplane

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlightStateTest {
    @Test fun throttleBuildsAirspeed() {
        val flight=FlightState()
        flight.throttle=1f
        repeat(250) { flight.update(0.04f) }
        assertTrue("Airspeed should build under full thrust",flight.indicatedAirspeed>35f)
    }

    @Test fun aircraftCanRotateAfterTakeoffSpeedWithGearRetracted() {
        val flight=FlightState()
        flight.throttle=1f
        flight.gearDown=false
        flight.pitch=0.30f
        repeat(600) { flight.update(0.04f) }
        assertTrue("Trainer should become airborne",!flight.onGround)
        assertTrue("Aircraft should gain altitude",flight.altitudeFeet>0f)
    }

    @Test fun pauseFreezesFlightState() {
        val flight=FlightState()
        flight.throttle=1f
        repeat(100) { flight.update(0.04f) }
        flight.paused=true
        val speed=flight.indicatedAirspeed
        val distance=flight.distanceMeters
        repeat(100) { flight.update(0.04f) }
        assertEquals(speed,flight.indicatedAirspeed,0.001f)
        assertEquals(distance,flight.distanceMeters,0.001f)
    }

    @Test fun bankChangesHeading() {
        val flight=FlightState()
        flight.roll=0.25f
        repeat(100) { flight.update(0.04f) }
        assertTrue("Bank should change heading",flight.headingDegrees>8f)
    }
}
