package online.deilja.xfitv

/**
 * Runtime checks required before XFi TV may report an active protection session.
 *
 * This is deliberately independent of Android APIs so the safety gate can be unit-tested.
 * No VPN/TUN interface is created by this class.
 */
data class EngineReadiness(
    val vpnPermissionGranted: Boolean = false,
    val tunEstablished: Boolean = false,
    val transportHealthy: Boolean = false,
    val strategyValidated: Boolean = false,
    val rollbackAvailable: Boolean = false
) {
    val canRun: Boolean
        get() = vpnPermissionGranted &&
            tunEstablished &&
            transportHealthy &&
            strategyValidated &&
            rollbackAvailable

    fun missingRequirements(): List<String> = buildList {
        if (!vpnPermissionGranted) add("Не выдано системное разрешение VPN")
        if (!tunEstablished) add("Сетевой туннель TUN не создан")
        if (!transportHealthy) add("Транспортный модуль не подтвердил готовность")
        if (!strategyValidated) add("Сетевая стратегия не прошла проверку")
        if (!rollbackAvailable) add("Не готов безопасный возврат обычного соединения")
    }
}

enum class EngineState {
    IDLE,
    PREPARING,
    RUNNING,
    STOPPING,
    ERROR
}

/**
 * Small, deterministic lifecycle guard. RUNNING is unreachable unless every
 * readiness condition is true. The class does not start services or alter traffic.
 */
class EngineStateMachine(initialState: EngineState = EngineState.IDLE) {
    var state: EngineState = initialState
        private set

    fun transition(
        target: EngineState,
        readiness: EngineReadiness = EngineReadiness()
    ): Boolean {
        val allowed = when (state) {
            EngineState.IDLE -> target == EngineState.PREPARING
            EngineState.PREPARING ->
                target == EngineState.STOPPING ||
                    target == EngineState.ERROR ||
                    (target == EngineState.RUNNING && readiness.canRun)
            EngineState.RUNNING ->
                target == EngineState.STOPPING || target == EngineState.ERROR
            EngineState.STOPPING ->
                target == EngineState.IDLE || target == EngineState.ERROR
            EngineState.ERROR -> target == EngineState.IDLE
        }

        if (!allowed) return false
        state = target
        return true
    }
}
