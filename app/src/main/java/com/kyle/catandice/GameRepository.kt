package com.kyle.catandice

import android.content.Context

/** Current-game history. Survives process death and relaunch; cleared on a new game. */
class GameRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<DieRoll> = GameCodec.decode(prefs.getString(KEY, "").orEmpty())

    fun save(rolls: List<DieRoll>) {
        prefs.edit().putString(KEY, GameCodec.encode(rolls)).commit()
    }

    private companion object {
        const val PREFS = "catan_game"
        const val KEY = "rolls"
    }
}
