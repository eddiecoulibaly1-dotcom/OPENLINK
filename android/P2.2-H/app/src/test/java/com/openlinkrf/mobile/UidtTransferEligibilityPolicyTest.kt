package com.openlinkrf.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class UidtTransferEligibilityPolicyTest {
    private fun input(api: Int = 34, bytes: Long = UidtTransferEligibilityPolicy.MIN_UIDT_BYTES,
        confirmed: Boolean = true, visible: Boolean = true, notifications: Boolean = true) =
        UidtTransferEligibilityInput(api, bytes, confirmed, visible, notifications)

    @Test fun longVisibleConfirmedTransferUsesUidt() {
        assertEquals(TransferExecutionRoute.UIDT, UidtTransferEligibilityPolicy.decide(input()).route)
    }
    @Test fun unconfirmedTransferIsRejected() {
        assertEquals(TransferExecutionRoute.REJECT, UidtTransferEligibilityPolicy.decide(input(confirmed = false)).route)
    }
    @Test fun invalidSizeIsRejected() {
        assertEquals(TransferExecutionRoute.REJECT, UidtTransferEligibilityPolicy.decide(input(bytes = 0L)).route)
        assertEquals(TransferExecutionRoute.REJECT, UidtTransferEligibilityPolicy.decide(input(bytes = 26L * 1024 * 1024)).route)
    }
    @Test fun preAndroid14UsesWorkManager() {
        assertEquals(TransferExecutionRoute.WORK_MANAGER, UidtTransferEligibilityPolicy.decide(input(api = 33)).route)
    }
    @Test fun shortTransferUsesWorkManager() {
        assertEquals(TransferExecutionRoute.WORK_MANAGER, UidtTransferEligibilityPolicy.decide(input(bytes = 4L * 1024 * 1024)).route)
    }
    @Test fun invisibleActivityUsesWorkManager() {
        assertEquals(TransferExecutionRoute.WORK_MANAGER, UidtTransferEligibilityPolicy.decide(input(visible = false)).route)
    }
    @Test fun disabledNotificationsUseWorkManager() {
        assertEquals(TransferExecutionRoute.WORK_MANAGER, UidtTransferEligibilityPolicy.decide(input(notifications = false)).route)
    }
}
