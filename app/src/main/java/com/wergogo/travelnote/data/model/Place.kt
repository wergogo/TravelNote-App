package com.wergogo.travelnote.data.model

/** A named spot an entry can be pinned to: "Le Comptoir du Panthéon", or "5 Rue Soufflot". */
data class Place(
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    /** What kind of place it is, for display: "Restaurant", "Address". Blank if unknown. */
    val kind: String = "",
    /** Metres from where the search was centred, when the service says. */
    val distanceMeters: Double? = null
)
