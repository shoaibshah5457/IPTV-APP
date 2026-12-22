package com.example.data.support

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val COLLECTION_SUPPORT_TICKETS = "supportTickets"

class SupportRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google first.")
        }
        return uid
    }

    fun observeMyTickets(expectedUid: String): Flow<List<SupportTicket>> = flow {
        if (expectedUid.isBlank() || auth.currentUser?.uid != expectedUid) {
            emit(emptyList())
            return@flow
        }
        val path = COLLECTION_SUPPORT_TICKETS
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", expectedUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllTicketsForAdmin(): Flow<List<SupportTicket>> = flow {
        val currentUser = auth.currentUser
        if (!currentUser.isVerifiedDeveloperAdmin()) {
            emit(emptyList())
            return@flow
        }
        val adminUid = currentUser!!.uid
        val path = COLLECTION_SUPPORT_TICKETS
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == adminUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitTicket(
        category: SupportCategory,
        message: String,
        sharePlaylistDiagnostics: Boolean,
        playlistType: String?,
        diagnosticLink: String?,
        deviceSummary: String?,
        appVersion: String
    ): Result<Unit> {
        var docPath = COLLECTION_SUPPORT_TICKETS
        return try {
            val uid = requireUserId()
            val trimmedMessage = message.trim()
            require(trimmedMessage.length in 3..1500) {
                "Please enter between 3 and 1500 characters."
            }

            val currentUser = auth.currentUser
            val docRef = db.collection(COLLECTION_SUPPORT_TICKETS).document()
            docPath = docRef.path

            val safeLink = if (sharePlaylistDiagnostics) {
                diagnosticLink?.trim()?.take(500)?.takeIf { it.isNotBlank() }
            } else {
                null
            }

            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "userEmail" to currentUser?.email?.trim()?.take(120)?.takeIf { it.isNotBlank() },
                "displayName" to currentUser?.displayName?.trim()?.take(80)?.takeIf { it.isNotBlank() },
                "category" to category.name,
                "message" to trimmedMessage,
                "sharePlaylistDiagnostics" to sharePlaylistDiagnostics,
                "playlistType" to playlistType?.trim()?.take(32)?.takeIf { it.isNotBlank() },
                "diagnosticLink" to safeLink,
                "deviceSummary" to deviceSummary?.trim()?.take(240)?.takeIf { it.isNotBlank() },
                "appVersion" to appVersion.trim().ifBlank { "1.0" }.take(32),
                "status" to TicketStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTicketAsAdmin(
        ticketId: String,
        status: TicketStatus,
        adminNote: String
    ): Result<Unit> {
        var docPath = "$COLLECTION_SUPPORT_TICKETS/$ticketId"
        return try {
            val user = auth.currentUser
            if (!user.isVerifiedDeveloperAdmin()) {
                throw SecurityException("Only the developer admin can update ticket status.")
            }
            require(ticketId.isNotBlank()) { "Ticket ID cannot be blank." }
            val safeNote = adminNote.trim().take(500)
            val docRef = db.collection(COLLECTION_SUPPORT_TICKETS).document(ticketId)
            docPath = docRef.path

            val updates = mapOf<String, Any>(
                "status" to status.name,
                "adminNote" to safeNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTicket(ticketId: String): Result<Unit> {
        var docPath = "$COLLECTION_SUPPORT_TICKETS/$ticketId"
        return try {
            requireUserId()
            require(ticketId.isNotBlank()) { "Ticket ID cannot be blank." }
            val docRef = db.collection(COLLECTION_SUPPORT_TICKETS).document(ticketId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
