package com.paladin.app.ui.components.inventory

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.paladin.app.model.Item
import com.paladin.app.model.ItemType
import com.paladin.app.ui.components.FantasyDragGrip
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.ChaunteaGreen
import com.paladin.app.ui.theme.ChaunteaGreenBright
import com.paladin.app.ui.theme.ChaunteaGreenContainer
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.SpellSlotPurple
import com.paladin.app.ui.theme.SurfaceCard
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextPrimary
import com.paladin.app.ui.theme.TextSecondary
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InventoryItemRow(
    modifier: Modifier = Modifier,
    item: Item,
    onToggleEquip: () -> Unit,
    onToggleAttune: () -> Unit,
    onUpdateQuantity: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShowDetail: () -> Unit = {},
    onImageClick: (String) -> Unit = {},
    isDragging: Boolean = false
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "arrowRotation")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (isDragging) {
                    scaleX = 1.02f
                    scaleY = 1.02f
                    shadowElevation = 12f
                    alpha = 0.96f
                }
            },
        colors = CardDefaults.cardColors(
            containerColor = when {
                isDragging -> PaladinGold.copy(alpha = 0.22f)
                item.isEquipped -> SurfaceCardHighlight
                else -> SurfaceCard
            }
        ),
        shape = RoundedCornerShape(12.dp),
        border = if (isDragging) {
            BorderStroke(2.dp, PaladinGold)
        } else if (item.isEquipped) {
            BorderStroke(1.dp, PaladinGold.copy(alpha = 0.6f))
        } else if (item.type.isConsumableOrPotion) {
            BorderStroke(1.dp, ChaunteaGreen.copy(alpha = 0.45f))
        } else {
            BorderStroke(1.dp, BorderDark.copy(alpha = 0.6f))
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(end = 12.dp, top = 6.dp, bottom = 6.dp)) {
            // ── Zeile 1: Großes Drag-Handle (links, getrennt von Card-Long-Press) + Titel & Badges + Expand-Pfeil ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Großes, klar getrenntes Drag-Handle (48dp breit) mit Reorderable-Library
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 48.dp)
                        .padding(start = 6.dp, end = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isDragging) PaladinGold.copy(alpha = 0.3f)
                            else SurfaceCardHighlight.copy(alpha = 0.35f)
                        )
                        .then(modifier),
                    contentAlignment = Alignment.Center
                ) {
                    FantasyDragGrip(
                        isDragging = isDragging,
                        size = 22.dp
                    )
                }

                // Klick-/Long-Press-Bereich nur für Titel & Expand (stört das Drag-Handle nicht!)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(
                            onClick = { isExpanded = !isExpanded },
                            onLongClick = onShowDetail
                        )
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Name & Badges (mit optionalem Thumbnail aus erstem Bild)
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    val thumbnailPath = item.imagePaths.firstOrNull()
                    if (thumbnailPath != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(thumbnailPath))
                                .crossfade(true)
                                .build(),
                            contentDescription = "${item.name} Thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.dp, PaladinGold.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .clickable { onImageClick(thumbnailPath) }
                        )
                    }

                    Text(
                        text = item.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.isEquipped) PaladinGold else TextPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    // Menge-Badge (immer sichtbar!)
                    Surface(
                        color = if (item.type.isConsumableOrPotion) ChaunteaGreenContainer else PaladinGold.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "${item.quantity}x",
                            color = if (item.type.isConsumableOrPotion) ChaunteaGreenBright else PaladinGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (item.isEquipped) {
                        Surface(
                            color = PaladinGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Angelegt",
                                color = PaladinGold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (item.isAttuned) {
                        Surface(
                            color = SpellSlotPurple.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Eingestimmt",
                                color = SpellSlotPurple,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                    // Expand/Collapse Icon
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Zuklappen" else "Aufklappen",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(arrowRotation)
                    )
                }
            }

            // ── Aufklappbarer Bereich (Typ, Gewicht, Beschreibung & Aktionen) ──
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 8.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = BorderDark.copy(alpha = 0.5f))

                    // Typ & Gewicht
                    val totalWeight = item.weightLbs * item.quantity
                    val weightStr = if (item.quantity > 1) {
                        "${"%.1f".format(totalWeight)} lbs (${item.weightLbs} lbs/Stk)"
                    } else {
                        "${item.weightLbs} lbs"
                    }

                    Text(
                        text = "${item.type.name} • $weightStr",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )

                    // Beschreibung / Notizen, falls vorhanden
                    if (item.description.isNotBlank()) {
                        Text(
                            text = item.description,
                            fontSize = 12.sp,
                            color = TextPrimary.copy(alpha = 0.9f),
                            lineHeight = 16.sp
                        )
                    }

                    // Alle angehängten Bilder im aufgeklappten Bereich
                    if (item.imagePaths.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item.imagePaths.forEachIndexed { idx, path ->
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(File(path))
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "${item.name} Bild ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (idx == 0) 1.5.dp else 1.dp,
                                            color = if (idx == 0) PaladinGold else BorderDark,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onImageClick(path) }
                                )
                            }
                        }
                    }

                    // Aktionen-Leiste: [- 1 +], Anlegen, Details, Edit, Löschen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mengen-Regler [- X +]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceCardHighlight.copy(alpha = 0.9f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = { if (item.quantity > 1) onUpdateQuantity(item.quantity - 1) },
                                enabled = item.quantity > 1,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Text(
                                    text = "-",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.quantity > 1) TextPrimary else TextSecondary.copy(alpha = 0.3f)
                                )
                            }

                            Text(
                                text = "${item.quantity}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (item.quantity > 1) PaladinGold else TextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            IconButton(
                                onClick = { onUpdateQuantity(item.quantity + 1) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Text(
                                    text = "+",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PaladinGold
                                )
                            }
                        }

                        // Rechte Aktionsbuttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Equip / Unequip button
                            if (item.type in setOf(ItemType.WEAPON, ItemType.ARMOR, ItemType.SHIELD, ItemType.MAGIC_ITEM)) {
                                OutlinedButton(
                                    onClick = onToggleEquip,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (item.isEquipped) PaladinGold else TextPrimary
                                    )
                                ) {
                                    Text(if (item.isEquipped) "Ablegen" else "Anlegen", fontSize = 11.sp)
                                }
                            }

                            // Attune / Unattune button
                            if (item.requiresAttunement) {
                                OutlinedButton(
                                    onClick = onToggleAttune,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (item.isAttuned) SpellSlotPurple else TextPrimary
                                    ),
                                    border = if (item.isAttuned) {
                                        BorderStroke(1.dp, SpellSlotPurple.copy(alpha = 0.7f))
                                    } else {
                                        ButtonDefaults.outlinedButtonBorder(enabled = true)
                                    }
                                ) {
                                    Text(if (item.isAttuned) "Lösen" else "Einstimmen", fontSize = 11.sp)
                                }
                            }

                            // Detail Info Button
                            IconButton(
                                onClick = onShowDetail,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = "Details",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            // Edit Button
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Anpassen",
                                    tint = PaladinGold.copy(alpha = 0.85f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            // Delete Button
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Löschen",
                                    tint = HealthRed.copy(alpha = 0.8f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
