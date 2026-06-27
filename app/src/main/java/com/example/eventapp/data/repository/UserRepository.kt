package com.example.eventapp.data.repository

import com.example.eventapp.data.model.User
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(private val firestore: FirebaseFirestore) {

    private val usersCollection = firestore.collection("users")

    val usersFlow: Flow<List<User>> = callbackFlow {
        val listener = usersCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val users = snapshot?.documents?.mapNotNull { it.toObject(User::class.java) } ?: emptyList()
                trySend(users)
            }
        awaitClose { listener.remove() }
    }

    suspend fun getUserById(uid: String): User? = runCatching {
        usersCollection.document(uid).get().await().toObject(User::class.java)
    }.getOrNull()

    suspend fun searchUsers(query: String): List<User> = runCatching {
        usersCollection.get().await()
            .documents.mapNotNull { it.toObject(User::class.java) }
            .filter { it.name.contains(query, ignoreCase = true) || it.email.contains(query, ignoreCase = true) }
    }.getOrDefault(emptyList())

    suspend fun updateUserRole(uid: String, role: String): Boolean = runCatching {
        usersCollection.document(uid).update("role", role).await()
        true
    }.getOrDefault(false)

    suspend fun deleteUser(uid: String): Boolean = runCatching {
        usersCollection.document(uid).delete().await()
        true
    }.getOrDefault(false)
}
