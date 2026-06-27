package com.example.eventapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventapp.data.model.Event
import com.example.eventapp.data.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EventViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {

    val allEvents: StateFlow<List<Event>> = MutableStateFlow<List<Event>>(emptyList()).also { flow ->
        viewModelScope.launch { eventRepository.allEventsFlow.collect { flow.value = it } }
    }.asStateFlow()

    val myEvents: StateFlow<List<Event>> = MutableStateFlow<List<Event>>(emptyList()).also { flow ->
        viewModelScope.launch { eventRepository.myEventsFlow.collect { flow.value = it } }
    }.asStateFlow()

    val publishedEvents: StateFlow<List<Event>> = MutableStateFlow<List<Event>>(emptyList()).also { flow ->
        viewModelScope.launch { eventRepository.publishedEventsFlow.collect { flow.value = it } }
    }.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Event>>(emptyList())
    val searchResults: StateFlow<List<Event>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val categories = listOf("All", "Music", "Tech", "Food", "Sports", "Arts", "Business", "Other")

    fun addEvent(event: Event) = viewModelScope.launch {
        _isLoading.value = true
        val success = eventRepository.addEvent(event)
        _message.value = if (success) "Event added successfully" else "Failed to add event"
        _isLoading.value = false
    }

    fun updateEvent(event: Event) = viewModelScope.launch {
        _isLoading.value = true
        val success = eventRepository.updateEvent(event)
        _message.value = if (success) "Event updated" else "Failed to update event"
        _isLoading.value = false
    }

    fun deleteEvent(eventId: String) = viewModelScope.launch {
        val success = eventRepository.deleteEvent(eventId)
        _message.value = if (success) "Event deleted" else "Failed to delete event"
    }

    fun publishEvent(eventId: String) = viewModelScope.launch {
        val success = eventRepository.publishEvent(eventId)
        _message.value = if (success) "Event published" else "Failed to publish"
    }

    fun unpublishEvent(eventId: String) = viewModelScope.launch {
        val success = eventRepository.unpublishEvent(eventId)
        _message.value = if (success) "Event unpublished" else "Failed to unpublish"
    }

    fun searchEvents(query: String) = viewModelScope.launch {
        if (query.isBlank()) { _searchResults.value = emptyList(); return@launch }
        _searchResults.value = eventRepository.searchEvents(query)
    }

    fun filterByCategory(category: String) = viewModelScope.launch {
        _selectedCategory.value = category
        if (category == "All") { _searchResults.value = emptyList(); return@launch }
        _searchResults.value = eventRepository.filterEventsByCategory(category)
    }

    fun clearMessage() { _message.value = null }
}
