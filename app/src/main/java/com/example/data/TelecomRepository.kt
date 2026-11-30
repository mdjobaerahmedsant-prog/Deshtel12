package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class TelecomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeWallet(userId: String): Flow<WalletProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        WalletProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<TelecomTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TelecomTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedNumbers(userId: String): Flow<List<SavedNumber>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/saved_numbers"
        emitAll(
            db.collection("users").document(userId).collection("saved_numbers")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedNumber::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureWalletInitialized(
        userId: String,
        displayName: String,
        email: String?
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(userId)
            val snapshot = userRef.get().await()
            if (!snapshot.exists()) {
                val cleanName = displayName.trim().take(80).ifBlank { "DeshTel User" }
                val cleanEmail = email?.trim()?.take(120)?.takeIf { it.isNotBlank() }
                val payload = mapOf(
                    "userId" to userId,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "balance" to 1500.0,
                    "totalCashback" to 0.0,
                    "language" to "bn",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                userRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun performTelecomPurchase(
        userId: String,
        txType: TxType,
        operator: TelecomOperator,
        phoneNumber: String,
        simType: SimType,
        title: String,
        amount: Double,
        cashback: Double
    ): Result<TelecomTransaction> {
        val userRef = db.collection("users").document(userId)
        val trxRef = userRef.collection("transactions").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanPhone = phoneNumber.filter { it.isDigit() }
            require(cleanPhone.length == 11 && cleanPhone.startsWith("01")) {
                "Invalid Bangladesh mobile number"
            }
            require(amount in 10.0..50000.0) { "Amount must be between 10 and 50000" }
            require(cashback in 0.0..10000.0) { "Invalid cashback" }
            val cleanTitle = title.trim().take(120).ifBlank { txType.titleEn }

            val userSnap = userRef.get().await()
            val currentBalance = userSnap.getDouble("balance")
                ?: (userSnap.getLong("balance")?.toDouble() ?: 0.0)
            val currentCashback = userSnap.getDouble("totalCashback")
                ?: (userSnap.getLong("totalCashback")?.toDouble() ?: 0.0)

            require(currentBalance >= amount) { "Insufficient wallet balance" }

            val updatedBalance = ((currentBalance - amount + cashback) * 100.0).toLong() / 100.0
            val updatedTotalCashback = ((currentCashback + cashback) * 100.0).toLong() / 100.0
            val trxId = generateTrxId()

            val trxPayload = mapOf(
                "userId" to userId,
                "type" to txType.name,
                "operator" to operator.name,
                "phoneNumber" to cleanPhone,
                "simType" to simType.name,
                "title" to cleanTitle,
                "amount" to amount,
                "cashback" to cashback,
                "trxId" to trxId,
                "status" to "SUCCESS",
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.update(
                    userRef,
                    mapOf(
                        "balance" to updatedBalance,
                        "totalCashback" to updatedTotalCashback,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(trxRef, trxPayload)
            }.await()

            Result.success(
                TelecomTransaction(
                    id = trxRef.id,
                    userId = userId,
                    type = txType.name,
                    operator = operator.name,
                    phoneNumber = cleanPhone,
                    simType = simType.name,
                    title = cleanTitle,
                    amount = amount,
                    cashback = cashback,
                    trxId = trxId,
                    status = "SUCCESS",
                    createdAt = com.google.firebase.Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, trxRef.path)
            Result.failure(e)
        }
    }

    suspend fun addMoney(
        userId: String,
        amount: Double,
        sourceTitle: String
    ): Result<TelecomTransaction> {
        val userRef = db.collection("users").document(userId)
        val trxRef = userRef.collection("transactions").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(amount in 10.0..50000.0) { "Amount must be between 10 and 50000" }
            val cleanTitle = sourceTitle.trim().take(120).ifBlank { "Wallet Top-up" }

            val userSnap = userRef.get().await()
            val currentBalance = userSnap.getDouble("balance")
                ?: (userSnap.getLong("balance")?.toDouble() ?: 0.0)
            val currentCashback = userSnap.getDouble("totalCashback")
                ?: (userSnap.getLong("totalCashback")?.toDouble() ?: 0.0)

            val newBalance = ((currentBalance + amount) * 100.0).toLong() / 100.0
            require(newBalance <= 1_000_000.0) { "Wallet limit exceeded" }
            val trxId = generateTrxId()

            val trxPayload = mapOf(
                "userId" to userId,
                "type" to TxType.ADD_MONEY.name,
                "operator" to TelecomOperator.WALLET.name,
                "phoneNumber" to "",
                "simType" to SimType.WALLET.name,
                "title" to cleanTitle,
                "amount" to amount,
                "cashback" to 0.0,
                "trxId" to trxId,
                "status" to "SUCCESS",
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.update(
                    userRef,
                    mapOf(
                        "balance" to newBalance,
                        "totalCashback" to currentCashback,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(trxRef, trxPayload)
            }.await()

            Result.success(
                TelecomTransaction(
                    id = trxRef.id,
                    userId = userId,
                    type = TxType.ADD_MONEY.name,
                    operator = TelecomOperator.WALLET.name,
                    phoneNumber = "",
                    simType = SimType.WALLET.name,
                    title = cleanTitle,
                    amount = amount,
                    cashback = 0.0,
                    trxId = trxId,
                    status = "SUCCESS",
                    createdAt = com.google.firebase.Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, trxRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveFavoriteNumber(
        userId: String,
        label: String,
        phoneNumber: String,
        operator: TelecomOperator
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("saved_numbers").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanLabel = label.trim().take(40)
            val cleanPhone = phoneNumber.filter { it.isDigit() }
            require(cleanLabel.isNotBlank()) { "Label must not be blank" }
            require(cleanPhone.length in 11..15) { "Phone number must be 11-15 digits" }
            require(operator != TelecomOperator.WALLET) { "Invalid mobile operator" }

            val payload = mapOf(
                "userId" to userId,
                "label" to cleanLabel,
                "phoneNumber" to cleanPhone,
                "operator" to operator.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedNumber(userId: String, numberId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("saved_numbers").document(numberId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(numberId.isNotBlank()) { "Number ID must not be blank" }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(userId: String, languageCode: String): Result<Unit> {
        val userRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(languageCode == "bn" || languageCode == "en") { "Unsupported language" }
            userRef.update(
                mapOf(
                    "language" to languageCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    private fun generateTrxId(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..8).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "DT$suffix"
    }
}
