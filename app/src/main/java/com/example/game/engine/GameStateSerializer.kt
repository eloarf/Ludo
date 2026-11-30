package com.example.game.engine

import com.squareup.moshi.Moshi

object GameStateSerializer {
    private val moshi: Moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(GameState::class.java)

    fun toJson(state: GameState): String = adapter.toJson(state)

    fun fromJson(json: String): GameState? = runCatching {
        adapter.fromJson(json)
    }.getOrNull()
}
