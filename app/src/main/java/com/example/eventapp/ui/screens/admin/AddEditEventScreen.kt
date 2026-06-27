package com.example.eventapp.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.eventapp.data.model.Event
import com.example.eventapp.ui.viewmodel.EventViewModel
import java.util.*
import java.text.SimpleDateFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEventScreen(
    eventId: String? = null,
    onBack: () -> Unit,
    eventViewModel: EventViewModel = hiltViewModel()
) {
    val isEditing = eventId != null
    val allEvents by eventViewModel.allEvents.collectAsState()
    val existingEvent = remember(eventId, allEvents) { allEvents.find { it.id == eventId } }
    val message by eventViewModel.message.collectAsState()
    val isLoading by eventViewModel.isLoading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var maxAttendees by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf("") }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<Date?>(existingEvent?.eventDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    val timePickerState = rememberTimePickerState()

    LaunchedEffect(existingEvent) {
        existingEvent?.let {
            title = it.title
            description = it.description
            location = it.location
            maxAttendees = if (it.maxAttendees > 0) it.maxAttendees.toString() else ""
            val knownCategories = listOf("Music", "Tech", "Food", "Sports", "Arts", "Business")
            if (it.category.isNotBlank() && it.category !in knownCategories) {
                selectedCategory = "Other"
                customCategory = it.category
            } else {
                selectedCategory = it.category
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        val calendar = Calendar.getInstance()
                        calendar.timeInMillis = it
                        val existing = selectedDate?.let { d ->
                            Calendar.getInstance().apply { time = d }
                        }
                        calendar.set(Calendar.HOUR_OF_DAY, existing?.get(Calendar.HOUR_OF_DAY) ?: 0)
                        calendar.set(Calendar.MINUTE, existing?.get(Calendar.MINUTE) ?: 0)
                        selectedDate = calendar.time
                    }
                    showDatePicker = false
                    showTimePicker = true
                }) { Text("Next") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val calendar = Calendar.getInstance()
                    selectedDate?.let { calendar.time = it }
                    calendar.set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                    calendar.set(Calendar.MINUTE, timePickerState.minute)
                    selectedDate = calendar.time
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            title = { Text("Select Time") },
            text = { TimePicker(state = timePickerState) }
        )
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            eventViewModel.clearMessage()
            if (it.contains("successfully") || it.contains("updated")) onBack()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Event" else "Add Event") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } },
                actions = {
                    TextButton(
                        onClick = {
                            val event = (existingEvent ?: Event()).copy(
                                title = title.trim(),
                                description = description.trim(),
                                location = location.trim(),
                                category = if (selectedCategory == "Other") customCategory.trim() else selectedCategory,
                                maxAttendees = maxAttendees.toIntOrNull() ?: 0,
                                eventDate = selectedDate ?: Date()
                            )
                            if (isEditing) eventViewModel.updateEvent(event)
                            else eventViewModel.addEvent(event)
                        },
                        enabled = !isLoading && title.isNotBlank()
                    ) {
                        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        else Text(if (isEditing) "Update" else "Save")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title, onValueChange = { title = it },
                label = { Text("Event Title *") },
                leadingIcon = { Icon(Icons.Default.Title, null) },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )

            OutlinedTextField(
                value = description, onValueChange = { description = it },
                label = { Text("Description") },
                leadingIcon = { Icon(Icons.Default.Description, null) },
                modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 5
            )

            OutlinedTextField(
                value = location, onValueChange = { location = it },
                label = { Text("Location") },
                leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )

            // Category dropdown
            ExposedDropdownMenuBox(
                expanded = categoryMenuExpanded,
                onExpandedChange = { categoryMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    leadingIcon = { Icon(Icons.Default.Category, null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = categoryMenuExpanded, onDismissRequest = { categoryMenuExpanded = false }) {
                    eventViewModel.categories.drop(1).forEach { category ->
                        DropdownMenuItem(text = { Text(category) }, onClick = { selectedCategory = category; categoryMenuExpanded = false })
                    }
                }
            }

            if (selectedCategory == "Other") {
                OutlinedTextField(
                    value = customCategory,
                    onValueChange = { customCategory = it },
                    label = { Text("Enter custom category") },
                    leadingIcon = { Icon(Icons.Default.Edit, null) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
            }
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarToday, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (selectedDate != null)
                        java.text.SimpleDateFormat("EEE, d MMM yyyy • h:mm a", Locale.getDefault()).format(selectedDate!!)
                    else "Select Event Date & Time"
                )
            }

            OutlinedTextField(
                value = maxAttendees, onValueChange = { maxAttendees = it.filter { c -> c.isDigit() } },
                label = { Text("Max Attendees (0 = unlimited)") },
                leadingIcon = { Icon(Icons.Default.Group, null) },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )

            if (isEditing) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(modifier = Modifier.padding(12.dp)) {
                        Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("To publish or unpublish this event, go back and use the menu on the event card.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
