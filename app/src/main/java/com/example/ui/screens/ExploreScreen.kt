package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveSession
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.PremiumBadgeChip
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleBorder

@Composable
fun ExploreScreen(
    myProfile: UserProfile?,
    activeUsers: List<UserProfile>,
    activeLivesState: UiState<List<LiveSession>>,
    onOpenLive: (LiveSession) -> Unit,
    onToggleFollow: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }
    val categories = listOf("Semua", "Obrolan", "Musik", "Gaming", "Edukasi", "Lifestyle")

    val lives = (activeLivesState as? UiState.Success)?.data ?: emptyList()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 168.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(
                    text = "EXPLORE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari host, @username, ID LSC-, atau judul live...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari", tint = MutedSilver) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonPrimary,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedContainerColor = GraphiteCard,
                        unfocusedContainerColor = GraphiteCard
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonPrimary,
                            selectedLabelColor = PureWhite,
                            containerColor = GraphiteCard,
                            labelColor = MutedSilver
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = SubtleBorder
                        )
                    )
                }
            }
        }

        // Creator / Host Directory
        val filteredHosts = activeUsers.filter { user ->
            user.uid != myProfile?.uid && (
                query.isBlank() ||
                    user.displayName.contains(query, ignoreCase = true) ||
                    user.username.contains(query, ignoreCase = true) ||
                    user.uniqueId.contains(query, ignoreCase = true)
                )
        }.sortedByDescending { it.followersCount }.take(12)

        if (filteredHosts.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text(
                        text = "Host & Kreator Populer",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredHosts, key = { it.uid }) { host ->
                            val isFollowing = myProfile?.followingIds?.contains(host.uid) == true
                            Card(
                                modifier = Modifier
                                    .width(164.dp)
                                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = GraphiteCard)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    UserAvatar(
                                        photoUrlOrBase64 = host.photoUrl,
                                        contentDescription = host.displayName,
                                        size = 54.dp,
                                        premiumActive = host.premiumActive,
                                        accentKey = host.profileAccent
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = host.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${host.username}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (host.premiumActive) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        PremiumBadgeChip(host.customBadge.ifBlank { "VIP" })
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${host.followersCount} Pengikut",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MutedSilver
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (isFollowing) {
                                        OutlinedButton(
                                            onClick = { onToggleFollow(host.uid) },
                                            modifier = Modifier.fillMaxWidth().height(38.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Text("Mengikuti", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onToggleFollow(host.uid) },
                                            modifier = Modifier.fillMaxWidth().height(38.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = PureWhite),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Text("Ikuti", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Filtered Active Live Streams
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "Siaran Live Berlangsung",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        val matchingLives = lives.filter { s ->
            (!s.privateSession || s.hostId == myProfile?.uid || myProfile?.followingIds?.contains(s.hostId) == true) &&
                (selectedCategory == "Semua" || s.category.equals(selectedCategory, ignoreCase = true)) &&
                (query.isBlank() ||
                    s.title.contains(query, ignoreCase = true) ||
                    s.hostName.contains(query, ignoreCase = true) ||
                    s.hostUsername.contains(query, ignoreCase = true) ||
                    s.hostUniqueId.contains(query, ignoreCase = true))
        }

        if (matchingLives.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Tidak ada siaran yang cocok dengan pencarian atau kategori ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            }
        } else {
            items(matchingLives, key = { it.id }) { session ->
                LiveSessionCard(session = session, onClick = { onOpenLive(session) })
            }
        }
    }
}
