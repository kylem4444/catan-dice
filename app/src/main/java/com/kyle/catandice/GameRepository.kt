package com.kyle.catandice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/** Current game and the archive of finished games. Both survive a restart. */
class GameRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val photoRoot = File(appContext.filesDir, "game-photos")

    fun loadSpeed(): SpeedSettings = SpeedSettings.decode(prefs.getString(SPEED, "").orEmpty())

    fun saveSpeed(settings: SpeedSettings) {
        prefs.edit().putString(SPEED, settings.encode()).commit()
    }

    fun loadState(): GameState = GameCodec.decode(prefs.getString(STATE, "").orEmpty())

    fun saveState(state: GameState) {
        prefs.edit().putString(STATE, GameCodec.encode(state)).commit()
    }

    fun loadArchive(): List<SavedGame> = ArchiveCodec.decode(prefs.getString(ARCHIVE, "").orEmpty())

    fun saveArchive(games: List<SavedGame>) {
        prefs.edit().putString(ARCHIVE, ArchiveCodec.encode(games)).commit()
    }

    fun photoFile(relative: String): File = File(photoRoot, relative)

    /** Copies picked pictures into app storage and returns paths relative to the photo folder. */
    fun importPhotos(gameId: Long, uris: List<Uri>): List<String> {
        if (uris.isEmpty()) return emptyList()
        val dir = File(photoRoot, gameId.toString()).apply { mkdirs() }
        val saved = ArrayList<String>()
        uris.take(MAX_GAME_PHOTOS).forEachIndexed { index, uri ->
            val relative = "$gameId/$index.jpg"
            val dest = File(dir, "$index.jpg")
            val wrote = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val original = BitmapFactory.decodeStream(input) ?: return@use false
                    val scaled = scaleDown(original, 1600)
                    FileOutputStream(dest).use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    if (scaled !== original) scaled.recycle()
                    original.recycle()
                    true
                } ?: false
            }.getOrDefault(false)
            if (wrote) saved += relative
        }
        return saved
    }

    fun deletePhotos(paths: List<String>) {
        val parents = LinkedHashSet<File>()
        for (relative in paths) {
            if (relative.contains("..") || relative.startsWith("/")) continue
            val file = File(photoRoot, relative)
            if (file.exists()) file.delete()
            file.parentFile?.let { parents += it }
        }
        parents.forEach { dir ->
            if (dir.isDirectory && dir.list().isNullOrEmpty()) dir.delete()
        }
    }

    private companion object {
        const val PREFS = "catan_game"
        const val STATE = "rolls"
        const val ARCHIVE = "archive"
        const val SPEED = "speed"
        const val MAX_GAME_PHOTOS = 8

        fun scaleDown(source: Bitmap, maxSide: Int): Bitmap {
            val longest = max(source.width, source.height)
            if (longest <= maxSide) return source
            val scale = maxSide.toFloat() / longest
            val width = (source.width * scale).toInt().coerceAtLeast(1)
            val height = (source.height * scale).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(source, width, height, true)
        }
    }
}
