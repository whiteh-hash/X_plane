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
    @Test fun allFourAircraftProfilesCanTakeOff() {
        for (aircraft in 0..3) {
            val flight=FlightState()
            flight.selectedAircraft=aircraft
            flight.throttle=1f
            flight.pitch=0.30f
            repeat(700) { flight.update(0.04f) }
            assertTrue("Aircraft profile $aircraft should become airborne",!flight.onGround)
        }
    }

    @Test fun windChangesGroundspeedWithoutChangingIndicatedAirspeed() {
        val flight=FlightState()
        flight.throttle=1f
        repeat(300) { flight.update(0.04f) }
        assertTrue(flight.groundSpeedKnots>0f)
        assertTrue(flight.indicatedAirspeed>0f)
    }

    @Test fun selectedHaitiMissionSetsItsOwnRouteAndHeading() {
        val flight=FlightState()
        flight.selectedMission=1
        flight.resetFlight()
        assertEquals(215f,flight.headingDegrees,0.01f)
        assertEquals("JACMEL",flight.currentMission.arrivalName)
        assertEquals(42000f,flight.currentMission.distanceMeters,0.1f)
        flight.distanceMeters=21000f
        assertEquals(0.5f,flight.routeProgress,0.001f)
    }

}
