package uk.co.aaronburt.mapapp.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockPolicyTest {
    @Test
    fun locksAfterTheChosenTimeAway() {
        assertTrue(LockPolicy.lockDue(1000, 1000, 0))
        assertFalse(LockPolicy.lockDue(0, 299_999, 5))
        assertTrue(LockPolicy.lockDue(0, 300_000, 5))
        assertFalse(LockPolicy.lockDue(null, 300_000, 0))
    }

    @Test
    fun signsOutOnlyWhenAskedAndTheTimeIsUp() {
        val day = 86_400_000L
        assertFalse(LockPolicy.signOutDue(0, 1000 * day, 0))
        assertFalse(LockPolicy.signOutDue(0, 7 * day - 1, 7))
        assertTrue(LockPolicy.signOutDue(0, 7 * day, 7))
        assertEquals(day + 5, LockPolicy.signOutAt(5, 1))
        assertNull(LockPolicy.signOutAt(5, 0))
    }
}
