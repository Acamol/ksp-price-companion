package il.co.pricedrop.companion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareDialogMatcherTest {
    @Test fun recognizesPhoneAndEmulatorShareDialogs() {
        assertTrue(ShareDialogMatcher.isDialog("android.app.AlertDialog"))
        assertTrue(ShareDialogMatcher.isDialog("android.app.Dialog"))
        assertFalse(ShareDialogMatcher.isDialog("android.webkit.WebView"))
    }

    @Test fun recognizesCloseLabelsFromTextOrContentDescriptions() {
        assertTrue(ShareDialogMatcher.isClose(null, "סגור"))
        assertTrue(ShareDialogMatcher.isClose("Close", null))
        assertFalse(ShareDialogMatcher.isClose("שיתוף", null))
    }
}
