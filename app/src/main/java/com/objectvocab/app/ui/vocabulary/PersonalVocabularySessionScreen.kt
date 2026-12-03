package com.objectvocab.app.ui.vocabulary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.objectvocab.app.data.model.FlashcardSession
import com.objectvocab.app.ui.components.AppTopBar
import com.objectvocab.app.ui.components.EmptyStateView
import com.objectvocab.app.viewmodel.FlashcardViewModel
import kotlinx.coroutines.launch

@Composable
fun PersonalVocabularySessionScreen(
    viewModel: FlashcardViewModel,
    onNavigateBack: () -> Unit,
    onStartStudy: (sessionId: String, sessionNumber: Int, vocabIds: List<String>) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var completedSessionToRetry by remember { mutableStateOf<FlashcardSession?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadPersonalVocabularySessions(forceRefresh = true)
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    completedSessionToRetry?.let { session ->
        AlertDialog(
            onDismissRequest = { completedSessionToRetry = null },
            title = { Text("Buổi học này đã hoàn thành") },
            text = { Text("Bạn có muốn học lại buổi ${session.sessionNumber} không?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        completedSessionToRetry = null
                        scope.launch {
                            val newSessionId = viewModel.createRetryPersonalSession(session.sessionId)
                            onStartStudy(newSessionId, session.sessionNumber, session.vocabIds)
                        }
                    }
                ) {
                    Text("Đồng ý")
                }
            },
            dismissButton = {
                TextButton(onClick = { completedSessionToRetry = null }) {
                    Text("Hủy")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Từ vựng cá nhân",
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Kho từ vựng của bạn",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "Tổng số từ: ${uiState.personalTotalWords} từ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondary
                    ) {
                        Text(
                            text = "${uiState.personalSessions.size} buổi",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                uiState.isLoadingPersonalSessions -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.personalSessions.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.Default.Bookmarks,
                        title = "Chưa có từ vựng cá nhân",
                        subtitle = "Hãy nhận diện vật thể hoặc lưu từ trong Flashcard để bắt đầu ôn tập."
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.personalSessions,
                            key = { it.sessionId }
                        ) { session ->
                            FlashcardSessionCard(
                                session = session,
                                onClick = {
                                    scope.launch {
                                        val (latestId, isCompleted) = viewModel.resolveLatestPersonalSession(session)
                                        if (isCompleted) {
                                            completedSessionToRetry = session
                                        } else {
                                            onStartStudy(latestId, session.sessionNumber, session.vocabIds)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
