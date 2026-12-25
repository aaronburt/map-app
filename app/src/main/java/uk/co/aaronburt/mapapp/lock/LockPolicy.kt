package uk.co.aaronburt.mapapp.lock

object LockPolicy {
    val lockMinutes = listOf(0, 5, 10, 30)
    val signOutDays = listOf(0, 1, 7, 30)

    private const val MINUTE = 60_000L
    private const val DAY = 24 * 60 * MINUTE

    fun lockDue(leftAt: Long?, now: Long, minutes: Int): Boolean = leftAt != null && now - leftAt >= minutes * MINUTE

    fun signOutAt(signedInAt: Long, days: Int): Long? = if (days > 0) signedInAt + days * DAY else null

    fun signOutDue(signedInAt: Long, now: Long, days: Int): Boolean =
        signOutAt(signedInAt, days)?.let { now >= it } ?: false
}
