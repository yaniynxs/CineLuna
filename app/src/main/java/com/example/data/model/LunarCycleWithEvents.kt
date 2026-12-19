package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Relational Room projection pairing a [LunarCycleEntity] with all of its ordered
 * daily/milestone [LunarPhaseEventEntity] predictions.
 */
data class LunarCycleWithEvents(
    @Embedded
    val cycle: LunarCycleEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "cycleId"
    )
    val events: List<LunarPhaseEventEntity>
)
