package com.ramitsuri.notificationjournal.core.model

import kotlinx.serialization.Serializable

/** Matching rule evaluated against a DayGroup's entries for a ReconcileCheck's tag. */
@Serializable
enum class ReconcileCheckMatchType {
    ANY_ENTRY,
    STARTS_WITH,
    CONTAINS_ALL_WORDS,
}
