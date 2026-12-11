package com.wergogo.travelnote.data.places

import com.wergogo.travelnote.data.model.Place
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Place names from Geoapify (free plan: 3,000 requests a day, results may be stored). The free plan
 * requires a "Powered by Geoapify" credit wherever these names are shown, plus OpenStreetMap's.
 */
class GeoapifyPlaceSearch(
    private val apiKey: String,
    private val get: suspend (url: String) -> String = ::httpGet
) : PlaceSearch {

    override val isAvailable: Boolean = apiKey.isNotBlank()

    override suspend fun nearby(lat: Double, lng: Double): Result<List<Place>> = guarded {
        val address = attempt { GeoapifyApi.parseFeatures(get(GeoapifyApi.reverseUrl(lat, lng, apiKey))).firstOrNull() }
        val places = attempt { GeoapifyApi.parseFeatures(get(GeoapifyApi.placesUrl(lat, lng, apiKey))) }
        if (address.isFailure && places.isFailure) throw address.exceptionOrNull()!!
        (listOfNotNull(address.getOrNull()) + places.getOrDefault(emptyList()))
            .distinctBy { it.name to it.address }
            .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
    }

    override suspend fun search(text: String, lat: Double?, lng: Double?): Result<List<Place>> = guarded {
        if (text.isBlank()) emptyList()
        else GeoapifyApi.parseFeatures(get(GeoapifyApi.autocompleteUrl(text.trim(), lat, lng, apiKey)))
    }

    override suspend fun addressAt(lat: Double, lng: Double): Result<Place?> = guarded {
        GeoapifyApi.parseFeatures(get(GeoapifyApi.reverseUrl(lat, lng, apiKey))).firstOrNull()
    }

    /** Fails without a key; otherwise runs [block], turning errors into a failure but never cancellation. */
    private suspend fun <T> guarded(block: suspend () -> T): Result<T> {
        if (!isAvailable) return Result.failure(IllegalStateException("Place search isn't set up"))
        return attempt { block() }
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

/** Geoapify request URLs and the GeoJSON its geocoding and Places APIs all answer with. */
internal object GeoapifyApi {
    private const val BASE = "https://api.geoapify.com"

    // Broad "what's around me" kinds for the Places API (a parent key includes its children).
    private const val NEARBY_CATEGORIES =
        "catering,accommodation,commercial,entertainment,tourism,activity,heritage,public_transport,airport"

    fun reverseUrl(lat: Double, lng: Double, key: String): String =
        "$BASE/v1/geocode/reverse?lat=${coord(lat)}&lon=${coord(lng)}&apiKey=${encode(key)}"

    fun placesUrl(lat: Double, lng: Double, key: String, radiusMeters: Int = 500, limit: Int = 20): String =
        "$BASE/v2/places?categories=$NEARBY_CATEGORIES" +
            "&filter=circle:${coord(lng)},${coord(lat)},$radiusMeters" +
            "&bias=proximity:${coord(lng)},${coord(lat)}&limit=$limit&apiKey=${encode(key)}"

    fun autocompleteUrl(text: String, lat: Double?, lng: Double?, key: String, limit: Int = 8): String {
        val bias = if (lat != null && lng != null) "&bias=proximity:${coord(lng)},${coord(lat)}" else ""
        return "$BASE/v1/geocode/autocomplete?text=${encode(text)}$bias&limit=$limit&apiKey=${encode(key)}"
    }

    /** Places from a GeoJSON FeatureCollection; features without a name or a position are skipped. */
    fun parseFeatures(json: String): List<Place> {
        val features = JSONObject(json).optJSONArray("features") ?: return emptyList()
        return (0 until features.length()).mapNotNull { i ->
            val p = features.optJSONObject(i)?.optJSONObject("properties") ?: return@mapNotNull null
            if (!p.has("lat") || !p.has("lon")) return@mapNotNull null
            val line1 = p.optString("address_line1")
            val line2 = p.optString("address_line2")
            val name = p.optString("name").ifBlank { line1 }
            if (name.isBlank()) return@mapNotNull null
            Place(
                name = name,
                // When the name is the first address line, the second line is the rest of the address.
                address = if (name == line1) line2 else p.optString("formatted").ifBlank { line2 },
                lat = p.getDouble("lat"),
                lng = p.getDouble("lon"),
                kind = kindOf(p),
                distanceMeters = if (p.has("distance")) p.getDouble("distance") else null
            )
        }
    }

    /** "catering.restaurant" → "Restaurant"; a plain address → "Address". */
    private fun kindOf(p: JSONObject): String {
        val categories = p.optJSONArray("categories")
        if (categories != null && categories.length() > 0) {
            val all = (0 until categories.length()).map { categories.optString(it) }
            val category = all.firstOrNull { it.count { c -> c == '.' } == 1 } ?: all.first()
            return category.substringAfterLast('.').replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
        return when (val type = p.optString("result_type")) {
            "", "unknown" -> ""
            "building", "street", "amenity", "postcode" -> "Address"
            else -> type.replaceFirstChar { it.uppercase() }
        }
    }

    // Six decimals (about 10 cm) with a dot, whatever the device language.
    private fun coord(value: Double) = String.format(Locale.US, "%.6f", value)

    private fun encode(text: String) = URLEncoder.encode(text, "UTF-8")
}

/** A plain HTTPS GET on the IO dispatcher, with timeouts. */
internal suspend fun httpGet(url: String): String = withContext(Dispatchers.IO) {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.setRequestProperty("Accept", "application/json")
        val code = connection.responseCode
        if (code !in 200..299) throw IOException("Place search failed (HTTP $code)")
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}
