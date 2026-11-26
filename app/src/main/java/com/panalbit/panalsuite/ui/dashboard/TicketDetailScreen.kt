package com.panalbit.panalsuite.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.panalbit.panalsuite.model.*
import com.panalbit.panalsuite.ui.components.AppHeader
import com.panalbit.panalsuite.ui.components.PriorityChip
import com.panalbit.panalsuite.ui.components.StateChip

@Composable
fun TicketDetailScreen(
    ticketId: String,
    user: User,
    onBack: () -> Unit,
    vm: DashboardViewModel = viewModel()
) {
    val state by vm.state.collectAsState()
    val ticket = state.tickets.find { it.idRequest == ticketId }
    var commentText by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (showDeleteDialog && ticket != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar solicitud") },
            text = { Text("¿Estás seguro de que deseas eliminar el ticket ${ticket.idRequest}? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        vm.deleteTicket(ticket.idRequest)
                        onBack()
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            val canDelete = user.role == Role.ADMIN || ticket?.requester == user.name
            AppHeader(
                title = ticket?.idRequest ?: "Detalle",
                subtitle = ticket?.flowType,
                onBack = onBack,
                actionLabel = if (ticket != null && canDelete) "Eliminar" else null,
                onAction = if (ticket != null && canDelete) { { showDeleteDialog = true } } else null
            )

            if (ticket == null) {
                Text("Ticket no encontrado", modifier = Modifier.padding(16.dp))
                return@Scaffold
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Información principal
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StateChip(ticket.state)
                            PriorityChip(ticket.priority)
                        }
                        Text("Solicitante: ${ticket.requester}", style = MaterialTheme.typography.bodyMedium)
                        Text("Responsable: ${ticket.assignee ?: "Sin asignar"}", style = MaterialTheme.typography.bodyMedium)
                        Text("Ubicación: ${ticket.referenceLocation}", style = MaterialTheme.typography.bodyMedium)
                        Text("Creado: ${ticket.createdAt}", style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider()
                        Text(ticket.description, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                // Acciones de cambio de estado (Resolutor / Admin)
                if (user.role.canChangeState()) {
                    Text("Cambiar estado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TicketState.all.forEach { newState ->
                            FilterChip(
                                selected = ticket.state == newState,
                                onClick = { vm.changeState(ticket.idRequest, newState, user.name) },
                                label = { Text(newState) }
                            )
                        }
                    }
                }

                // Tomar o asignar ticket
                if (user.role.canTakeTicket() && ticket.assignee != user.name) {
                    Button(
                        onClick = { vm.assign(ticket.idRequest, user.name, user.name) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tomar este ticket")
                    }
                }

                if (user.role.canAssign()) {
                    Text("Asignar responsable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        vm.resolvers.forEach { resolver ->
                            FilterChip(
                                selected = ticket.assignee == resolver,
                                onClick = { vm.assign(ticket.idRequest, resolver, user.name) },
                                label = { Text(resolver) }
                            )
                        }
                    }
                }

                // Sección de comentarios
                Text("Comentarios (${ticket.comments.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                ticket.comments.forEach { comment ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${comment.author} • ${comment.date}", style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (user.role.canComment()) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        label = { Text("Escribe un comentario") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            vm.addComment(ticket.idRequest, commentText, user.name)
                            commentText = ""
                        },
                        enabled = commentText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enviar comentario")
                    }
                }

                // Historial de trazabilidad
                Text("Historial", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                ticket.history.forEach { event ->
                    Text(
                        "• ${event.date} - ${event.author}: ${event.description}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}