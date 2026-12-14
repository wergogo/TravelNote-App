package com.wergogo.travelnote.data.places

import com.wergogo.travelnote.data.model.Place

/** Turns a position into nearby place names, and text into places. */
interface PlaceSearch {
    /** False when no service is set up (no API key). The place picker then offers GPS and the map only. */
    val isAvailable: Boolean

    /** Places near a position, nearest first. The street address there comes from [addressAt]. */
    suspend fun nearby(lat: Double, lng: Double): Result<List<Place>>

    /** Places and addresses matching [text], ranked near [lat]/[lng] when given. */
    suspend fun search(text: String, lat: Double? = null, lng: Double? = null): Result<List<Place>>

    /** The address at a position, e.g. where a pin was dropped on the map. */
    suspend fun addressAt(lat: Double, lng: Double): Result<Place?>
}
