package com.wergogo.travelnote.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.ui.theme.Success
import com.wergogo.travelnote.ui.theme.Warning
import com.wergogo.travelnote.util.DefaultImages
import com.wergogo.travelnote.util.TripPhase
import com.wergogo.travelnote.util.formatMoney
import com.wergogo.travelnote.util.tripDateRangeLabel
import com.wergogo.travelnote.util.tripPhase
import com.wergogo.travelnote.util.tripPhaseLabel
import java.time.LocalDate

/**
 * A trip on Home: its cover, name, "destination · dates", where today falls (the same pill as on
 * the trip's page) and how many are going. [today] is a parameter for previews and tests.
 */
@Composable
fun TripCard(
    trip: Trip,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        // White, like the trip page's day rows.
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Cover image: decoration, as the trip's name is printed below it.
            Image(
                painter = painterResource(DefaultImages.cover(trip.coverId)),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentScale = ContentScale.Crop
            )
            Column(Modifier.padding(start = 14.dp, top = 12.dp, end = 14.dp, bottom = 14.dp)) {
                Text(text = trip.name, style = MaterialTheme.typography.titleMedium)
                val dates = tripDateRangeLabel(trip.startDate, trip.endDate)
                Text(
                    text = if (trip.destination.isBlank()) dates else "${trip.destination} · $dates",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tripPhase(trip.startDate, trip.endDate, today)?.let { TripPhasePill(it) }
                    Spacer(Modifier.weight(1f))
                    if (trip.memberIds.isNotEmpty()) {
                        Text(
                            text = "${trip.memberIds.size} member${if (trip.memberIds.size != 1) "s" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Where today falls against a trip's dates: "Day 5 of 12" in teal, "Starts in 7 days" in light
 * coral, "Ended Aug 17" in sand. A plain label, not a chip, and its words keep 4.5:1 or more.
 */
@Composable
fun TripPhasePill(phase: TripPhase, modifier: Modifier = Modifier) {
    val (container, content) = when (phase) {
        is TripPhase.During -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        is TripPhase.Before -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        is TripPhase.After -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = container, contentColor = content, shape = CircleShape, modifier = modifier) {
        Text(
            tripPhaseLabel(phase),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Overlapping circular avatar row for trip member display. */
@Composable
fun MemberAvatarRow(
    members: List<Member>,
    maxVisible: Int = 4,
    modifier: Modifier = Modifier
) {
    val visible = members.take(maxVisible)
    val extra = members.size - visible.size

    Row(modifier = modifier) {
        visible.forEachIndexed { index, member ->
            Box(
                modifier = Modifier
                    .offset(x = (-8 * index).dp)
                    .size(32.dp)
                    .clip(CircleShape)
            ) {
                Image(
                    painter = painterResource(DefaultImages.avatar(member.avatarId)),
                    contentDescription = member.nickname,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        if (extra > 0) {
            Box(
                modifier = Modifier
                    .offset(x = (-8 * visible.size).dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+$extra",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Horizontal progress bar: spent vs total budget.
 * Green when under budget, coral/orange when >= 90%.
 */
@Composable
fun BudgetBar(
    spent: Double,
    total: Double,
    currency: String,
    modifier: Modifier = Modifier
) {
    val fraction = if (total > 0) (spent / total).coerceIn(0.0, 1.0).toFloat() else 0f
    val isWarning = spent / total.coerceAtLeast(0.01) >= 0.9
    val trackColor = if (isWarning) Warning else Success

    Column(modifier = modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(MaterialTheme.shapes.small),
            color = trackColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatMoney(currency, spent)} spent / ${formatMoney(currency, total)} total",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val remaining = total - spent
            Text(
                text = "${formatMoney(currency, remaining.coerceAtLeast(0.0))} left",
                style = MaterialTheme.typography.bodySmall,
                color = if (isWarning) Warning else Success,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/** Shown in place of a trip's screens once it has been deleted or the user is no longer a member. */
@Composable
fun TripUnavailable(onBackToTrips: () -> Unit, modifier: Modifier = Modifier.fillMaxSize()) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        EmptyState(
            message = "This trip is no longer available. It may have been deleted, or you're no longer a member.",
            action = { PrimaryButton(text = "Back to my trips", onClick = onBackToTrips) }
        )
    }
}
