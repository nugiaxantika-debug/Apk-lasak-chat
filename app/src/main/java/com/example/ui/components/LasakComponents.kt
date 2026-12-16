package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.util.ImageUtils
import com.example.ui.theme.AmberPremium
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldFree
import com.example.ui.theme.GoldPremium
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatRupiah(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale("in", "ID"))
    return "Rp ${nf.format(amount)}"
}

fun formatTimeShort(epochMs: Long): String {
    if (epochMs <= 0L) return "-"
    val fmt = SimpleDateFormat("dd MMM HH:mm", Locale("in", "ID"))
    return fmt.format(Date(epochMs))
}

@Composable
fun UserAvatar(
    photoUrlOrBase64: String,
    contentDescription: String,
    size: Dp = 44.dp,
    premiumActive: Boolean = false,
    accentKey: String = "CRIMSON"
) {
    val decoded = remember(photoUrlOrBase64) {
        if (photoUrlOrBase64.startsWith("data:image")) {
            ImageUtils.decodeBase64ToImageBitmap(photoUrlOrBase64)
        } else null
    }
    val ringColor = when {
        premiumActive && accentKey == "GOLD" -> GoldPremium
        premiumActive -> CrimsonPrimary
        else -> Color.White.copy(alpha = 0.2f)
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(ElevatedSlate)
            .border(if (premiumActive) 2.dp else 1.dp, ringColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            decoded != null -> {
                Image(
                    bitmap = decoded,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            photoUrlOrBase64.startsWith("http") -> {
                AsyncImage(
                    model = photoUrlOrBase64,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = contentDescription,
                    tint = PureWhite.copy(alpha = 0.7f),
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}

@Composable
fun Base64OrPlaceholderImage(
    base64Data: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val decoded = remember(base64Data) { ImageUtils.decodeBase64ToImageBitmap(base64Data) }
    if (decoded != null) {
        Image(
            bitmap = decoded,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier.background(ElevatedSlate),
            contentAlignment = Alignment.Center
        ) {
            Text("Gambar belum tersedia", style = MaterialTheme.typography.bodyMedium, color = PureWhite.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun LiveModeBadge(
    mode: String,
    lockPrice: Long = 0L
) {
    val isLock = mode == "LOCK"
    Surface(
        color = if (isLock) AmberPremium else EmeraldFree,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLock) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(12.dp))
                Text(
                    text = if (lockPrice > 0L) "LOCK • ${formatRupiah(lockPrice)}" else "LOCK",
                    style = MaterialTheme.typography.labelMedium,
                    color = ObsidianBlack,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "FREE",
                    style = MaterialTheme.typography.labelMedium,
                    color = ObsidianBlack,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun LiveStatusPill(viewerCount: Long) {
    Surface(
        color = CrimsonPrimary,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.RadioButtonChecked,
                contentDescription = "Sedang Live",
                tint = PureWhite,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "LIVE • $viewerCount",
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PremiumBadgeChip(label: String = "PREMIUM") {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(GoldPremium, CrimsonPrimary)
                )
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = "Badge Premium",
                tint = PureWhite,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label.ifBlank { "PREMIUM" },
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
