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
import com.example.eventapp.data.model.User
import com.example.eventapp.data.model.UserRole
import com.example.eventapp.ui.viewmodel.UserViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageUsersScreen(onBack: () -> Unit, userViewModel: UserViewModel = hiltViewModel()) {
    val users by userViewModel.users.collectAsState()
    val searchResults by userViewModel.searchResults.collectAsState()
    val message by userViewModel.message.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let { snackbarHostState.showSnackbar(it); userViewModel.clearMessage() }
    }

    val displayUsers = if (searchQuery.isNotBlank()) searchResults else users

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Manage Users") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it; userViewModel.searchUsers(it) },
                placeholder = { Text("Search users by name or email...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) IconButton(onClick = { searchQuery = ""; userViewModel.searchUsers("") }) { Icon(Icons.Default.Close, null) }
                },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                singleLine = true, shape = MaterialTheme.shapes.extraLarge
            )

            Text("${displayUsers.size} users", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))

            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(displayUsers) { user -> UserListItem(user = user, viewModel = userViewModel) }
            }
        }
    }
}

@Composable
fun UserListItem(user: User, viewModel: UserViewModel) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Remove User") },
            text = { Text("Remove ${user.name} from the app? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteUser(user.id); showDeleteDialog = false }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(user.name.ifBlank { "Unnamed User" }) },
            supportingContent = { Text(user.email) },
            leadingContent = {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = user.name.firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = if (user.isAdmin) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                        Text(user.role, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) { Icon(Icons.Default.MoreVert, null) }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            if (!user.isAdmin) {
                                DropdownMenuItem(text = { Text("Make Admin") }, onClick = { viewModel.updateRole(user.id, UserRole.ADMIN.name); showMenu = false }, leadingIcon = { Icon(Icons.Default.AdminPanelSettings, null) })
                            } else {
                                DropdownMenuItem(text = { Text("Make User") }, onClick = { viewModel.updateRole(user.id, UserRole.USER.name); showMenu = false }, leadingIcon = { Icon(Icons.Default.Person, null) })
                            }
                            DropdownMenuItem(text = { Text("Remove", color = MaterialTheme.colorScheme.error) }, onClick = { showMenu = false; showDeleteDialog = true }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) })
                        }
                    }
                }
            }
        )
    }
}
