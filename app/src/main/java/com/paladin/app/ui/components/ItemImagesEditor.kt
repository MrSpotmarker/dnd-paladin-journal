package com.paladin.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.paladin.app.data.ItemImageManager
import com.paladin.app.model.ItemType
import com.paladin.app.ui.theme.BorderDark
import com.paladin.app.ui.theme.DarkNavyBackground
import com.paladin.app.ui.theme.HealthRed
import com.paladin.app.ui.theme.PaladinGold
import com.paladin.app.ui.theme.SurfaceCardHighlight
import com.paladin.app.ui.theme.TextSecondary
import java.io.File

/**
 * Reusable editor for attaching, reordering, previewing, and removing multiple images on an Item.
 * Index 0 is automatically highlighted as the Thumbnail image used in the inventory list.
 */
@Composable
fun ItemImagesEditor(
    imagePaths: List<String>,
    onImagePathsChange: (List<String>) -> Unit,
    itemName: String = "",
    itemType: ItemType = ItemType.GEAR,
    onImageAddedLocally: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var fullscreenImagePath by remember { mutableStateOf<String?>(null) }
    var showIconifySearch by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = ItemImageManager.saveImageLocally(context, uri)
            if (savedPath != null) {
                onImageAddedLocally(savedPath)
                onImagePathsChange(imagePaths + savedPath)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceCardHighlight)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "🖼️ Bilder (${imagePaths.size})",
                    fontWeight = FontWeight.Bold,
                    color = PaladinGold,
                    fontSize = 13.sp
                )
                Text(
                    text = "Das erste Bild wird als Thumbnail in der Inventarliste angezeigt.",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        }

        if (imagePaths.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                imagePaths.forEachIndexed { index, path ->
                    val isThumbnail = index == 0
                    val canMoveLeft = index > 0
                    val canMoveRight = index < imagePaths.lastIndex

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.size(76.dp)) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(File(path))
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Gegenstand Bild ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        width = if (isThumbnail) 2.dp else 1.dp,
                                        color = if (isThumbnail) PaladinGold else BorderDark,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { fullscreenImagePath = path }
                            )

                            if (isThumbnail) {
                                Surface(
                                    color = PaladinGold,
                                    shape = RoundedCornerShape(topEnd = 6.dp, bottomStart = 6.dp),
                                    modifier = Modifier.align(Alignment.BottomStart)
                                ) {
                                    Text(
                                        text = "Thumbnail",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkNavyBackground,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            // Remove button
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(HealthRed)
                                    .clickable {
                                        onImagePathsChange(imagePaths.filterIndexed { i, _ -> i != index })
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Bild entfernen",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        // Reorder arrows (← / →) when more than 1 image exists
                        if (imagePaths.size > 1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (canMoveLeft) {
                                            val mutable = imagePaths.toMutableList()
                                            val item = mutable.removeAt(index)
                                            mutable.add(index - 1, item)
                                            onImagePathsChange(mutable)
                                        }
                                    },
                                    enabled = canMoveLeft,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Nach links verschieben",
                                        tint = if (canMoveLeft) PaladinGold else TextSecondary.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (canMoveRight) {
                                            val mutable = imagePaths.toMutableList()
                                            val item = mutable.removeAt(index)
                                            mutable.add(index + 1, item)
                                            onImagePathsChange(mutable)
                                        }
                                    },
                                    enabled = canMoveRight,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Nach rechts verschieben",
                                        tint = if (canMoveRight) PaladinGold else TextSecondary.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { photoPickerLauncher.launch("image/*") },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PaladinGold),
                border = BorderStroke(1.dp, PaladinGold.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (imagePaths.isEmpty()) "Galerie" else "+ Galerie",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = { showIconifySearch = true },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PaladinGold),
                border = BorderStroke(1.dp, PaladinGold.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "RPG-Icon suchen",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showIconifySearch) {
        IconifyIconSearchDialog(
            initialItemName = itemName,
            initialItemType = itemType,
            onDismiss = { showIconifySearch = false },
            onIconDownloaded = { savedPath ->
                onImageAddedLocally(savedPath)
                onImagePathsChange(imagePaths + savedPath)
            }
        )
    }

    fullscreenImagePath?.let { path ->
        FullscreenImageDialog(
            imageModel = File(path),
            contentDescription = "Gegenstand Bild",
            onDismiss = { fullscreenImagePath = null }
        )
    }
}
