package app.blockerator.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.blockerator.R
import app.blockerator.ui.BigButton
import app.blockerator.ui.Pill
import app.blockerator.ui.theme.Brand
import kotlin.math.roundToInt

@Composable
private fun NightBackground(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brand.night)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) { content() }
}

// ---------- Challenge ----------

data class ChallengeUi(
    val level: Int,
    val title: String,
    val subtitle: String,
    val problem: String,
    val solved: Int,
    val required: Int,
    val input: String,
    val feedback: String?,
    val feedbackGood: Boolean,
    val cooldownSeconds: Int,
    val wrongCount: Int,
    val leaveLabel: String,
)

@Composable
fun ChallengeScreen(
    ui: ChallengeUi,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    onLeave: () -> Unit,
) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(ui.wrongCount) {
        if (ui.wrongCount > 0) {
            shake.snapTo(0f)
            shake.animateTo(0f, keyframes {
                durationMillis = 420
                -24f at 60; 24f at 120; -16f at 180; 16f at 240; -8f at 300; 8f at 360
            })
        }
    }
    val levelColor = levelColor(ui.level)

    NightBackground {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(20.dp))
            Pill(
                stringResource(R.string.challenge_level, ui.level),
                levelColor.copy(alpha = 0.25f),
                Color.White,
                dot = levelColor,
            )
            Spacer(Modifier.height(16.dp))
            Text(ui.title, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(ui.subtitle, style = MaterialTheme.typography.bodyLarge, color = Brand.onDarkMuted, textAlign = TextAlign.Center)

            Spacer(Modifier.weight(1f))

            if (ui.required > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(ui.required) { i ->
                        Box(
                            Modifier.size(10.dp).clip(CircleShape)
                                .background(if (i < ui.solved) Brand.Mint else Brand.onDarkFaint)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            Text(
                ui.problem,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = if (ui.problem.length > 14) 36.sp else 52.sp),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier
                    .offset { IntOffset(shake.value.roundToInt(), 0) }
                    .width(220.dp)
                    .height(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    ui.input.ifEmpty { "?" },
                    style = MaterialTheme.typography.displaySmall,
                    color = if (ui.input.isEmpty()) Brand.onDarkFaint else Color.White,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                ui.feedback ?: " ",
                style = MaterialTheme.typography.titleSmall,
                color = if (ui.feedbackGood) Color(0xFF8CE99A) else Color(0xFFFFA8A8),
            )

            Spacer(Modifier.weight(1f))
            Keypad(ui.cooldownSeconds, onDigit, onBackspace, onSubmit)
            TextButton(onClick = onLeave, modifier = Modifier.padding(vertical = 8.dp)) {
                Text(ui.leaveLabel, color = Brand.onDarkMuted, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun Keypad(cooldown: Int, onDigit: (Char) -> Unit, onBackspace: () -> Unit, onSubmit: () -> Unit) {
    val rows = listOf("123", "456", "789", "<0>")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { key ->
                    when (key) {
                        '<' -> Key("⌫", Modifier.weight(1f), Color.White.copy(alpha = 0.06f), Color.White, onBackspace)
                        '>' -> {
                            val enabled = cooldown == 0
                            Key(
                                if (enabled) "✓" else "${cooldown}s",
                                Modifier.weight(1f),
                                if (enabled) Color.White else Color.White.copy(alpha = 0.2f),
                                if (enabled) Brand.Violet else Color.White,
                                onClick = { if (enabled) onSubmit() },
                            )
                        }
                        else -> Key(key.toString(), Modifier.weight(1f), Color.White.copy(alpha = 0.12f), Color.White) {
                            onDigit(key)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Key(label: String, modifier: Modifier, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        modifier
            .height(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------- Pause ----------

data class PauseUi(
    val appLabel: String,
    val usedMinutes: Int,
    val replacement: String,
    val secondsLeft: Int,
)

@Composable
fun PauseScreen(ui: PauseUi, inhale: Boolean, onNotNow: () -> Unit, onContinue: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "breath")
    val scale by transition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale",
    )
    val done = ui.secondsLeft <= 0

    NightBackground {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(280.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF8E7CFF).copy(alpha = 0.55f), Color(0xFF5B4BDB).copy(alpha = 0.10f))
                            )
                        )
                )
                Box(
                    Modifier
                        .size(150.dp)
                        .scale(0.85f + (scale - 0.62f) * 0.4f)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                )
                AnimatedContent(
                    targetState = if (done) 2 else if (inhale) 0 else 1,
                    transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(600)) },
                    label = "phase",
                ) { phase ->
                    Text(
                        when (phase) {
                            0 -> stringResource(R.string.pause_breathe_in)
                            1 -> stringResource(R.string.pause_breathe_out)
                            else -> "🤔"
                        },
                        style = if (phase == 2) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
            Text(
                if (done) stringResource(R.string.pause_question) else " ",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Pill(stringResource(R.string.pause_usage, ui.usedMinutes), Color.White.copy(alpha = 0.12f), Color.White)
            if (ui.replacement.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Pill(
                    stringResource(R.string.pause_instead, ui.replacement),
                    Brand.Mint.copy(alpha = 0.25f), Color.White, dot = Brand.Mint,
                )
            }
            Spacer(Modifier.weight(1f))
            BigButton(
                stringResource(R.string.pause_not_now), onNotNow,
                containerColor = Color.White, contentColor = Color(0xFF2B2565),
            )
            TextButton(
                onClick = { if (done) onContinue() },
                enabled = done,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            ) {
                Text(
                    if (done) stringResource(R.string.pause_continue, ui.appLabel)
                    else stringResource(R.string.pause_wait, ui.appLabel, ui.secondsLeft),
                    color = if (done) Brand.onDarkMuted else Brand.onDarkFaint.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}
