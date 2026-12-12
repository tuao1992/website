package com.weldrite.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.weldrite.app.ui.theme.EyebrowStyle

/** The website's small upper-case section label, e.g. "WHAT WE PROVIDE". */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, centered: Boolean = false) {
    val color = MaterialTheme.colorScheme.primary
    if (!centered) {
        Text(text.uppercase(), style = EyebrowStyle, color = color, modifier = modifier)
        return
    }
    // Centered variant mirrors the site's "━━ • WHAT WE DO • ━━" ornament.
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Ornament(reversed = false)
        Text(text.uppercase(), style = EyebrowStyle, color = color, modifier = Modifier.padding(horizontal = 10.dp))
        Ornament(reversed = true)
    }
}

@Composable
private fun Ornament(reversed: Boolean) {
    val color = MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically) {
        val line = @Composable {
            Box(Modifier.width(36.dp).height(3.dp).background(color, RoundedCornerShape(2.dp)))
        }
        val dot = @Composable { Box(Modifier.size(5.dp).background(color, CircleShape)) }
        if (reversed) { dot(); Spacer(Modifier.width(4.dp)); line() } else { line(); Spacer(Modifier.width(4.dp)); dot() }
    }
}

/** Eyebrow + headline pair used to open every content section. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    centered: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(
            Modifier.weight(1f),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            if (eyebrow != null) {
                Eyebrow(eyebrow, centered = centered)
                Spacer(Modifier.height(6.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.semantics { heading() },
            )
        }
        trailing?.invoke()
    }
}
