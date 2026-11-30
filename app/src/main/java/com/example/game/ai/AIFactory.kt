package com.example.game.ai

import com.example.game.model.AIDifficulty

object AIFactory {
    fun forDifficulty(difficulty: AIDifficulty): AIPlayer = when (difficulty) {
        AIDifficulty.EASY -> EasyAI()
        AIDifficulty.MEDIUM -> MediumAI()
        AIDifficulty.HARD -> HardAI()
    }
}
