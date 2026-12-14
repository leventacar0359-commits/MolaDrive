package com.moladrive.auto.model

data class MolaSession(
    val id: String,
    val driverName: String,
    val elapsedMinutes: Int,
    val isBreakRecommended: Boolean = elapsedMinutes >= 120
)

enum class DriveState {
    IDLE,
    DRIVING,
    BREAK_REQUIRED
}
