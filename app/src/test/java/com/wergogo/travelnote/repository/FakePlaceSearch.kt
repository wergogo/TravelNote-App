package com.wergogo.travelnote.repository

import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.data.places.PlaceSearch

/** A [PlaceSearch] that answers with preset results and records what was searched. */
class FakePlaceSearch(override val isAvailable: Boolean = true) : PlaceSearch {
    var nearbyResult: Result<List<Place>> = Result.success(emptyList())
    var searchResult: Result<List<Place>> = Result.success(emptyList())
    /** Answers for particular texts, ahead of [searchResult]. */
    val searchResults = mutableMapOf<String, Result<List<Place>>>()
    var addressResult: Result<Place?> = Result.success(null)

    val searches = mutableListOf<String>()
    /** Where each search was ranked near, in order; null for a search ranked nowhere in particular. */
    val searchedNear = mutableListOf<Pair<Double, Double>?>()

    override suspend fun nearby(lat: Double, lng: Double): Result<List<Place>> = nearbyResult

    override suspend fun search(text: String, lat: Double?, lng: Double?): Result<List<Place>> {
        searches += text
        searchedNear += if (lat != null && lng != null) lat to lng else null
        return searchResults[text] ?: searchResult
    }

    /** How many addresses were looked up. */
    var addressLookups = 0

    override suspend fun addressAt(lat: Double, lng: Double): Result<Place?> {
        addressLookups++
        return addressResult
    }
}
