package com.example.eventapp.data.repository

import com.example.eventapp.data.model.Event
import com.example.eventapp.data.model.EventStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val eventsCollection = firestore.collection("events")

    // All events (for admin)
    val allEventsFlow: Flow<List<Event>> = callbackFlow {
        val listener = eventsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val events = snapshot?.documents?.mapNotNull { it.toObject(Event::class.java) } ?: emptyList()
                trySend(events)
            }
        awaitClose { listener.remove() }
    }

    // Only published events (for home screen)
    val publishedEventsFlow: Flow<List<Event>> = callbackFlow {
        val listener = eventsCollection
            .whereEqualTo("status", EventStatus.PUBLISHED.name)
            .orderBy("eventDate", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val events = snapshot?.documents?.mapNotNull { it.toObject(Event::class.java) } ?: emptyList()
                trySend(events)
            }
        awaitClose { listener.remove() }
    }

    // Only events created by the currently logged-in user (My Events)
    val myEventsFlow: Flow<List<Event>> = callbackFlow {
        val uid = auth.currentUser?.uid
        val listener = if (uid != null) {
            eventsCollection
                .whereEqualTo("createdBy", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) { close(error); return@addSnapshotListener }
                    val events = snapshot?.documents?.mapNotNull { it.toObject(Event::class.java) }
                        ?.sortedByDescending { it.eventDate } ?: emptyList()
                    trySend(events)
                }
        } else {
            trySend(emptyList())
            null
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addEvent(event: Event): Boolean = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching false
        val ref = eventsCollection.document()
        eventsCollection.document(ref.id).set(event.copy(id = ref.id, createdBy = uid)).await()
        true
    }.getOrDefault(false)

    suspend fun updateEvent(event: Event): Boolean = runCatching {
        eventsCollection.document(event.id).set(event).await()
        true
    }.getOrDefault(false)

    suspend fun deleteEvent(eventId: String): Boolean = runCatching {
        eventsCollection.document(eventId).delete().await()
        true
    }.getOrDefault(false)

    suspend fun publishEvent(eventId: String): Boolean = runCatching {
        eventsCollection.document(eventId).update("status", EventStatus.PUBLISHED.name).await()
        true
    }.getOrDefault(false)

    suspend fun unpublishEvent(eventId: String): Boolean = runCatching {
        eventsCollection.document(eventId).update("status", EventStatus.DRAFT.name).await()
        true
    }.getOrDefault(false)

    suspend fun searchEvents(query: String): List<Event> = runCatching {
        eventsCollection.whereEqualTo("status", EventStatus.PUBLISHED.name).get().await()
            .documents.mapNotNull { it.toObject(Event::class.java) }
            .filter { it.title.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true) || it.location.contains(query, ignoreCase = true) }
    }.getOrDefault(emptyList())

    suspend fun filterEventsByCategory(category: String): List<Event> = runCatching {
        eventsCollection
            .whereEqualTo("status", EventStatus.PUBLISHED.name)
            .whereEqualTo("category", category)
            .get().await()
            .documents.mapNotNull { it.toObject(Event::class.java) }
    }.getOrDefault(emptyList())
}
