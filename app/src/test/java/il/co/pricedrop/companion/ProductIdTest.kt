package il.co.pricedrop.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductIdTest {
    @Test fun extractsSharedKspLink() {
        assertEquals("503737", ProductId.fromLink("Look https://www.ksp.co.il/web/item/503737?x=1"))
        assertEquals("123", ProductId.fromLink("https://ksp.co.il/web/item/123/name"))
        assertEquals("476215", ProductId.fromLink("https://ksp.co.il/mob/item/476215?ref=homeCampaigns"))
    }

    @Test fun rejectsOtherSitesAndUnlabelledNumbers() {
        assertNull(ProductId.fromLink("https://ksp.co.il.evil.test/web/item/503737"))
        assertNull(ProductId.fromLink("https://example.com/web/item/503737"))
        assertNull(ProductId.fromLink("https://ksp.co.il/web/item/12345678901"))
        assertNull(ProductId.fromScreen("Price 999"))
    }

    @Test fun catalogNumbersAreNotProductIds() {
        assertNull(ProductId.fromScreen("מק״ט: 503737"))
        assertNull(ProductId.fromScreen("SKU\n12345"))
        assertNull(ProductId.fromLink("מק״ט: 503737"))
    }

    @Test fun rejectsAmbiguousScreenContent() {
        assertNull(ProductId.fromScreen("https://ksp.co.il/web/item/123\nhttps://ksp.co.il/web/item/456"))
        assertEquals("123", ProductId.fromScreen("https://ksp.co.il/web/item/123\nמק״ט: 456"))
    }
}
