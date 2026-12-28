package com.paladin.app.data.online

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.caverock.androidsvg.SVG
import com.paladin.app.model.ItemType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

@Serializable
private data class IconifySearchResponse(
    val icons: List<String> = emptyList(),
    val total: Int = 0
)

/**
 * Client for the free, public Iconify API (https://api.iconify.design) using the
 * "game-icons" collection (4,000+ CC BY 3.0 fantasy & RPG icons, no API key required).
 */
object IconifyGameIconsRepository {

    private const val BASE_URL = "https://api.iconify.design"
    private const val PREFIX = "game-icons"
    private const val ITEM_IMAGES_DIR = "item_images"
    private const val ICON_HEX_COLOR_ENCODED = "%23D4AF37" // PaladinGold
    private const val BACKGROUND_COLOR_INT = 0xFF101522.toInt() // DarkNavyBackground
    private const val RENDER_SIZE_PX = 512
    private const val RENDER_PADDING_PX = 56f

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val germanToEnglishKeywords: List<Pair<String, String>> = listOf(
        "langschwert" to "broadsword",
        "kurzschwert" to "gladius",
        "zweihänder" to "greatsword",
        "schwert" to "sword",
        "dolch" to "dagger",
        "streitaxt" to "battle axe",
        "axt" to "axe",
        "kriegshammer" to "warhammer",
        "hammer" to "hammer",
        "streitkolben" to "mace",
        "flegel" to "flail",
        "speer" to "spear",
        "lanze" to "lance",
        "hellebarde" to "halberd",
        "bogen" to "bow",
        "armbrust" to "crossbow",
        "pfeil" to "arrow",
        "bolzen" to "arrow",
        "schild" to "shield",
        "plattenrüstung" to "breastplate",
        "plattenpanzer" to "breastplate",
        "kettenhemd" to "chain mail",
        "rüstung" to "armor",
        "panzer" to "armor",
        "helm" to "helmet",
        "heiltrank" to "health potion",
        "zaubertrank" to "potion",
        "trank" to "potion",
        "elixier" to "potion",
        "kraut" to "herb",
        "pflanze" to "herb",
        "blume" to "flower",
        "ring" to "ring",
        "amulett" to "amulet",
        "kette" to "necklace",
        "umhang" to "cloak",
        "mantel" to "cloak",
        "stiefel" to "boots",
        "handschuhe" to "gauntlet",
        "gürtel" to "belt",
        "schriftrolle" to "scroll",
        "rolle" to "scroll",
        "zauberstab" to "wand",
        "stab" to "staff",
        "fackel" to "torch",
        "laterne" to "lantern",
        "seil" to "rope",
        "rucksack" to "backpack",
        "beutel" to "pouch",
        "buch" to "book",
        "schlüssel" to "key",
        "edelstein" to "gem",
        "juwel" to "gem",
        "kristall" to "crystal",
        "krone" to "crown",
        "kompass" to "compass",
        "zelt" to "tent",
        "ration" to "meat",
        "proviant" to "bread"
    )

    private val stopWords = setOf(
        "of", "the", "and", "or", "a", "an", "in", "on", "to", "for", "with", "from",
        "der", "die", "das", "des", "dem", "den", "ein", "eine", "und", "oder", "mit", "von", "zu",
        "plus", "greater", "superior", "supreme", "minor", "major", "common", "uncommon", "rare"
    )

    /**
     * Builds the direct SVG preview URL for Coil (with PaladinGold tint).
     */
    fun getSvgPreviewUrl(iconId: String): String {
        val iconName = iconId.removePrefix("$PREFIX:")
        return "$BASE_URL/$PREFIX/$iconName.svg?color=$ICON_HEX_COLOR_ENCODED"
    }

    /**
     * Derives a clean English search query for Iconify game-icons from an item's name and type.
     */
    fun suggestSearchQuery(itemName: String, itemType: ItemType): String {
        val normalized = itemName.lowercase().trim()
        if (normalized.isNotBlank()) {
            // 1. Check German keyword mappings
            for ((de, en) in germanToEnglishKeywords) {
                if (normalized.contains(de)) return en
            }

            // 2. Extract meaningful English words (strip punctuation, numbers, +1, etc.)
            val words = normalized
                .replace(Regex("[^a-z\\s]"), " ")
                .split(Regex("\\s+"))
                .filter { it.length >= 3 && it !in stopWords }

            if (words.isNotEmpty()) {
                return words.take(2).joinToString(" ")
            }
        }
        return defaultQueryForType(itemType)
    }

    fun defaultQueryForType(itemType: ItemType): String = when (itemType) {
        ItemType.WEAPON -> "sword"
        ItemType.ARMOR -> "armor"
        ItemType.SHIELD -> "shield"
        ItemType.MAGIC_ITEM -> "ring"
        ItemType.POTION -> "potion"
        ItemType.CONSUMABLE -> "herb"
        ItemType.GEAR -> "backpack"
    }

    /**
     * Searches Iconify's "game-icons" collection for matching icon IDs (e.g. "game-icons:broadsword").
     */
    suspend fun searchIcons(query: String, limit: Int = 24): Result<List<String>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext Result.success(emptyList())

        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "$BASE_URL/search?query=$encoded&prefix=$PREFIX&limit=${limit.coerceIn(1, 64)}"
            val body = executeGet(url)
            val parsed = json.decodeFromString<IconifySearchResponse>(body)
            Result.success(parsed.icons)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Downloads an Iconify game-icon SVG, renders it onto a 512x512 dark-navy Paladin tile,
     * and saves it locally in filesDir/item_images/ as a JPEG.
     */
    suspend fun downloadIconAsLocalImage(context: Context, iconId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val iconName = iconId.removePrefix("$PREFIX:").trim()
            if (iconName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Ungültige Icon-ID"))
            }

            val svgUrl = "$BASE_URL/$PREFIX/$iconName.svg?color=$ICON_HEX_COLOR_ENCODED"
            val svgXml = executeGet(svgUrl)
            val svg = SVG.getFromString(svgXml)

            val bitmap = createBitmap(RENDER_SIZE_PX, RENDER_SIZE_PX)
            val canvas = Canvas(bitmap)
            canvas.drawColor(BACKGROUND_COLOR_INT)

            val innerSize = RENDER_SIZE_PX - 2f * RENDER_PADDING_PX
            svg.setDocumentWidth(innerSize)
            svg.setDocumentHeight(innerSize)

            canvas.withTranslation(RENDER_PADDING_PX, RENDER_PADDING_PX) {
                svg.renderToCanvas(this, RectF(0f, 0f, innerSize, innerSize))
            }

            val dir = File(context.filesDir, ITEM_IMAGES_DIR).apply { if (!exists()) mkdirs() }
            val safeName = iconName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
            val fileName = "iconify_${safeName}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val destFile = File(dir, fileName)

            FileOutputStream(destFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            bitmap.recycle()

            if (destFile.exists() && destFile.length() > 0) {
                Result.success(destFile.absolutePath)
            } else {
                Result.failure(IllegalStateException("Icon konnte nicht lokal gespeichert werden"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Finds the single best matching game-icon for an item (e.g. during Open5e online import)
     * and downloads it locally. Returns null silently if no match or offline.
     */
    suspend fun findAndDownloadBestIcon(
        context: Context,
        itemName: String,
        itemType: ItemType
    ): String? {
        val primaryQuery = suggestSearchQuery(itemName, itemType)
        val primaryMatches = searchIcons(primaryQuery, limit = 5).getOrDefault(emptyList())

        val chosenIcon = primaryMatches.firstOrNull() ?: run {
            val fallbackQuery = defaultQueryForType(itemType)
            if (fallbackQuery != primaryQuery) {
                searchIcons(fallbackQuery, limit = 3).getOrDefault(emptyList()).firstOrNull()
            } else {
                null
            }
        } ?: return null

        return downloadIconAsLocalImage(context, chosenIcon).getOrNull()
    }

    private fun executeGet(urlString: String): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "*/*")
            setRequestProperty("User-Agent", "PaladinApp-Android/1.0")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Iconify HTTP $code")
            }
            return BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
