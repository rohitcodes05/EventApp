package com.example.eventapp.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

enum class UserRole { ADMIN, USER }

data class User(
    @DocumentId val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = UserRole.USER.name,
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Date? = null
) {
    val userRole: UserRole get() = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.USER)
    val isAdmin: Boolean get() = userRole == UserRole.ADMIN
}

enum class EventStatus { DRAFT, PUBLISHED, CANCELLED }

data class Event(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val category: String = "",
    val status: String = EventStatus.DRAFT.name,
    val imageUrl: String = "",
    val createdBy: String = "",
    val maxAttendees: Int = 0,
    val eventDate: Date? = null,
    @ServerTimestamp val createdAt: Date? = null
) {
    val eventStatus: EventStatus get() = runCatching { EventStatus.valueOf(status) }.getOrDefault(EventStatus.DRAFT)
    val isPublished: Boolean get() = eventStatus == EventStatus.PUBLISHED
}
