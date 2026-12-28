package il.co.pricedrop.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductPageDetectorTest {
    private val headerShare = PageLabel(null, "שיתוף", true)
    private val productShare = PageLabel("שיתוף", null, true)
    private val catalog = PageLabel("מק״ט: 421467", null, false)

    @Test fun requiresBothProductAndHeaderShareControls() {
        assertNull(ProductPageDetector.catalogNumber(listOf(headerShare, catalog)))
        assertNull(ProductPageDetector.catalogNumber(listOf(headerShare, productShare)))
        assertNull(ProductPageDetector.catalogNumber(listOf(headerShare, catalog, productShare.copy(clickable = false))))
        assertEquals("421467", ProductPageDetector.catalogNumber(listOf(headerShare, productShare, catalog)))
    }
}
