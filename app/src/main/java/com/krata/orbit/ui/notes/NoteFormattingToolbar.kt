package com.krata.orbit.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.krata.orbit.util.InlineStyle

/** Formatting controls shown above the note body. Chips mirror the app's selectable chips. */
@Composable
fun NoteFormattingToolbar(
    editText: NoteEditText,
    refreshKey: Int,
    onAction: () -> Unit
) {
    val state = remember(refreshKey) { editText.formatState() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FormatChip(selected = state.bold, label = "Bold", onClick = {
            editText.toggleInline(InlineStyle.BOLD)
            onAction()
        }) { color ->
            Text(
                text = "B",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
        FormatChip(selected = state.italic, label = "Italic", onClick = {
            editText.toggleInline(InlineStyle.ITALIC)
            onAction()
        }) { color ->
            Text(
                text = "I",
                style = MaterialTheme.typography.labelLarge.copy(fontStyle = FontStyle.Italic),
                color = color
            )
        }
        FormatChip(selected = state.underline, label = "Underline", onClick = {
            editText.toggleInline(InlineStyle.UNDERLINE)
            onAction()
        }) { color ->
            Text(
                text = "U",
                style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
                color = color
            )
        }
        FormatChip(selected = state.strike, label = "Strikethrough", onClick = {
            editText.toggleInline(InlineStyle.STRIKE)
            onAction()
        }) { color ->
            Text(
                text = "S",
                style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.LineThrough),
                color = color
            )
        }
        FormatChip(selected = state.heading1, label = "Heading 1", onClick = {
            editText.toggleHeading(1)
            onAction()
        }) { color ->
            Text(text = "H1", style = MaterialTheme.typography.labelMedium, color = color)
        }
        FormatChip(selected = state.heading2, label = "Heading 2", onClick = {
            editText.toggleHeading(2)
            onAction()
        }) { color ->
            Text(text = "H2", style = MaterialTheme.typography.labelMedium, color = color)
        }
        FormatChip(selected = state.bullet, label = "Bullet list", onClick = {
            editText.toggleBulletList()
            onAction()
        }) { color ->
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
        FormatChip(selected = state.numbered, label = "Numbered list", onClick = {
            editText.toggleNumberedList()
            onAction()
        }) { color ->
            Icon(
                imageVector = Icons.Outlined.FormatListNumbered,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FormatChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val background = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surfaceContainerHigh
    val foreground = if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .height(38.dp)
            .defaultMinSize(minWidth = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        content(foreground)
    }
}
