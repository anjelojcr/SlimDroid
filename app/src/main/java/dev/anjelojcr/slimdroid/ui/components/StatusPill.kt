package dev.anjelojcr.slimdroid.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class StatusTone {
    ACTIVE,
    INFO,
    WARNING,
    DANGER
}

@Composable
fun StatusPill(
    label: String,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val (bg, fg) = when (tone) {
        StatusTone.ACTIVE -> if (dark) {
            Color(0xFF0F3D2E) to Color(0xFF6EE7B7)
        } else {
            Color(0xFFD1FAE5) to Color(0xFF065F46)
        }
        StatusTone.INFO -> if (dark) {
            Color(0xFF10344E) to Color(0xFF7DD3FC)
        } else {
            Color(0xFFE0F2FE) to Color(0xFF075985)
        }
        StatusTone.WARNING -> if (dark) {
            Color(0xFF452E0A) to Color(0xFFFCD34D)
        } else {
            Color(0xFFFEF3C7) to Color(0xFF92400E)
        }
        StatusTone.DANGER -> if (dark) {
            Color(0xFF4C1414) to Color(0xFFFCA5A5)
        } else {
            Color(0xFFFEE2E2) to Color(0xFF991B1B)
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
