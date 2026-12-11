package com.wergogo.travelnote.repository

import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.data.places.PlaceSearch

/** A [PlaceSearch] that answers with preset results and records what was searched. */
class FakePlaceSearch(override val isAvailable: Boolean = true) : PlaceSearch {
    var nearbyResult: Result<List<Place>> = Result.success(emptyList())
    var searchResult: Result<List<Place>> = Result.success(emptyList())
    var addressResult: Result<Place?> = Result.success(null)

    val searches = mutableListOf<String>()

    override suspend fun nearby(lat: Double, lng: Double): Result<List<Place>> = nearbyResult

    override suspend fun search(text: String, lat: Double?, lng: Double?): Result<List<Place>> {
        searches += text
        return searchResult
    }

    override suspend fun addressAt(lat: Double, lng: Double): Result<Place?> = addressResult
}
