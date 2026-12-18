package com.example

import com.example.game.ClutchPhysicsEngine
import com.example.game.Gear
import com.example.game.StageCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClutchPhysicsTest {

    @Test
    fun shiftWithoutClutchCausesGrindAndPenalty() {
        val engine = ClutchPhysicsEngine()
        val initial = engine.reset(StageCatalog.stages.first(), audioEnabled = false, hapticsEnabled = false)
            .copy(clutchPressed = 0.1f)
        val (next, events) = engine.attemptShift(initial, Gear.FIRST, nowMs = 1000L)
        assertEquals(Gear.NEUTRAL, next.gear)
        assertEquals(1, next.grindCount)
        assertEquals(90, next.currentScore)
        assertTrue(events.contains(ClutchPhysicsEngine.Event.GearGrind))
    }

    @Test
    fun shiftWithClutchPressedSucceedsCleanly() {
        val engine = ClutchPhysicsEngine()
        val initial = engine.reset(StageCatalog.stages.first(), audioEnabled = false, hapticsEnabled = false)
            .copy(clutchPressed = 0.9f)
        val (next, events) = engine.attemptShift(initial, Gear.FIRST, nowMs = 1000L)
        assertEquals(Gear.FIRST, next.gear)
        assertEquals(0, next.grindCount)
        assertEquals(100, next.currentScore)
        assertTrue(events.contains(ClutchPhysicsEngine.Event.ShiftClick))
    }

    @Test
    fun dumpingClutchWithHandbrakeOnStallsEngine() {
        val engine = ClutchPhysicsEngine()
        var state = engine.reset(StageCatalog.stages.first(), audioEnabled = false, hapticsEnabled = false)
            .copy(gear = Gear.FIRST, handbrakeEngaged = true, clutchPressed = 0f, gasPressed = 0f)
        var now = 0L
        for (i in 0 until 80) {
            now += 16L
            val (next, _) = engine.step(state, 0.016f, now)
            state = next
            if (state.isStalled) break
        }
        assertTrue("Expected engine to stall when clutch is fully engaged against handbrake", state.isStalled)
        assertEquals(1, state.stallCount)
    }

    @Test
    fun smoothBiteZoneCreepMovesCarForwardOnFlat() {
        val engine = ClutchPhysicsEngine()
        var state = engine.reset(StageCatalog.stages.first(), audioEnabled = false, hapticsEnabled = false)
            .copy(gear = Gear.FIRST, handbrakeEngaged = false, clutchPressed = 0.45f, gasPressed = 0.25f)
        var now = 0L
        for (i in 0 until 120) {
            now += 16L
            val (next, _) = engine.step(state, 0.016f, now)
            state = next
        }
        assertFalse("Expected car not to stall during smooth bite-zone launch", state.isStalled)
        assertTrue("Expected car to move forward, carX=${state.carX}", state.carX > 1.0f)
    }
}
