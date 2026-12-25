package uk.co.aaronburt.mapapp.lock

import org.junit.Assert.assertFalse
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
    fun signsOutOnlyWhenAskedAndUnused() {
        val day = 86_400_000L
        assertFalse(LockPolicy.signOutDue(0, 1000 * day, 0))
        assertFalse(LockPolicy.signOutDue(null, 1000 * day, 1))
        assertFalse(LockPolicy.signOutDue(0, 7 * day - 1, 7))
        assertTrue(LockPolicy.signOutDue(0, 7 * day, 7))
    }
}
