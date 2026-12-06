package com.example.ui.teleprompter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Pitch
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkOnBackground
import com.example.ui.theme.DarkOnPrimary
import com.example.ui.theme.DarkOnSurfaceVariant
import com.example.ui.theme.DarkOutlineVariant
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkSecondary
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.MonoMetricsStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TeleprompterScreen(
    pitch: Pitch?,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var isPlaying by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var speedMultiplier by remember { mutableFloatStateOf(1.0f) }
    var fontSizeSp by remember { mutableFloatStateOf(26f) }

    LaunchedEffect(isPlaying, speedMultiplier) {
        if (isPlaying) {
            while (isPlaying) {
                delay(40L)
                val delta = (2.2f * speedMultiplier).toInt().coerceAtLeast(1)
                val next = (scrollState.value + delta).coerceAtMost(scrollState.maxValue)
                scrollState.scrollTo(next)
                if (next >= scrollState.maxValue && scrollState.maxValue > 0) {
                    isPlaying = false
                }
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000L)
            if (countdown == 1) {
                countdown = 0
                isPlaying = true
            } else {
                countdown -= 1
            }
        }
    }

    val formattedElapsed = remember(elapsedSeconds) {
        val m = elapsedSeconds / 60
        val s = elapsedSeconds % 60
        "%02d:%02d".format(m, s)
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = DarkSurfaceContainer,
                    border = BorderStroke(1.dp, DarkOutlineVariant),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("teleprompter_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Fechar teleprompter",
                            tint = DarkOnBackground,
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Estúdio Teleprompter",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkOnBackground,
                    )
                    Text(
                        text = "$formattedElapsed / ${pitch?.durationLabel ?: "45s"}",
                        style = MonoMetricsStyle,
                        color = DarkPrimary,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = DarkSurfaceContainer,
                    border = BorderStroke(1.dp, DarkOutlineVariant),
                ) {
                    IconButton(
                        onClick = {
                            isPlaying = false
                            countdown = 0
                            elapsedSeconds = 0
                            scope.launch { scrollState.animateScrollTo(0) }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("teleprompter_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = "Reiniciar roteiro",
                            tint = DarkOnBackground,
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = DarkSurfaceContainer,
                border = BorderStroke(1.dp, DarkOutlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 552.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("0.7x" to 0.7f, "1x" to 1.0f, "1.4x" to 1.4f).forEach { (label, value) ->
                                val selected = speedMultiplier == value
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) DarkPrimary else DarkBackground,
                                    border = BorderStroke(1.dp, DarkOutlineVariant),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { speedMultiplier = value }
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Text(
                                        text = label,
                                        style = MonoMetricsStyle,
                                        color = if (selected) DarkOnPrimary else DarkOnBackground,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        FloatingActionButton(
                            onClick = {
                                if (pitch == null) return@FloatingActionButton
                                if (isPlaying) {
                                    isPlaying = false
                                } else if (countdown == 0) {
                                    if (scrollState.value == 0 && elapsedSeconds == 0) {
                                        countdown = 3
                                    } else {
                                        isPlaying = true
                                    }
                                }
                            },
                            shape = CircleShape,
                            containerColor = DarkPrimary,
                            contentColor = DarkOnPrimary,
                            modifier = Modifier.testTag("teleprompter_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Iniciar",
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .widthIn(max = 552.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Fonte ${fontSizeSp.toInt()}sp",
                            style = MonoMetricsStyle,
                            color = DarkOnSurfaceVariant,
                        )
                        Slider(
                            value = fontSizeSp,
                            onValueChange = { fontSizeSp = it },
                            valueRange = 20f..34f,
                            colors = SliderDefaults.colors(
                                thumbColor = DarkPrimary,
                                activeTrackColor = DarkPrimary,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (pitch != null) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "GANCHO • 0–3S",
                            style = MonoMetricsStyle,
                            color = DarkSecondary,
                        )
                        Text(
                            text = pitch.hookText,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.32f).sp,
                            ),
                            color = DarkPrimary,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "DESENVOLVIMENTO",
                            style = MonoMetricsStyle,
                            color = DarkOnSurfaceVariant,
                        )
                        Text(
                            text = pitch.bodyText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.38f).sp,
                            ),
                            color = DarkOnBackground,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "CHAMADA PARA AÇÃO",
                            style = MonoMetricsStyle,
                            color = DarkSecondary,
                        )
                        Text(
                            text = pitch.ctaText,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.32f).sp,
                            ),
                            color = DarkOnBackground,
                        )
                    }

                    Spacer(modifier = Modifier.height(140.dp))
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Roteiro indisponível para gravação.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = DarkOnSurfaceVariant,
                    )
                }
            }

            if (countdown > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DarkBackground.copy(alpha = 0.82f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = DarkSurfaceContainer,
                        border = BorderStroke(1.dp, DarkPrimary),
                    ) {
                        Text(
                            text = "$countdown",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, lineHeight = 72.sp),
                            color = DarkPrimary,
                            modifier = Modifier.padding(horizontal = 42.dp, vertical = 24.dp),
                        )
                    }
                }
            }
        }
    }
}
