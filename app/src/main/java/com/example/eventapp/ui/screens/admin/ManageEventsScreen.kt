package com.example.eventapp.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.eventapp.data.model.Event
import com.example.eventapp.data.model.EventStatus
import com.example.eventapp.ui.viewmodel.EventViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageEventsScreen(
    onBack: () -> Unit,
    onAddEvent: () -> Unit,
    onEditEvent: (String) -> Unit,
    eventViewModel: EventViewModel = hiltViewModel()
) {
    val events by eventViewModel.allEvents.collectAsState()
    val message by eventViewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let { snackbarHostState.showSnackbar(it); eventViewModel.clearMessage() }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Manage Events") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAddEvent, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add Event") })
        }
    ) { padding ->
        if (events.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.EventNote, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No events yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onAddEvent) { Text("Create First Event") }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(padding)
            ) {
                items(events) { event ->
                    AdminEventCard(
                        event = event,
                        onEdit = { onEditEvent(event.id) },
                        onDelete = { eventViewModel.deleteEvent(event.id) },
                        onTogglePublish = {
                            if (event.isPublished) eventViewModel.unpublishEvent(event.id)
                            else eventViewModel.publishEvent(event.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AdminEventCard(event: Event, onEdit: () -> Unit, onDelete: () -> Unit, onTogglePublish: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val dateFormatter = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Event") },
            text = { Text("Permanently delete \"${event.title}\"?") },
            confirmButton = { TextButton(onClick = { onDelete(); showDeleteDialog = false }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium)
                    event.eventDate?.let {
                        Text(dateFormatter.format(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, null) }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(text = { Text("Edit") }, onClick = { showMenu = false; onEdit() }, leadingIcon = { Icon(Icons.Default.Edit, null) })
                        DropdownMenuItem(
                            text = { Text(if (event.isPublished) "Unpublish" else "Publish") },
                            onClick = { showMenu = false; onTogglePublish() },
                            leadingIcon = { Icon(if (event.isPublished) Icons.Default.VisibilityOff else Icons.Default.Publish, null) }
                        )
                        DropdownMenuItem(text = { Text("Delete", color = MaterialTheme.colorScheme.error) }, onClick = { showMenu = false; showDeleteDialog = true }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) })
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val statusColor = when (event.eventStatus) {
                    EventStatus.PUBLISHED -> MaterialTheme.colorScheme.primaryContainer
                    EventStatus.DRAFT -> MaterialTheme.colorScheme.surfaceVariant
                    EventStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
                }
                val statusTextColor = when (event.eventStatus) {
                    EventStatus.PUBLISHED -> MaterialTheme.colorScheme.onPrimaryContainer
                    EventStatus.DRAFT -> MaterialTheme.colorScheme.onSurfaceVariant
                    EventStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
                }
                Surface(color = statusColor, shape = MaterialTheme.shapes.small) {
                    Text(event.status, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = statusTextColor)
                }
                if (event.category.isNotBlank()) {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(event.category, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }

            if (!event.isPublished) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onTogglePublish, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Publish, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Publish")
                }
            }
        }
    }
}
