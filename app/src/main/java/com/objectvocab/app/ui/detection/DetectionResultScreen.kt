package com.objectvocab.app.ui.detection

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.objectvocab.app.ui.components.AppTopBar
import com.objectvocab.app.ui.components.EmptyStateView
import com.objectvocab.app.ui.theme.OnSuccessContainer
import com.objectvocab.app.ui.theme.SuccessContainer
import com.objectvocab.app.viewmodel.DetectionViewModel
import java.io.File

private data class DetectedWordRow(
    val englishName: String,
    val confidence: Float
)

@Composable
fun DetectionResultScreen(
    detectionViewModel: DetectionViewModel,
    fromHistory: Boolean = false,
    historyRecognizedWords: String = "",
    historyImageUrl: String = "",
    onNavigateBack: () -> Unit,
    onOpenVocabularyDetail: (vocabId: String, imagePath: String) -> Unit
) {
    val uiState by detectionViewModel.uiState.collectAsStateWithLifecycle()

    val wordItems: List<DetectedWordRow> = remember(fromHistory, historyRecognizedWords, uiState.detectionResult) {
        if (fromHistory) {
            historyRecognizedWords.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { DetectedWordRow(it, 0f) }
        } else {
            uiState.detectionResult?.detectedObjects.orEmpty().map {
                DetectedWordRow(it.englishName, it.confidence)
            }
        }
    }

    val resolvedImagePath = if (fromHistory) {
        historyImageUrl
    } else {
        uiState.detectionResult?.imagePath.orEmpty()
    }

    val handleBack = {
        if (!fromHistory) detectionViewModel.clearResult()
        onNavigateBack()
    }

    BackHandler(onBack = handleBack)

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Kết quả nhận diện",
                onNavigateBack = handleBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            item {
                var imageLoadFailed by remember(resolvedImagePath) { mutableStateOf(false) }
                val canLoadResolvedImage = remember(resolvedImagePath) {
                    if (resolvedImagePath.isBlank()) {
                        false
                    } else if (
                        resolvedImagePath.startsWith("http://") ||
                        resolvedImagePath.startsWith("https://") ||
                        resolvedImagePath.startsWith("content://")
                    ) {
                        true
                    } else {
                        val path = resolvedImagePath.removePrefix("file://")
                        File(path).exists()
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (!fromHistory && uiState.imageWithBoundingBoxes != null || (canLoadResolvedImage && !imageLoadFailed)) 260.dp else 140.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            !fromHistory && uiState.imageWithBoundingBoxes != null -> {
                                Image(
                                    bitmap = uiState.imageWithBoundingBoxes!!.asImageBitmap(),
                                    contentDescription = "Ảnh kết quả nhận diện",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(22.dp))
                                )
                            }
                            canLoadResolvedImage && !imageLoadFailed -> {
                                AsyncImage(
                                    model = resolvedImagePath,
                                    contentDescription = "Ảnh lịch sử nhận diện",
                                    contentScale = ContentScale.Crop,
                                    onError = { imageLoadFailed = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            uiState.isLoading -> {
                                CircularProgressIndicator()
                            }
                            else -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HideImage,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Ảnh gốc không có trên thiết bị này",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Từ vựng nhận diện được",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${wordItems.size} vật thể",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (wordItems.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.ImageSearch,
                        title = "Không tìm thấy vật thể",
                        subtitle = "Hãy thử chụp ảnh rõ nét hơn hoặc chọn góc chụp khác."
                    )
                }
            } else {
                items(wordItems) { item ->
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onOpenVocabularyDetail(
                                    item.englishName.lowercase().trim(),
                                    resolvedImagePath
                                )
                            },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.englishName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Chạm để xem nghĩa, phát âm và ví dụ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.confidence > 0f) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SuccessContainer
                                ) {
                                    Text(
                                        text = "${(item.confidence * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OnSuccessContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        if (!fromHistory) detectionViewModel.clearResult()
                        onNavigateBack()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (fromHistory) "Quay lại" else "Nhận diện ảnh khác")
                }
            }
        }
    }
}
