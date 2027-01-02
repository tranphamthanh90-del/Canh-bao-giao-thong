package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TrafficLawEngineTest {

    @Test
    fun urbanTwoWayPrimaryStreet_withoutMedian_is50ForBothMotorbikeAndCar() {
        val motoLimit = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.MOTORBIKE,
            isUrban = true,
            isDualCarriageway = false,
            osmSpeedData = null,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        val carLimit = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.CAR,
            isUrban = true,
            isDualCarriageway = false,
            osmSpeedData = null,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        assertEquals(50, motoLimit)
        assertEquals(50, carLimit)
    }

    @Test
    fun urbanDualRoad_withSeparateMotorbikeTag_returns50ForMotorbikeAnd60ForCar() {
        val osm = OsmRoadSpeedData(
            generalSpeedKmh = 60,
            motorbikeSpeedKmh = 50,
            highwayClass = "primary"
        )
        val motoLimit = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.MOTORBIKE,
            isUrban = true,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        val carLimit = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.CAR,
            isUrban = true,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        assertEquals(50, motoLimit)
        assertEquals(60, carLimit)
    }

    @Test
    fun laneSeparatedUrbanRoad_usesRightLaneForMotorbikeAndInnerLaneForCar() {
        val osm = OsmRoadSpeedData(
            innerLaneSpeedKmh = 60,
            rightLaneSpeedKmh = 50,
            highwayClass = "trunk"
        )
        val motoLimit = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.MOTORBIKE,
            isUrban = true,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        val carLimit = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.CAR,
            isUrban = true,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        assertEquals(50, motoLimit)
        assertEquals(60, carLimit)
    }

    @Test
    fun ruralDualRoad_respectsVietnamTT38VehicleDifferences() {
        val osm = OsmRoadSpeedData(generalSpeedKmh = 90, highwayClass = "trunk")
        val car = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.CAR,
            isUrban = false,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        val moto = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.MOTORBIKE,
            isUrban = false,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        val truck = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.TRUCK,
            isUrban = false,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        val moped = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.MOPED,
            isUrban = false,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        assertEquals(90, car)
        assertEquals(70, moto)
        assertEquals(80, truck)
        assertEquals(40, moped)
    }

    @Test
    fun expressway120_isNotClampedDownTo90ForCar() {
        val osm = OsmRoadSpeedData(
            generalSpeedKmh = 120,
            highwayClass = "motorway",
            isExpressway = true
        )
        val car = TrafficLawEngine.computeEffectiveLimit(
            vehicle = VehicleType.CAR,
            isUrban = false,
            isDualCarriageway = true,
            osmSpeedData = osm,
            aiOverrideSpeed = null,
            simMode = false,
            simLimitOverride = null
        )
        assertEquals(120, car)
    }
}
