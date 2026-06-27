package com.example.eventapp.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.eventapp.data.model.Event
import com.example.eventapp.ui.viewmodel.AuthViewModel
import com.example.eventapp.ui.viewmodel.EventViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToManageUsers: () -> Unit,
    onNavigateToManageEvents: () -> Unit,
    onNavigateToAddEvent: () -> Unit,
    authViewModel: AuthViewModel,
    eventViewModel: EventViewModel = hiltViewModel(),
    onNavigateToEditEvent: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedTab by remember { mutableStateOf(0) }
    var selectedStatus by remember { mutableStateOf("All") }
    val statusFilters = listOf("All", "Upcoming", "Today", "Live", "Yesterday", "Past")
    val myEvents by eventViewModel.myEvents.collectAsState()
    val publishedEvents by eventViewModel.publishedEvents.collectAsState()
    val currentUserProfile by authViewModel.currentUserProfile.collectAsState()
    val currentUserId = currentUserProfile?.id ?: ""
    val message by eventViewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var eventToDelete by remember { mutableStateOf<Event?>(null) }

    LaunchedEffect(message) {
        message?.let { snackbarHostState.showSnackbar(it); eventViewModel.clearMessage() }
    }

    eventToDelete?.let { ev ->
        AlertDialog(
            onDismissRequest = { eventToDelete = null },
            title = { Text("Delete Event") },
            text = { Text("Are you sure you want to delete \"${ev.title}\"?") },
            confirmButton = {
                TextButton(onClick = { eventViewModel.deleteEvent(ev.id); eventToDelete = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { eventToDelete = null }) { Text("Cancel") } }
        )
    }

    val myOwnEvents = myEvents.filter { it.createdBy == currentUserId }.filter { event ->
        val matchesSearch = searchQuery.isBlank() ||
                event.title.contains(searchQuery, ignoreCase = true) ||
                event.category.contains(searchQuery, ignoreCase = true) ||
                event.location.contains(searchQuery, ignoreCase = true)

        val matchesCategory = selectedCategory == "All" || event.category == selectedCategory
        val matchesStatus = selectedStatus == "All" || getEventBadges(event).contains(selectedStatus)
        matchesSearch && matchesCategory && matchesStatus
    }
    val adminAnnouncements = publishedEvents.filter { it.createdBy != currentUserId }.filter { event ->
        val matchesSearch = searchQuery.isBlank() ||
                event.title.contains(searchQuery, ignoreCase = true) ||
                event.category.contains(searchQuery, ignoreCase = true) ||
                event.location.contains(searchQuery, ignoreCase = true)

        val matchesCategory = selectedCategory == "All" || event.category == selectedCategory
        val matchesStatus = selectedStatus == "All" || getEventBadges(event).contains(selectedStatus)
        matchesSearch && matchesCategory && matchesStatus
    }
    val isSearching = searchQuery.isNotBlank()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Events") },
                actions = {
                    if (currentUserProfile?.isAdmin == true) {
                        IconButton(onClick = onNavigateToManageUsers) { Icon(Icons.Default.People, "Manage Users") }
                        IconButton(onClick = onNavigateToManageEvents) { Icon(Icons.Default.EventNote, "Manage Events") }
                    }
                    IconButton(onClick = onNavigateToSettings) { Icon(Icons.Default.Settings, "Settings") }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToAddEvent,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Add Event") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search events...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, null)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true, shape = MaterialTheme.shapes.extraLarge
            )

            // Category filter chips
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                eventViewModel.categories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) }
                    )
                }
            }



            Spacer(modifier = Modifier.height(4.dp))
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("My Events") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Announcements") })
            }
            // Status filter chips
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                statusFilters.forEach { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text(status) }
                    )
                }
            }

            if (myOwnEvents.isEmpty() && adminAnnouncements.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.EventBusy, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(if (isSearching) "No events found" else "No events yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                val currentList = if (selectedTab == 0) myOwnEvents else adminAnnouncements
                if (currentList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No events found", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(currentList) { event ->
                            EventCard(
                                event = event,
                                canDelete = selectedTab == 0 || currentUserProfile?.isAdmin == true,
                                canEdit = selectedTab == 0,
                                onDelete = { eventToDelete = event },
                                onEdit = { onNavigateToEditEvent(event.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventCard(event: Event, canDelete: Boolean, canEdit: Boolean, onDelete: () -> Unit, onEdit: () -> Unit) {
    val dateFormatter = remember { SimpleDateFormat("EEE, d MMM yyyy • h:mm a", Locale.getDefault()) }

    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val badges = remember(event) { getEventBadges(event) }
                    if (badges.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            badges.forEach { badge ->
                                Surface(
                                    color = when (badge) {
                                        "Live" -> MaterialTheme.colorScheme.error
                                        "Today" -> MaterialTheme.colorScheme.tertiaryContainer
                                        "Tomorrow", "Upcoming" -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        badge,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when (badge) {
                                            "Live" -> MaterialTheme.colorScheme.onError
                                            "Today" -> MaterialTheme.colorScheme.onTertiaryContainer
                                            "Tomorrow", "Upcoming" -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (event.category.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        SuggestionChip(onClick = {}, label = { Text(event.category, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row {
                    if (canEdit) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            event.createdAt?.let {
                Text(
                    "Posted on: ${SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(it)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (event.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                var expanded by remember { mutableStateOf(false) }
                Text(
                    event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    modifier = Modifier.clickable { expanded = !expanded }
                )
                if (!expanded && event.description.length > 100) {
                    Text(
                        "Read more",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { expanded = true }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (event.location.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(event.location, style = MaterialTheme.typography.bodySmall)
                }
            }
            event.eventDate?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(dateFormatter.format(it), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (event.maxAttendees > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Group, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Max ${event.maxAttendees} attendees", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
fun getEventBadges(event: Event): List<String> {
    if (event.eventDate == null) return listOf("All")
    val eventCal = Calendar.getInstance().apply { time = event.eventDate }
    val todayCal = Calendar.getInstance()
    val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isToday = eventCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            eventCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
    val isTomorrow = eventCal.get(Calendar.YEAR) == tomorrowCal.get(Calendar.YEAR) &&
            eventCal.get(Calendar.DAY_OF_YEAR) == tomorrowCal.get(Calendar.DAY_OF_YEAR)
    val isYesterday = eventCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
            eventCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)
    val isLive = isToday && System.currentTimeMillis() >= event.eventDate.time

    val badges = mutableListOf<String>()
    when {
        isTomorrow -> badges.add("Upcoming")
        isYesterday -> badges.add("Yesterday")
        isToday -> badges.add("Today")
        event.eventDate.after(Date()) -> badges.add("Upcoming")
        else -> badges.add("Past")
    }
    if (isLive) badges.add("Live")
    return badges
}
