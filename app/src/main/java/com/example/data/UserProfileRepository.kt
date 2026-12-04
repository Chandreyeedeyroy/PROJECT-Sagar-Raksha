package com.example.data

import com.example.model.EmergencyContact
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class UserProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOrUpdateUserProfile(
        fullName: String,
        mobileNumber: String,
        emergencyContacts: List<EmergencyContact>,
        homeLabel: String,
        homeLat: Double,
        homeLon: Double,
        languageCode: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val cleanName = fullName.trim().take(80)
            val cleanPhone = mobileNumber.trim().take(20)
            val cleanContacts = emergencyContacts
                .map {
                    EmergencyContact(
                        name = it.name.trim().take(80),
                        phone = it.phone.trim().take(20),
                    )
                }
                .filter { it.name.isNotBlank() && it.phone.length >= 7 }
                .take(10)

            require(cleanName.length >= 2) { "Full name must be at least 2 characters." }
            require(cleanPhone.length >= 8) { "Mobile number must be at least 8 digits." }
            require(cleanContacts.isNotEmpty()) { "At least one emergency contact is required." }

            val cleanHomeLabel = homeLabel.trim().ifBlank { "My Safe Home" }.take(120)
            val docRef = db.collection("users").document(activeUid)
            val existing = runCatching { docRef.get().await() }.getOrNull()

            val contactsPayload = cleanContacts.map {
                mapOf("name" to it.name, "phone" to it.phone)
            }

            if (existing != null && existing.exists()) {
                docRef.update(
                    mapOf(
                        "fullName" to cleanName,
                        "mobileNumber" to cleanPhone,
                        "emergencyContacts" to contactsPayload,
                        "homeLabel" to cleanHomeLabel,
                        "homeLat" to homeLat.coerceIn(-90.0, 90.0),
                        "homeLon" to homeLon.coerceIn(-180.0, 180.0),
                        "languageCode" to languageCode,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to activeUid,
                        "fullName" to cleanName,
                        "mobileNumber" to cleanPhone,
                        "emergencyContacts" to contactsPayload,
                        "homeLabel" to cleanHomeLabel,
                        "homeLat" to homeLat.coerceIn(-90.0, 90.0),
                        "homeLon" to homeLon.coerceIn(-180.0, 180.0),
                        "languageCode" to languageCode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
