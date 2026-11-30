package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SavedNumber
import com.example.data.SimType
import com.example.data.TelecomOffer
import com.example.data.TelecomOperator
import com.example.data.TelecomRepository
import com.example.data.TelecomTransaction
import com.example.data.TxType
import com.example.data.WalletProfile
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class TelecomViewModel(
    private val repository: TelecomRepository,
    private val currentUserId: String,
    displayName: String,
    email: String?
) : ViewModel() {

    val walletState: StateFlow<UiState<WalletProfile?>> = repository.observeWallet(currentUserId)
        .map<WalletProfile?, UiState<WalletProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing wallet", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load wallet"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<TelecomTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<TelecomTransaction>, UiState<List<TelecomTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing transactions", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load transactions"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val savedNumbersState: StateFlow<UiState<List<SavedNumber>>> =
        repository.observeSavedNumbers(currentUserId)
            .map<List<SavedNumber>, UiState<List<SavedNumber>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved numbers", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load saved numbers"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _latestReceipt = MutableStateFlow<TelecomTransaction?>(null)
    val latestReceipt: StateFlow<TelecomTransaction?> = _latestReceipt.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureWalletInitialized(currentUserId, displayName, email)
                .onFailure { err ->
                    Log.w(TAG, "Wallet initialization warning: ${err.message}")
                }
        }
    }

    fun submitRecharge(
        phoneNumber: String,
        operator: TelecomOperator,
        simType: SimType,
        amount: Double,
        saveToFavorites: Boolean,
        nickname: String,
        isBn: Boolean
    ) {
        val cleanPhone = phoneNumber.filter { it.isDigit() }
        val strings = AppStrings(isBn)
        if (cleanPhone.length != 11 || !cleanPhone.startsWith("01")) {
            _actionError.value = strings.invalidPhone
            return
        }
        if (amount < 10.0 || amount > 50000.0) {
            _actionError.value = strings.invalidAmount
            return
        }
        val currentBalance = (walletState.value as? UiState.Success)?.data?.balance ?: 0.0
        if (currentBalance < amount) {
            _actionError.value = strings.insufficientBalance
            return
        }
        val cashback = ((amount * 0.02) * 100.0).toLong() / 100.0
        val title = if (isBn) {
            "${operator.titleBn} রিচার্জ (${simType.titleBn})"
        } else {
            "${operator.titleEn} Recharge (${simType.titleEn})"
        }

        viewModelScope.launch {
            _isProcessing.value = true
            _actionError.value = null
            val result = repository.performTelecomPurchase(
                userId = currentUserId,
                txType = TxType.RECHARGE,
                operator = operator,
                phoneNumber = cleanPhone,
                simType = simType,
                title = title,
                amount = amount,
                cashback = cashback
            )
            result.onSuccess { tx ->
                if (saveToFavorites && nickname.isNotBlank()) {
                    repository.saveFavoriteNumber(currentUserId, nickname, cleanPhone, operator)
                }
                _latestReceipt.value = tx
            }.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Recharge failed"
            }
            _isProcessing.value = false
        }
    }

    fun buyDriveOffer(
        offer: TelecomOffer,
        phoneNumber: String,
        simType: SimType,
        isBn: Boolean
    ) {
        val cleanPhone = phoneNumber.filter { it.isDigit() }
        val strings = AppStrings(isBn)
        if (cleanPhone.length != 11 || !cleanPhone.startsWith("01")) {
            _actionError.value = strings.invalidPhone
            return
        }
        val amount = offer.offerPrice.toDouble()
        val currentBalance = (walletState.value as? UiState.Success)?.data?.balance ?: 0.0
        if (currentBalance < amount) {
            _actionError.value = strings.insufficientBalance
            return
        }

        viewModelScope.launch {
            _isProcessing.value = true
            _actionError.value = null
            val result = repository.performTelecomPurchase(
                userId = currentUserId,
                txType = TxType.DRIVE_PACK,
                operator = offer.operator,
                phoneNumber = cleanPhone,
                simType = simType,
                title = if (isBn) offer.titleBn else offer.titleEn,
                amount = amount,
                cashback = offer.cashback.toDouble()
            )
            result.onSuccess { tx ->
                _latestReceipt.value = tx
            }.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Offer purchase failed"
            }
            _isProcessing.value = false
        }
    }

    fun addMoney(amount: Double, sourceName: String, isBn: Boolean) {
        val strings = AppStrings(isBn)
        if (amount < 10.0 || amount > 50000.0) {
            _actionError.value = strings.invalidAmount
            return
        }
        viewModelScope.launch {
            _isProcessing.value = true
            _actionError.value = null
            repository.addMoney(currentUserId, amount, sourceName)
                .onSuccess { tx ->
                    _latestReceipt.value = tx
                }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Add money failed"
                }
            _isProcessing.value = false
        }
    }

    fun saveNumber(label: String, phoneNumber: String, operator: TelecomOperator, isBn: Boolean) {
        val cleanPhone = phoneNumber.filter { it.isDigit() }
        val strings = AppStrings(isBn)
        if (cleanPhone.length != 11 || !cleanPhone.startsWith("01")) {
            _actionError.value = strings.invalidPhone
            return
        }
        if (label.isBlank()) {
            _actionError.value = if (isBn) "নাম লিখুন" else "Enter a nickname"
            return
        }
        viewModelScope.launch {
            repository.saveFavoriteNumber(currentUserId, label, cleanPhone, operator)
                .onSuccess {
                    _snackbarMessage.value = if (isBn) "নম্বর সেভ হয়েছে" else "Number saved"
                }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Could not save number"
                }
        }
    }

    fun deleteSavedNumber(numberId: String, isBn: Boolean) {
        viewModelScope.launch {
            repository.deleteSavedNumber(currentUserId, numberId)
                .onSuccess {
                    _snackbarMessage.value = if (isBn) "নম্বর মুছে ফেলা হয়েছে" else "Number deleted"
                }
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Could not delete number"
                }
        }
    }

    fun toggleLanguage(currentIsBn: Boolean) {
        val nextLang = if (currentIsBn) "en" else "bn"
        viewModelScope.launch {
            repository.updateLanguage(currentUserId, nextLang)
        }
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun clearReceipt() {
        _latestReceipt.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showReceipt(tx: TelecomTransaction) {
        _latestReceipt.value = tx
    }

    private companion object {
        const val TAG = "TelecomVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
