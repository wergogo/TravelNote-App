package com.wergogo.travelnote.data.places

import com.wergogo.travelnote.DefaultLocaleRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class GeoapifyApiTest {
    @get:Rule val localeRule = DefaultLocaleRule()

    // ── request URLs ─────────────────────────────────────────────────────────

    @Test
    fun `reverse geocoding asks for the point with a dot decimal, whatever the device language`() {
        Locale.setDefault(Locale.GERMANY)   // restored by localeRule
        assertEquals(
            "https://api.geoapify.com/v1/geocode/reverse?lat=48.846200&lon=2.346400&apiKey=k%2B1",
            GeoapifyApi.reverseUrl(48.8462, 2.3464, "k+1")
        )
    }

    @Test
    fun `nearby places are searched in a circle around the point, with no bias`() {
        // A proximity bias made an area with nothing around take 4 to 9 seconds to answer.
        val url = GeoapifyApi.placesUrl(48.8462, 2.3464, "key")
        assertTrue(url, url.startsWith("https://api.geoapify.com/v2/places?categories="))
        assertTrue(url, url.endsWith("&filter=circle:2.346400,48.846200,500&limit=20&apiKey=key"))
    }

    @Test
    fun `search text is encoded and ranked near the point when there is one`() {
        assertEquals(
            "https://api.geoapify.com/v1/geocode/autocomplete?text=Gare+du+Nord&bias=proximity:2.346400,48.846200&limit=8&apiKey=key",
            GeoapifyApi.autocompleteUrl("Gare du Nord", 48.8462, 2.3464, "key")
        )
        assertEquals(
            "https://api.geoapify.com/v1/geocode/autocomplete?text=caf%C3%A9&limit=8&apiKey=key",
            GeoapifyApi.autocompleteUrl("café", null, null, "key")
        )
    }

    // ── responses ────────────────────────────────────────────────────────────

    @Test
    fun `a named place keeps its name, its address and its kind`() {
        val places = GeoapifyApi.parseFeatures(
            """
            {"type":"FeatureCollection","features":[{"type":"Feature","properties":{
              "name":"Le Comptoir du Panthéon","address_line1":"Le Comptoir du Panthéon",
              "address_line2":"5 Rue Soufflot, 75005 Paris, France",
              "formatted":"Le Comptoir du Panthéon, 5 Rue Soufflot, 75005 Paris, France",
              "categories":["catering","catering.restaurant","catering.restaurant.french"],
              "lat":48.8463,"lon":2.3447,"distance":40}}]}
            """
        )

        val place = places.single()
        assertEquals("Le Comptoir du Panthéon", place.name)
        assertEquals("5 Rue Soufflot, 75005 Paris, France", place.address)
        assertEquals("Restaurant", place.kind)
        assertEquals(48.8463, place.lat, 0.0)
        assertEquals(2.3447, place.lng, 0.0)
        assertEquals(40.0, place.distanceMeters!!, 0.0)
    }

    @Test
    fun `an address without a name is named by its first line`() {
        val place = GeoapifyApi.parseFeatures(
            """
            {"features":[{"properties":{"address_line1":"5 Rue Soufflot","address_line2":"75005 Paris, France",
              "result_type":"building","lat":48.8462,"lon":2.3464}}]}
            """
        ).single()

        assertEquals("5 Rue Soufflot", place.name)
        assertEquals("75005 Paris, France", place.address)
        assertEquals("Address", place.kind)
        assertNull(place.distanceMeters)
    }

    @Test
    fun `features without a position or a name are skipped`() {
        val places = GeoapifyApi.parseFeatures(
            """{"features":[{"properties":{"name":"Nowhere"}},{"properties":{"lat":1.0,"lon":2.0}}]}"""
        )
        assertEquals(emptyList<Any>(), places)
    }

    @Test
    fun `a response without features is an empty list`() {
        assertEquals(emptyList<Any>(), GeoapifyApi.parseFeatures("""{"type":"FeatureCollection","features":[]}"""))
        assertEquals(emptyList<Any>(), GeoapifyApi.parseFeatures("""{"type":"FeatureCollection"}"""))
    }
}
