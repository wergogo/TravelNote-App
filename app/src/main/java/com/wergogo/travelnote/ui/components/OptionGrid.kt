package com.wergogo.travelnote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.ExpenseCategory
import com.wergogo.travelnote.ui.theme.TravelnoteTheme

/** One choice in an [OptionGrid]: [color] tints and outlines it when chosen, [iconColor] draws its icon. */
data class GridOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val iconColor: Color = color
)

/**
 * Single-choice picker laid out as rows of equal-width icon buttons, so every option is visible
 * without scrolling. Announced to accessibility services as a radio group. It uses up to [columns]
 * per row, fewer when the longest label wouldn't fit at the phone's font size.
 */
@Composable
fun <T> OptionGrid(
    options: List<GridOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 3
) {
    val labelWidth = widestTextWidth(
        options.map { it.label },
        MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val spacing = 8.dp
        val needed = labelWidth + 12.dp   // the button's own padding and outline
        var perRow = columns.coerceAtMost(options.size).coerceAtLeast(1)
        while (perRow > 1 && (maxWidth - spacing * (perRow - 1)) / perRow < needed) perRow--
        OptionRows(options, selected, onSelect, perRow, spacing)
    }
}

@Composable
private fun <T> OptionRows(
    options: List<GridOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    perRow: Int,
    spacing: Dp
) {
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        options.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { option ->
                    OptionButton(
                        option = option,
                        selected = option.value == selected,
                        onClick = { onSelect(option.value) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Keep buttons the same width on a shorter last row.
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun <T> OptionButton(
    option: GridOption<T>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.small
    val tint = if (selected) option.iconColor else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = shape,
        color = if (selected) option.color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) option.color else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(imageVector = option.icon, contentDescription = null, tint = tint)
                // The colour stays on the icon, outline and fill; the words stay dark to be read.
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // A tick, so the choice isn't shown by colour alone.
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(option.iconColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

/** The expense categories as grid options. */
fun expenseCategoryOptions(): List<GridOption<ExpenseCategory>> =
    ExpenseCategory.entries.map { GridOption(it, it.displayName(), it.icon, it.color, it.iconColor) }

/** The event types as grid options, most common first. */
fun eventTypeOptions(): List<GridOption<EventType>> =
    EventType.entries.map { GridOption(it, it.label, it.icon, it.color, it.iconColor) }

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun OptionGridPreview() {
    TravelnoteTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OptionGrid(options = expenseCategoryOptions(), selected = ExpenseCategory.FOOD, onSelect = {})
            OptionGrid(options = eventTypeOptions(), selected = EventType.FLIGHT, onSelect = {})
        }
    }
}
