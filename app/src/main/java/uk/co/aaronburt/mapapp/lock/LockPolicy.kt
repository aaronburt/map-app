package uk.co.aaronburt.mapapp.lock

object LockPolicy {
    val lockMinutes = listOf(0, 5, 10, 30)
    val signOutDays = listOf(0, 1, 7, 30)

    private const val MINUTE = 60_000L
    private const val DAY = 24 * 60 * MINUTE

    fun lockDue(leftAt: Long?, now: Long, minutes: Int): Boolean = leftAt != null && now - leftAt >= minutes * MINUTE

    fun signOutDue(lastUsed: Long?, now: Long, days: Int): Boolean =
        days > 0 && lastUsed != null && now - lastUsed >= days * DAY
}
