package com.objectvocab.app.ui.vocabulary

import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.objectvocab.app.ui.components.AppTopBar
import com.objectvocab.app.ui.theme.DifficultyEasyColor
import com.objectvocab.app.ui.theme.DifficultyHardColor
import com.objectvocab.app.ui.theme.DifficultyNormalColor
import com.objectvocab.app.viewmodel.FlashcardStudyViewModel
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.Locale

@Composable
fun FlashcardStudyScreen(
    categoryId: String,
    categoryName: String,
    sessionNumber: Int,
    sessionId: String,
    vocabIds: List<String>,
    viewModel: FlashcardStudyViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var ttsReady by remember { mutableStateOf(false) }
    var lastSpokenWord by remember { mutableStateOf("") }
    var triedGoogleTtsFallback by remember { mutableStateOf(false) }

    val textToSpeech = remember {
        var ttsInstance: TextToSpeech? = null
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = ttsInstance?.setLanguage(Locale.US)
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
        ttsInstance
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            val attrs = AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .setUsage(C.USAGE_MEDIA)
                .build()
            setAudioAttributes(attrs, true)
        }
    }

    fun playGoogleTtsUrl(word: String) {
        try {
            val encoded = URLEncoder.encode(word, "UTF-8")
            val ttsUrl = "https://translate.google.com/translate_tts?ie=UTF-8&tl=en&client=tw-ob&q=$encoded"
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.setMediaItem(MediaItem.fromUri(ttsUrl))
            exoPlayer.prepare()
            exoPlayer.play()
        } catch (e: Exception) {
            Log.e("FlashcardStudyScreen", "Google TTS fallback error", e)
            scope.launch { snackbarHostState.showSnackbar("Không thể phát âm thanh") }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Log.w("FlashcardStudyScreen", "ExoPlayer error: ${error.message}, falling back to TTS")
                val word = lastSpokenWord
                if (word.isNotBlank()) {
                    if (ttsReady) {
                        textToSpeech.speak(word, TextToSpeech.QUEUE_FLUSH, null, "fallback_tts")
                    } else if (!triedGoogleTtsFallback) {
                        triedGoogleTtsFallback = true
                        playGoogleTtsUrl(word)
                    } else {
                        scope.launch { snackbarHostState.showSnackbar("Không thể phát âm thanh") }
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            textToSpeech.stop()
            textToSpeech.shutdown()
            exoPlayer.release()
        }
    }

    LaunchedEffect(categoryId, sessionId, vocabIds) {
        viewModel.initialize(
            categoryId = categoryId,
            categoryName = categoryName,
            sessionNumber = sessionNumber,
            sessionId = sessionId,
            vocabIds = vocabIds
        )
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(uiState.shouldNavigateBack) {
        if (uiState.shouldNavigateBack) {
            onNavigateBack()
        }
    }

    fun speakCard() {
        val card = uiState.currentCard ?: return
        lastSpokenWord = card.englishName
        triedGoogleTtsFallback = false
        try {
            when {

                ttsReady -> {
                    textToSpeech.speak(card.englishName, TextToSpeech.QUEUE_FLUSH, null, "flashcard_tts")
                }
                card.audioUrl.isNotBlank() &&
                    (card.audioUrl.startsWith("http://") || card.audioUrl.startsWith("https://")) -> {
                    exoPlayer.stop()
                    exoPlayer.clearMediaItems()
                    exoPlayer.setMediaItem(MediaItem.fromUri(card.audioUrl))
                    exoPlayer.prepare()
                    exoPlayer.play()
                }
                else -> {
                    triedGoogleTtsFallback = true
                    playGoogleTtsUrl(card.englishName)
                }
            }
        } catch (e: Exception) {
            Log.e("FlashcardStudyScreen", "Audio error", e)
            triedGoogleTtsFallback = true
            playGoogleTtsUrl(card.englishName)
        }
    }

    if (uiState.showCompletionDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Hoàn thành!") },
            text = {
                Text(
                    if (uiState.isSrsReviewMode) {
                        "Bạn đã hoàn thành ôn tập ngắt quãng hôm nay!\nTổng cộng: ${uiState.flashcards.size} từ vựng đã được lên lịch ôn tiếp."
                    } else {
                        "Bạn đã hoàn thành buổi ${uiState.sessionNumber} ôn tập.\nTổng cộng: ${uiState.flashcards.size} từ vựng đã được lên lịch ôn ngắt quãng."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.finishCurrentSession() }) {
                    Text("Hoàn tất")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (uiState.isSrsReviewMode) {
                    "Ôn tập ngắt quãng"
                } else {
                    "Buổi ${uiState.sessionNumber} - ${uiState.categoryName}"
                },
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val card = uiState.currentCard ?: return@Scaffold
        val rotation by animateFloatAsState(
            targetValue = if (uiState.isFlipped) 180f else 0f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            label = "cardFlip"
        )
        val showingBack = rotation > 90f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thẻ ${uiState.currentIndex + 1}/${uiState.flashcards.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Đã đánh giá: ${uiState.completedVocabIds.size}/${uiState.flashcards.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = {
                    if (uiState.flashcards.isEmpty()) 0f
                    else (uiState.currentIndex + 1).toFloat() / uiState.flashcards.size
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(20.dp))

            ElevatedCard(
                onClick = { viewModel.toggleFlip() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 12f * density
                    },
                shape = RoundedCornerShape(28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .graphicsLayer {
                            if (showingBack) rotationY = 180f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (showingBack) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Text(
                                    text = if (showingBack) "Mặt sau • Nghĩa tiếng Việt" else "Mặt trước • Từ tiếng Anh",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (showingBack) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            if (uiState.isCurrentCardRequeued) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = DifficultyHardColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "Ôn lại",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DifficultyHardColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = if (showingBack) card.vietnameseName else card.englishName,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        if (card.pronunciation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = card.pronunciation,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (showingBack) card.englishName else "Loại từ: ${card.partOfSpeech}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val exampleText = if (showingBack) {
                            uiState.currentExample?.exampleSentenceVi.orEmpty()
                        } else {
                            uiState.currentExample?.exampleSentenceEn?.let { "Example: $it" }.orEmpty()
                        }
                        if (exampleText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = exampleText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        FilledTonalIconButton(
                            onClick = { speakCard() },
                            modifier = Modifier.size(52.dp),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Phát âm"
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Chạm vào thẻ để lật",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (uiState.isFlipped) {
                Text(
                    text = "Đánh giá mức độ ghi nhớ của bạn:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val easyHint = viewModel.previewIntervalLabel("easy")
                    val normalHint = viewModel.previewIntervalLabel("normal")
                    val hardHint = viewModel.previewIntervalLabel("hard")

                    Button(
                        onClick = { viewModel.rateDifficulty("easy") },
                        enabled = !uiState.isSavingRating,
                        colors = ButtonDefaults.buttonColors(containerColor = DifficultyEasyColor),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Dễ", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = easyHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }
                    }
                    Button(
                        onClick = { viewModel.rateDifficulty("normal") },
                        enabled = !uiState.isSavingRating,
                        colors = ButtonDefaults.buttonColors(containerColor = DifficultyNormalColor),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Thường", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = normalHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }
                    }
                    Button(
                        onClick = { viewModel.rateDifficulty("hard") },
                        enabled = !uiState.isSavingRating,
                        colors = ButtonDefaults.buttonColors(containerColor = DifficultyHardColor),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Khó", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = hardHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }
                    }
                }
            } else {
                if (!uiState.isPersonalVocabulary) {
                    FilledTonalButton(
                        onClick = { viewModel.saveCurrentVocabulary() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lưu vào từ vựng cá nhân")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.previousCard() },
                        enabled = uiState.currentIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trước")
                    }
                    Button(
                        onClick = { viewModel.nextCard() },
                        enabled = uiState.currentIndex < uiState.flashcards.lastIndex,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Tiếp")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }
}
