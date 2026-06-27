package com.example.eventapp.data.repository

import com.example.eventapp.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed class AuthResult {
    data object Success : AuthResult()
    data class Error(val message: String) : AuthResult()
}

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    val currentUser: FirebaseUser? get() = auth.currentUser
    val isLoggedIn: Boolean get() = currentUser != null

    val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun login(email: String, password: String): AuthResult = runCatching {
        auth.signInWithEmailAndPassword(email, password).await()
        AuthResult.Success
    }.getOrElse { AuthResult.Error(it.message ?: "Login failed") }

    suspend fun register(name: String, email: String, password: String): AuthResult = runCatching {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: throw Exception("User creation failed")
        val user = User(id = uid, name = name, email = email, role = "USER")
        firestore.collection("users").document(uid).set(user).await()
        AuthResult.Success
    }.getOrElse { AuthResult.Error(it.message ?: "Registration failed") }

    suspend fun forgotPassword(email: String): AuthResult = runCatching {
        auth.sendPasswordResetEmail(email).await()
        AuthResult.Success
    }.getOrElse { AuthResult.Error(it.message ?: "Failed to send reset email") }

    fun logout() = auth.signOut()

    suspend fun getCurrentUserProfile(): User? = runCatching {
        val uid = currentUser?.uid ?: return@runCatching null
        firestore.collection("users").document(uid).get().await().toObject(User::class.java)
    }.getOrNull()
}
