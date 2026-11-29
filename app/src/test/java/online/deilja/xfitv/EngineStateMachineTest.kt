package online.deilja.xfitv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineStateMachineTest {
    private val ready = EngineReadiness(
        vpnPermissionGranted = true,
        tunEstablished = true,
        transportHealthy = true,
        strategyValidated = true,
        rollbackAvailable = true
    )

    @Test
    fun runningIsRejectedWhenAnyRequirementIsMissing() {
        val machine = EngineStateMachine()
        assertTrue(machine.transition(EngineState.PREPARING))

        val incomplete = ready.copy(transportHealthy = false)
        assertFalse(machine.transition(EngineState.RUNNING, incomplete))
        assertEquals(EngineState.PREPARING, machine.state)
        assertTrue(incomplete.missingRequirements().contains(
            "Транспортный модуль не подтвердил готовность"
        ))
    }

    @Test
    fun runningRequiresEveryReadinessCheck() {
        val machine = EngineStateMachine()
        assertTrue(machine.transition(EngineState.PREPARING))
        assertTrue(machine.transition(EngineState.RUNNING, ready))
        assertEquals(EngineState.RUNNING, machine.state)
    }

    @Test
    fun runningCannotBeEnteredDirectlyFromIdle() {
        val machine = EngineStateMachine()
        assertFalse(machine.transition(EngineState.RUNNING, ready))
        assertEquals(EngineState.IDLE, machine.state)
    }

    @Test
    fun stopReturnsToIdle() {
        val machine = EngineStateMachine()
        assertTrue(machine.transition(EngineState.PREPARING))
        assertTrue(machine.transition(EngineState.RUNNING, ready))
        assertTrue(machine.transition(EngineState.STOPPING))
        assertTrue(machine.transition(EngineState.IDLE))
        assertEquals(EngineState.IDLE, machine.state)
    }

    @Test
    fun errorRequiresExplicitResetBeforePreparingAgain() {
        val machine = EngineStateMachine()
        assertTrue(machine.transition(EngineState.PREPARING))
        assertTrue(machine.transition(EngineState.ERROR))
        assertFalse(machine.transition(EngineState.PREPARING))
        assertTrue(machine.transition(EngineState.IDLE))
        assertTrue(machine.transition(EngineState.PREPARING))
    }
}
