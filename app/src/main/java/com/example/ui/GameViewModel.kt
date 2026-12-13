package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.model.AchievementSpec
import com.example.model.CarSpec
import com.example.model.DailyClaimResult
import com.example.model.LeaderboardEntry
import com.example.model.NeonUnderglowPreset
import com.example.model.PlayerProfile
import com.example.model.RaceRun
import com.example.model.UiState
import com.example.model.UpgradeStat
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(
    private val repository: GameRepository,
    private val currentUserId: String,
    private val initialDisplayName: String?
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastDailyClaim = MutableStateFlow<DailyClaimResult?>(null)
    val lastDailyClaim: StateFlow<DailyClaimResult?> = _lastDailyClaim.asStateFlow()

    val profileState: StateFlow<UiState<PlayerProfile?>> = repository.observeProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val recentRunsState: StateFlow<UiState<List<RaceRun>>> = repository.observeRecentRuns(currentUserId)
        .map<List<RaceRun>, UiState<List<RaceRun>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing recent runs", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load runs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing leaderboard", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load leaderboard"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        ensureProfile()
    }

    fun ensureProfile() {
        viewModelScope.launch {
            repository.ensureProfileInitialized(currentUserId, initialDisplayName)
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage
                }
        }
    }

    fun unlockOrSelectCar(car: CarSpec, profile: PlayerProfile) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (profile.unlockedCarIds.contains(car.id)) {
                repository.selectCar(currentUserId, car.id)
            } else {
                repository.unlockAndSelectCar(currentUserId, car)
            }
            result.onFailure { e ->
                _actionMessage.value = e.localizedMessage
            }
            _isBusy.value = false
        }
    }

    fun unlockOrSelectNeon(neon: NeonUnderglowPreset) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.unlockOrSelectNeon(currentUserId, neon)
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage
                }
            _isBusy.value = false
        }
    }

    fun upgradeStat(stat: UpgradeStat) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.upgradeStat(currentUserId, stat)
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage
                }
            _isBusy.value = false
        }
    }

    fun grantAdCoins(amount: Long) {
        viewModelScope.launch {
            repository.grantRewardedCoins(currentUserId, amount)
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage
                }
        }
    }

    suspend fun recordCompletedRun(
        score: Long,
        coinsEarned: Long,
        nearMisses: Long,
        maxCombo: Long,
        distanceKm: Double,
        carId: String
    ): Result<Boolean> {
        return repository.recordCompletedRun(
            userId = currentUserId,
            score = score,
            coinsEarned = coinsEarned,
            nearMisses = nearMisses,
            maxCombo = maxCombo,
            distanceKm = distanceKm,
            carId = carId
        )
    }

    fun updateDriverName(name: String, onDone: () -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateDriverName(currentUserId, name)
                .onSuccess { onDone() }
                .onFailure { e -> _actionMessage.value = e.localizedMessage }
            _isBusy.value = false
        }
    }

    fun claimDailyLoginBonus() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimDailyLoginBonus(currentUserId)
                .onSuccess { result ->
                    _lastDailyClaim.value = result
                }
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage
                }
            _isBusy.value = false
        }
    }

    fun claimAchievementReward(achievement: AchievementSpec, onSuccessMessage: ((Long) -> Unit)? = null) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimAchievementReward(currentUserId, achievement)
                .onSuccess { coins ->
                    onSuccessMessage?.invoke(coins)
                }
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage
                }
            _isBusy.value = false
        }
    }

    fun equipDriverBadge(badgeId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.equipDriverBadge(currentUserId, badgeId)
                .onFailure { e ->
                    _actionMessage.value = e.localizedMessage
                }
            _isBusy.value = false
        }
    }

    fun clearDailyClaimBanner() {
        _lastDailyClaim.value = null
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    private companion object {
        const val TAG = "GameViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
