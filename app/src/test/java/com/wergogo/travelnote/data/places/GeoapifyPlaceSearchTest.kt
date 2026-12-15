package com.wergogo.travelnote.data.places

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GeoapifyPlaceSearchTest {

    private val address = """{"features":[{"properties":{"address_line1":"5 Rue Soufflot",
        "address_line2":"75005 Paris","result_type":"building","lat":48.8462,"lon":2.3464,"distance":15}}]}"""
    private val places = """{"features":[
        {"properties":{"name":"Panthéon","address_line1":"Panthéon","address_line2":"Place du Panthéon, Paris",
          "categories":["tourism","tourism.sights"],"lat":48.8462,"lon":2.3460,"distance":120}},
        {"properties":{"name":"Le Comptoir","address_line1":"Le Comptoir","address_line2":"5 Rue Soufflot, Paris",
          "categories":["catering","catering.restaurant"],"lat":48.8463,"lon":2.3447,"distance":40}}]}"""

    private val requested = mutableListOf<String>()

    private fun search(key: String = "key", respond: (String) -> String) =
        GeoapifyPlaceSearch(key) { url -> requested += url; respond(url) }

    @Test
    fun `without an API key the search is unavailable and asks nothing`() = runTest {
        val search = search(key = "") { error("no request expected") }

        assertFalse(search.isAvailable)
        assertTrue(search.nearby(48.8, 2.3).isFailure)
        assertTrue(search.search("pan").isFailure)
        assertTrue(requested.isEmpty())
    }

    @Test
    fun `nearby lists the places around the point, nearest first, in one request`() = runTest {
        val search = search { url -> if ("/v2/places" in url) places else address }

        val names = search.nearby(48.8462, 2.3464).getOrThrow().map { it.name }

        // The street address there is My position's job (addressAt), so it isn't asked twice.
        // Nearest by their own positions: the Panthéon is about 30 m away, Le Comptoir 125 m.
        assertEquals(listOf("Panthéon", "Le Comptoir"), names)
        assertEquals(1, requested.size)
    }

    @Test
    fun `nearby works out how far each place is, nearest first`() = runTest {
        // Without a bias, the Places API gives no distances.
        val undistanced = """{"features":[
            {"properties":{"name":"Panthéon","address_line1":"Panthéon","lat":48.8462,"lon":2.3460}},
            {"properties":{"name":"Le Comptoir","address_line1":"Le Comptoir","lat":48.84625,"lon":2.3463}}]}"""
        val search = search { undistanced }

        val places = search.nearby(48.8462, 2.3464).getOrThrow()

        assertEquals(listOf("Le Comptoir", "Panthéon"), places.map { it.name })
        assertEquals(listOf(9, 29), places.map { it.distanceMeters!!.toInt() })
    }

    @Test
    fun `nearby fails when the places lookup fails`() = runTest {
        val search = search { throw IOException("offline") }

        assertTrue(search.nearby(48.8462, 2.3464).isFailure)
    }

    @Test
    fun `search returns the matching places`() = runTest {
        val search = search { places }

        assertEquals(2, search.search("pan", 48.8, 2.3).getOrThrow().size)
        assertTrue(requested.single().startsWith("https://api.geoapify.com/v1/geocode/autocomplete?text=pan"))
    }

    @Test
    fun `blank search text asks nothing`() = runTest {
        val search = search { error("no request expected") }

        assertEquals(emptyList<Any>(), search.search("  ").getOrThrow())
    }

    @Test
    fun `the address at a dropped pin is the first result`() = runTest {
        val search = search { address }

        assertEquals("5 Rue Soufflot", search.addressAt(48.8462, 2.3464).getOrThrow()?.name)
    }

    @Test
    fun `cancellation is not swallowed`() = runTest {
        val search = search { throw CancellationException("left the screen") }

        val thrown = runCatching { search.search("pan") }.exceptionOrNull()

        assertTrue("expected the cancellation to propagate, got $thrown", thrown is CancellationException)
    }
}
