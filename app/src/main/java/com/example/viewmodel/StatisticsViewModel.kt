package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.AchievementRecordEntity
import com.example.data.database.MatchHistoryEntity
import com.example.data.database.ModeStatsEntity
import com.example.data.database.PlayerProfileEntity
import com.example.data.repository.GameRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class StatisticsViewModel(
    gameRepository: GameRepository
) : ViewModel() {

    val profile: StateFlow<PlayerProfileEntity> = gameRepository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val matchHistory: StateFlow<List<MatchHistoryEntity>> = gameRepository.matchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val modeStats: StateFlow<List<ModeStatsEntity>> = gameRepository.modeStatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unlockedAchievements: StateFlow<List<AchievementRecordEntity>> = gameRepository.unlockedAchievementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    class Factory(private val gameRepository: GameRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatisticsViewModel(gameRepository) as T
        }
    }
}
