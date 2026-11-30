package com.example.game.rules

import com.example.game.model.RulesConfig

class ChaosRules : ClassicRules() {
    override fun supportsUndo(config: RulesConfig): Boolean = false
}
