package pe.tuempuje.app.notifications

internal data class ActivityChanges(val status: Boolean = false, val message: Boolean = false)

internal fun detectActivityChanges(
    hasBaseline: Boolean, previousStatus: String?, previousMessage: String?, status: String,
    message: String?, sender: String?, uid: String, employer: Boolean, previousMessageTracking: Boolean = true,
): ActivityChanges {
    if (!hasBaseline) return ActivityChanges()
    val statusChanged = if (previousStatus == null) employer && status == "pending"
        else previousStatus != status && ((employer && status == "withdrawn") || (!employer && status in setOf("reviewing", "selected", "rejected", "cancelled", "completed")))
    val messageChanged = previousMessageTracking && message != null && message != previousMessage && sender != uid
    return ActivityChanges(statusChanged, messageChanged)
}

internal fun hasRelevantActivity(
    hasBaseline: Boolean,
    previousStatus: String?,
    previousMessage: String?,
    status: String,
    message: String?,
    sender: String?,
    uid: String,
    employer: Boolean,
): Boolean {
    val changes = detectActivityChanges(hasBaseline, previousStatus, previousMessage, status, message, sender, uid, employer)
    return changes.status || changes.message
}
