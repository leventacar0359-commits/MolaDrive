package com.moladrive.auto.service

import com.moladrive.auto.model.DriveState
import com.moladrive.auto.model.MolaSession

class MolaService {
    private var currentState: DriveState = DriveState.IDLE

    fun startSession(driverName: String): MolaSession {
        currentState = DriveState.DRIVING
        return MolaSession(
            id = System.currentTimeMillis().toString(),
            driverName = driverName,
            elapsedMinutes = 0
        )
    }

    fun evaluateBreakNeed(session: MolaSession): DriveState {
        currentState = if (session.isBreakRecommended) {
            DriveState.BREAK_REQUIRED
        } else {
            DriveState.DRIVING
        }
        return currentState
    }

    fun getCurrentState(): DriveState = currentState
}
