package com.paladin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.paladin.app.data.online.IconifyGameIconsRepository
import com.paladin.app.model.ItemType
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun IconifyIconSearchDialog(
    initialItemName: String,
    initialItemType: ItemType,
    onDismiss: () -> Unit,
    onIconDownloaded: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val svgImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(SvgDecoder.Factory())
            }
            .build()
    }

    var query by remember {
        mutableStateOf(IconifyGameIconsRepository.suggestSearchQuery(initialItemName, initialItemType))
    }
    var icons by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var downloadingIconId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun performSearch(searchTerm: String) {
        val trimmed = searchTerm.trim()
        if (trimmed.isBlank()) return
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            IconifyGameIconsRepository.searchIcons(trimmed, limit = 36).fold(
                onSuccess = { results ->
                    icons = results
                    if (results.isEmpty()) {
                        errorMessage = "Keine Icons für \"$trimmed\" gefunden (am besten englische Begriffe wie sword, potion, shield nutzen)."
                    }
                },
                onFailure = { err ->
                    icons = emptyList()
                    errorMessage = when (err) {
                        is java.net.UnknownHostException -> "Keine Internetverbindung."
                        is java.net.SocketTimeoutException -> "Zeitüberschreitung bei Iconify."
                        else -> "Suche fehlgeschlagen: ${err.localizedMessage ?: "Unbekannter Fehler"}"
                    }
                }
            )
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        performSearch(query)
    }

    Dialog(
        onDismissRequest = { if (downloadingIconId == null) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(18.dp),
            color = DarkNavyBackground,
            border = BorderStroke(1.dp, PaladinGold.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "✨ RPG-Icon suchen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PaladinGold
                        )
                        Text(
                            text = "game-icons.net via Iconify (kostenlos & lokal gespeichert)",
                            fontSize = 10.5.sp,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = downloadingIconId == null,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen", tint = TextSecondary)
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Engl. Suchbegriff (z. B. sword, potion, ring)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { performSearch(query) }),
                    trailingIcon = {
                        IconButton(onClick = { performSearch(query) }) {
                            Icon(Icons.Default.Search, contentDescription = "Suchen", tint = PaladinGold)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PaladinGold,
                        unfocusedBorderColor = BorderDark
                    )
                )

                // Quick RPG category chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "⚔️ sword" to "sword",
                        "🛡️ shield" to "shield",
                        "🧥 armor" to "armor",
                        "🧪 potion" to "potion",
                        "💍 ring" to "ring",
                        "🌿 herb" to "herb",
                        "📜 scroll" to "scroll",
                        "🎒 backpack" to "backpack",
                        "💎 gem" to "gem"
                    ).forEach { (label, term) ->
                        FilterChip(
                            selected = query.equals(term, ignoreCase = true),
                            onClick = {
                                query = term
                                performSearch(term)
                            },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PaladinGold,
                                selectedLabelColor = DarkNavyBackground,
                                containerColor = SurfaceCardHighlight,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }

                HorizontalDivider(color = BorderDark)

                // Results Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = PaladinGold, modifier = Modifier.size(32.dp))
                                Text("Suche RPG-Icons...", fontSize = 12.sp, color = TextSecondary)
                            }
                        }

                        errorMessage != null -> {
                            Text(
                                text = errorMessage ?: "",
                                fontSize = 12.sp,
                                color = HealthRed,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        icons.isEmpty() -> {
                            Text(
                                text = "Gib einen Begriff ein, um passende RPG-Icons zu finden.",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(icons, key = { it }) { iconId ->
                                    val isDownloadingThis = downloadingIconId == iconId
                                    val shortName = iconId.removePrefix("game-icons:").replace("-", " ")

                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfaceCard)
                                            .border(
                                                width = 1.dp,
                                                color = if (isDownloadingThis) PaladinGold else BorderDark,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable(enabled = downloadingIconId == null) {
                                                coroutineScope.launch {
                                                    downloadingIconId = iconId
                                                    errorMessage = null
                                                    IconifyGameIconsRepository.downloadIconAsLocalImage(context, iconId).fold(
                                                        onSuccess = { localPath ->
                                                            downloadingIconId = null
                                                            onIconDownloaded(localPath)
                                                            onDismiss()
                                                        },
                                                        onFailure = { err ->
                                                            downloadingIconId = null
                                                            errorMessage = "Download fehlgeschlagen: ${err.localizedMessage ?: "Fehler"}"
                                                        }
                                                    )
                                                }
                                            }
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(DarkNavyBackground),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isDownloadingThis) {
                                                CircularProgressIndicator(
                                                    color = PaladinGold,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            } else {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(IconifyGameIconsRepository.getSvgPreviewUrl(iconId))
                                                        .crossfade(true)
                                                        .build(),
                                                    imageLoader = svgImageLoader,
                                                    contentDescription = shortName,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(6.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = shortName,
                                            fontSize = 9.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
