package com.example.game.events

import com.example.game.engine.EngineEffect
import com.example.game.model.TreasureKind
import kotlin.random.Random

object CommentaryManager {

    private val captureLines = listOf(
        "That was personal.",
        "Another victim returns to base.",
        "Fraole approves this betrayal.",
        "Someone's getting destroyed!",
        "Zero mercy on the neon track!"
    )

    private val homeLines = listOf(
        "Locked in! One step closer to glory.",
        "Safe and sound in the center!",
        "Clean entry — opponents are sweating."
    )

    private val threeSixesLines = listOf(
        "Too greedy! Three 6s costs your turn.",
        "Bold move. Questionable luck.",
        "The dice gods said: sit down."
    )

    private val chaosLines = listOf(
        "Pure chaos energy unleashed!",
        "Fraole's rules: expect the unexpected.",
        "Hold onto your tokens!"
    )

    private val shieldLines = listOf(
        "Denied! Energy shield held strong.",
        "Untouchable! Better luck next roll."
    )

    private val meteorLines = listOf(
        "Direct meteor hit! Straight back to base!",
        "Should've watched the sky!"
    )

    private val treasurePenaltyLines = listOf(
        "Cursed crate! Watch those coins.",
        "Bold move. Questionable treasure."
    )

    fun lineFor(effect: EngineEffect, random: Random = Random.Default): String? = when (effect) {
        is EngineEffect.TokenCaptured -> captureLines.random(random)
        is EngineEffect.TokenEnteredHome -> homeLines.random(random)
        is EngineEffect.ThreeSixesForfeit -> threeSixesLines.random(random)
        is EngineEffect.ChaosEventTriggered -> chaosLines.random(random)
        is EngineEffect.ShieldBlockedCapture -> shieldLines.random(random)
        is EngineEffect.MeteorHit -> meteorLines.random(random)
        is EngineEffect.TreasureCollected -> if (effect.kind == TreasureKind.CURSED_TRAP) {
            treasurePenaltyLines.random(random)
        } else null
        else -> null
    }
}
