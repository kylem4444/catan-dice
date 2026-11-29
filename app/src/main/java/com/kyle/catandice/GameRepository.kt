package com.kyle.catandice

import android.content.Context

/** Current game and the archive of finished games. Both survive a restart. */
class GameRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadState(): GameState = GameCodec.decode(prefs.getString(STATE, "").orEmpty())

    fun saveState(state: GameState) {
        prefs.edit().putString(STATE, GameCodec.encode(state)).commit()
    }

    fun loadArchive(): List<SavedGame> = ArchiveCodec.decode(prefs.getString(ARCHIVE, "").orEmpty())

    fun saveArchive(games: List<SavedGame>) {
        prefs.edit().putString(ARCHIVE, ArchiveCodec.encode(games)).commit()
    }

    private companion object {
        const val PREFS = "catan_game"
        const val STATE = "rolls"
        const val ARCHIVE = "archive"
    }
}
