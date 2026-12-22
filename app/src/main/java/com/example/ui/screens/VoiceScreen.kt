package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.GenerationUiState
import com.example.ui.components.NovaLogoMark
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaBrandGradient
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaError
import com.example.ui.theme.NovaIndigo
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.NovaPurpleLight
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaVoidBlack
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VoiceScreen(
    isListening: Boolean,
    isSpeaking: Boolean,
    rmsLevel: Float,
    partialTranscript: String,
    replyText: String,
    voiceError: String?,
    generationState: GenerationUiState,
    languageTag: String,
    onToggleLanguage: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val isThinking = generationState is GenerationUiState.Loading ||
        generationState is GenerationUiState.SearchingWeb

    val statusText = when {
        isListening -> if (languageTag == "bn-BD") "শুনছি… কথা বলুন" else "Listening… Speak now"
        isThinking -> if (languageTag == "bn-BD") "ভাবছি…" else "Thinking…"
        isSpeaking -> if (languageTag == "bn-BD") "NOVA বলছে…" else "NOVA is speaking…"
        else -> if (languageTag == "bn-BD") "কথা বলতে অর্ব-এ ট্যাপ করুন" else "Tap the orb to talk"
    }

    val transition = rememberInfiniteTransition(label = "voice_orb")
    val spinAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spin",
    )
    val breath by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath",
    )
    val reactiveScale by animateFloatAsState(
        targetValue = when {
            isListening -> 1f + rmsLevel * 0.28f
            isSpeaking -> 1.08f * breath
            isThinking -> 0.98f * breath
            else -> 1f
        },
        label = "reactive_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0619), NovaVoidBlack, Color(0xFF040818)),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NovaLogoMark(size = 28.dp)
                    Text(
                        text = "NOVA LIVE",
                        style = MaterialTheme.typography.titleMedium.copy(
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = NovaTextPrimary,
                    )
                }

                Surface(
                    modifier = Modifier
                        .clickable(onClick = onToggleLanguage)
                        .testTag("voice_language_toggle"),
                    shape = RoundedCornerShape(99.dp),
                    color = NovaSurfaceElevated,
                    border = BorderStroke(1.dp, NovaPurple.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = if (languageTag == "bn-BD") "বাংলা" else "English",
                        style = MaterialTheme.typography.labelLarge,
                        color = NovaPurpleLight,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
                color = if (isListening) NovaCyan else if (isSpeaking) NovaPurpleLight else NovaTextSecondary,
            )

            // Reactive Cosmic Orb
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable {
                        when {
                            isSpeaking -> onStopSpeaking()
                            isListening -> onStopListening()
                            else -> onStartListening()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(290.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.27f * reactiveScale

                    // Outer ambient nebula halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NovaPurple.copy(alpha = 0.35f),
                                NovaBlue.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = baseR * 2.15f,
                        ),
                        radius = baseR * 2.15f,
                        center = center,
                    )

                    // Orbiting energy rings
                    val rad = Math.toRadians(spinAngle.toDouble())
                    val offset1 = Offset(
                        x = center.x + (cos(rad) * 14f).toFloat(),
                        y = center.y + (sin(rad) * 14f).toFloat(),
                    )
                    val offset2 = Offset(
                        x = center.x - (cos(rad) * 16f).toFloat(),
                        y = center.y - (sin(rad) * 16f).toFloat(),
                    )
                    drawCircle(
                        color = NovaCyan.copy(alpha = if (isListening) 0.55f else 0.28f),
                        radius = baseR * 1.24f,
                        center = offset1,
                        style = Stroke(width = 2.5f),
                    )
                    drawCircle(
                        color = NovaPurpleLight.copy(alpha = if (isSpeaking) 0.65f else 0.3f),
                        radius = baseR * 1.38f,
                        center = offset2,
                        style = Stroke(width = 2.5f),
                    )

                    // Core glowing orb
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.9f),
                                if (isListening) NovaCyan else NovaPurpleLight,
                                NovaIndigo,
                                NovaBlue,
                                NovaVoidBlack,
                            ),
                            center = Offset(center.x - baseR * 0.22f, center.y - baseR * 0.24f),
                            radius = baseR * 1.3f,
                        ),
                        radius = baseR,
                        center = center,
                    )
                }
            }

            // Live Transcript / Reply Area
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                shape = RoundedCornerShape(22.dp),
                color = NovaSurfaceElevated.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, NovaBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (voiceError != null) {
                        Text(
                            text = voiceError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaError,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (partialTranscript.isNotBlank() || replyText.isNotBlank()) {
                        if (partialTranscript.isNotBlank()) {
                            Text(
                                text = "You: $partialTranscript",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NovaCyan,
                            )
                        }
                        if (replyText.isNotBlank()) {
                            Text(
                                text = replyText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = NovaTextPrimary,
                            )
                        }
                    } else {
                        Text(
                            text = if (languageTag == "bn-BD") {
                                "উদাহরণ: \"সকাল ৭:০০ এর সময় আমায় নোটিফিকেশন দাও\" অথবা \"আমার ফোনের ফ্ল্যাশলাইট চালু করো\""
                            } else {
                                "Try saying: \"Notify me at 7:00 AM\" or \"Turn on my flashlight\" or \"Search the web for news\""
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = NovaTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        if (isSpeaking) onStopSpeaking()
                        else if (isListening) onStopListening()
                        else onStartListening()
                    },
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("voice_mic_toggle"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                if (isListening) Brush.linearGradient(listOf(NovaCyan, NovaBlue))
                                else NovaBrandGradient,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                isSpeaking -> Icons.Rounded.Stop
                                isListening -> Icons.Rounded.MicOff
                                else -> Icons.Rounded.Mic
                            },
                            contentDescription = "Toggle microphone",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("voice_close_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(NovaError.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = NovaError,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
