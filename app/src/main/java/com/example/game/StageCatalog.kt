package com.example.game

object StageCatalog {
    val practiceStage = StageDefinition(
        id = 0,
        title = "Free Practice",
        subtitle = "Adjust the hill angle live and experiment freely",
        badgeSlope = "±15°",
        isPractice = true,
        startX = 0f,
        targetMinX = 999f,
        targetMaxX = 1010f,
        targetLabel = "FREE",
        initialHandbrake = true,
        primerHint = "Try catching the amber bite zone while slowly adding gas.",
        slopeAt = { 0f },
    )

    val stages: List<StageDefinition> = listOf(
        StageDefinition(
            id = 1,
            title = "Flat Start & Creep",
            subtitle = "Find the bite point in 1st and glide into the STOP bay",
            badgeSlope = "0°",
            startX = 0f,
            targetMinX = 18f,
            targetMaxX = 24f,
            targetLabel = "STOP",
            maxAllowedRollbackM = 1.0f,
            initialHandbrake = true,
            primerHint = "Clutch in → shift to 1 → release P → ease to Bite Zone",
            slopeAt = { 0f },
        ),
        StageDefinition(
            id = 2,
            title = "Up-Shift Smoothness",
            subtitle = "Launch in 1st, shift cleanly to 2nd, stop at Finish",
            badgeSlope = "0°→2°",
            startX = 0f,
            targetMinX = 36f,
            targetMaxX = 43f,
            targetLabel = "FINISH",
            requiresSecondGear = true,
            maxAllowedRollbackM = 1.0f,
            initialHandbrake = true,
            primerHint = "Build past 14 km/h in 1st, then clutch in and shift to 2",
            slopeAt = { x ->
                when {
                    x < 10f -> 0f
                    x < 24f -> ((x - 10f) / 14f) * 2.5f
                    x < 34f -> 2.5f
                    else -> ((42f - x) / 8f).coerceIn(0f, 1f) * 2.5f
                }
            },
        ),
        StageDefinition(
            id = 3,
            title = "Gentle Hill Start",
            subtitle = "Hold the 7° incline on bite point with minimal rollback",
            badgeSlope = "+7°",
            startX = 0f,
            targetMinX = 19f,
            targetMaxX = 25f,
            targetLabel = "STOP",
            maxAllowedRollbackM = 1.0f,
            initialHandbrake = true,
            primerHint = "Keep P on → lift clutch to Bite Zone + gentle gas → release P",
            slopeAt = { x ->
                when {
                    x < -4f -> 0f
                    x < 16f -> 7f
                    x < 20f -> ((20f - x) / 4f) * 7f
                    else -> 0f
                }
            },
        ),
        StageDefinition(
            id = 4,
            title = "Steep Hill Start",
            subtitle = "Driving test classic on a 13° ramp — under 0.5 m rollback",
            badgeSlope = "+13°",
            startX = 0f,
            targetMinX = 19f,
            targetMaxX = 25f,
            targetLabel = "STOP",
            maxAllowedRollbackM = 0.5f,
            initialHandbrake = true,
            primerHint = "Bring RPM to ~2200 in Bite Zone before releasing P!",
            slopeAt = { x ->
                when {
                    x < -4f -> 0f
                    x < 15.5f -> 13f
                    x < 19.5f -> ((19.5f - x) / 4f) * 13f
                    else -> 0f
                }
            },
        ),
        StageDefinition(
            id = 5,
            title = "Reverse & Hill Dock",
            subtitle = "Reverse into the Dock bay, then climb forward to Finish",
            badgeSlope = "-6°→+5°",
            startX = 0f,
            targetMinX = 14f,
            targetMaxX = 20f,
            targetLabel = "FINISH",
            dockMinX = -11f,
            dockMaxX = -5.5f,
            maxAllowedRollbackM = 0.9f,
            initialHandbrake = true,
            primerHint = "Shift to R and ease back into DOCK, then shift to 1!",
            slopeAt = { x ->
                when {
                    x < -12f -> 0f
                    x < -4f -> 0f
                    x < 2f -> ((x + 4f) / 6f) * 5f
                    x < 12f -> 5f
                    x < 15f -> ((15f - x) / 3f) * 5f
                    else -> 0f
                }
            },
        ),
    )

    fun byId(id: Int): StageDefinition =
        if (id == 0) practiceStage else stages.find { it.id == id } ?: stages.first()

    fun nextAfter(id: Int): StageDefinition? {
        val idx = stages.indexOfFirst { it.id == id }
        return if (idx in 0 until stages.lastIndex) stages[idx + 1] else null
    }
}
