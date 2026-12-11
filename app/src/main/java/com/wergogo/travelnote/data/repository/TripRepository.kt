package com.wergogo.travelnote.data.repository

import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.model.TripDraft
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    /** The current user's trips. Fails (throws to the collector) if they can't be loaded. */
    fun observeMyTrips(): Flow<List<Trip>>

    /** One trip, or null once it doesn't exist or the current user can no longer read it. */
    fun observeTrip(tripId: String): Flow<Trip?>

    fun observeMembers(tripId: String): Flow<List<Member>>
    suspend fun createTrip(draft: TripDraft): Result<Trip>
    suspend fun updateTrip(tripId: String, draft: TripDraft): Result<Unit>
    suspend fun joinTrip(code: String): Result<String>      // returns tripId
    suspend fun leaveTrip(tripId: String): Result<Unit>
    /** Owner only. Deletes the trip with its days and entries for every member. */
    suspend fun deleteTrip(tripId: String): Result<Unit>
    suspend fun regenerateJoinCode(tripId: String): Result<String>

    /**
     * Makes sure every trip the current user belongs to has a join-code lookup record, so codes of
     * trips created before 1.0.2 keep working. Cheap to call repeatedly: it runs once per user per
     * process.
     */
    suspend fun ensureJoinCodes(): Result<Unit>
}
