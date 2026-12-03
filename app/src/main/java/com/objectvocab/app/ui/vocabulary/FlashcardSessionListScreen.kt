package com.objectvocab.app.ui.vocabulary

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.objectvocab.app.data.model.FlashcardSession
import com.objectvocab.app.ui.components.AppTopBar
import com.objectvocab.app.ui.components.EmptyStateView
import com.objectvocab.app.ui.theme.InfoContainer
import com.objectvocab.app.ui.theme.OnInfoContainer
import com.objectvocab.app.ui.theme.OnSuccessContainer
import com.objectvocab.app.ui.theme.SuccessContainer
import com.objectvocab.app.viewmodel.FlashcardViewModel

@Composable
fun FlashcardSessionListScreen(
    categoryId: String,
    categoryName: String,
    totalWords: Int,
    viewModel: FlashcardViewModel,
    onNavigateBack: () -> Unit,
    onStartStudy: (sessionId: String, sessionNumber: Int, vocabIds: List<String>) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var completedSessionToRetry by remember { mutableStateOf<FlashcardSession?>(null) }

    LaunchedEffect(categoryId) {
        viewModel.loadSessionsByCategory(categoryId, forceRefresh = false)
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
                        val retryId = "${session.sessionId}-retry-${System.currentTimeMillis()}"
                        viewModel.clearSessionsCache(categoryId)
                        completedSessionToRetry = null
                        onStartStudy(retryId, session.sessionNumber, session.vocabIds)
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
                title = categoryName,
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
                    containerColor = MaterialTheme.colorScheme.primaryContainer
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
                            text = "Tổng số từ vựng",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "$totalWords từ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "${uiState.sessions.size} buổi ôn",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                uiState.isLoadingSessions -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.sessions.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = "Chưa có buổi ôn nào",
                        subtitle = "Chủ đề này hiện chưa có từ vựng để ôn tập."
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.sessions,
                            key = { it.sessionId }
                        ) { session ->
                            FlashcardSessionCard(
                                session = session,
                                onClick = {
                                    if (session.status == "completed") {
                                        completedSessionToRetry = session
                                    } else {
                                        onStartStudy(session.sessionId, session.sessionNumber, session.vocabIds)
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

@Composable
fun FlashcardSessionCard(
    session: FlashcardSession,
    onClick: () -> Unit
) {
    val (statusLabel, badgeBg, badgeFg) = when (session.status) {
        "completed" -> Triple("Hoàn thành", SuccessContainer, OnSuccessContainer)
        "in_progress" -> Triple("Đang học", InfoContainer, OnInfoContainer)
        else -> Triple(
            "Chưa học",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    val progress = (session.progressPercentage / 100f).coerceIn(0f, 1f)

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Buổi ${session.sessionNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${session.learnedCount}/${session.wordCount} từ đã ôn (${session.progressPercentage}%)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}
