package com.masterofpuppets.thepips.data.mapper

import com.masterofpuppets.thepips.data.local.PipEntity
import com.masterofpuppets.thepips.data.local.ScheduleEntity
import com.masterofpuppets.thepips.data.local.ScheduleWithPip
import com.masterofpuppets.thepips.domain.model.Pip
import com.masterofpuppets.thepips.domain.model.PipSchedule
import com.masterofpuppets.thepips.domain.model.PipSlot
import com.masterofpuppets.thepips.domain.model.Schedule

fun PipEntity.toPip(): Pip {
    return Pip(
        id = id,
        name = name,
        isActive = isActive,
        globalVolume = globalVolume,
        fadeMs = fadeMs,
        slots = listOf(
            PipSlot(slot1Hz, slot1DurationMs),
            PipSlot(slot2Hz, slot2DurationMs),
            PipSlot(slot3Hz, slot3DurationMs),
            PipSlot(slot4Hz, slot4DurationMs),
            PipSlot(slot5Hz, slot5DurationMs),
            PipSlot(slot6Hz, slot6DurationMs),
            PipSlot(slot7Hz, slot7DurationMs),
            PipSlot(slot8Hz, slot8DurationMs)
        )
    )
}

fun Pip.toPipEntity(): PipEntity {
    return PipEntity(
        id = id,
        name = name,
        isActive = isActive,
        globalVolume = globalVolume,
        slot1Hz = slots[0].frequencyHz,
        slot1DurationMs = slots[0].durationMs,
        slot2Hz = slots[1].frequencyHz,
        slot2DurationMs = slots[1].durationMs,
        slot3Hz = slots[2].frequencyHz,
        slot3DurationMs = slots[2].durationMs,
        slot4Hz = slots[3].frequencyHz,
        slot4DurationMs = slots[3].durationMs,
        slot5Hz = slots[4].frequencyHz,
        slot5DurationMs = slots[4].durationMs,
        slot6Hz = slots[5].frequencyHz,
        slot6DurationMs = slots[5].durationMs,
        slot7Hz = slots[6].frequencyHz,
        slot7DurationMs = slots[6].durationMs,
        slot8Hz = slots[7].frequencyHz,
        slot8DurationMs = slots[7].durationMs,
        fadeMs = fadeMs
    )
}

fun ScheduleEntity.toSchedule(): Schedule {
    return Schedule(
        id = id,
        pipId = pipId,
        isEnabled = isEnabled,
        minuteMask = minuteMask,
        daysOfWeekMask = daysOfWeekMask,
        startHour = startHour,
        endHour = endHour
    )
}

fun Schedule.toScheduleEntity(): ScheduleEntity {
    return ScheduleEntity(
        id = id,
        pipId = pipId,
        isEnabled = isEnabled,
        minuteMask = minuteMask,
        daysOfWeekMask = daysOfWeekMask,
        startHour = startHour,
        endHour = endHour
    )
}

fun ScheduleWithPip.toPipSchedule(): PipSchedule {
    return PipSchedule(
        schedule = schedule.toSchedule(),
        pip = pip.toPip()
    )
}