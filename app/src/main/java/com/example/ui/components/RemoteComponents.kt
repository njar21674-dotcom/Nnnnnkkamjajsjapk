package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.ConnectionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    accentGlow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline

    Surface(
        modifier = modifier,
        shape = shape,
        color = surface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (accentGlow) 1.2.dp else 1.dp,
            brush = if (accentGlow) {
                Brush.linearGradient(listOf(primary.copy(alpha = 0.7f), secondary.copy(alpha = 0.5f)))
            } else {
                Brush.linearGradient(listOf(outline.copy(alpha = 0.65f), outline.copy(alpha = 0.25f)))
            }
        ),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun TactileRemoteButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    label: String? = null,
    icon: ImageVector? = null,
    contentDescription: String = label ?: "Remote Button",
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    glowColor: Color = MaterialTheme.colorScheme.primary,
    glowEnabled: Boolean = true,
    animationsEnabled: Boolean = true,
    repeatOnLongPress: Boolean = false,
    shape: Shape = RoundedCornerShape(18.dp),
    minHeight: Dp = 54.dp
) {
    var pressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val scale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
        label = "btn_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed && glowEnabled) glowColor.copy(alpha = 0.34f) else containerColor,
        animationSpec = tween(120),
        label = "btn_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed && glowEnabled) glowColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        animationSpec = tween(120),
        label = "btn_border"
    )

    Surface(
        modifier = modifier
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = minHeight)
            .scale(scale)
            .then(
                if (pressed && glowEnabled) {
                    Modifier.shadow(10.dp, shape, ambientColor = glowColor, spotColor = glowColor)
                } else Modifier
            )
            .pointerInput(repeatOnLongPress, onClick) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        val repeatJob = if (repeatOnLongPress) {
                            scope.launch {
                                delay(380)
                                while (pressed) {
                                    onClick()
                                    delay(140)
                                }
                            }
                        } else null
                        val released = tryAwaitRelease()
                        pressed = false
                        repeatJob?.cancel()
                        if (released) {
                            onClick()
                        }
                    }
                )
            },
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (pressed && glowEnabled) glowColor else contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (!label.isNullOrBlank()) {
                if (icon != null) Spacer(Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pressed && glowEnabled) glowColor else contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun DPadCluster(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onOk: () -> Unit,
    glowEnabled: Boolean,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier
            .size(214.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        accent.copy(alpha = 0.14f),
                        surface.copy(alpha = 0.92f)
                    )
                )
            )
            .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        TactileRemoteButton(
            onClick = onUp,
            testTag = "dpad_up_button",
            icon = Icons.Default.KeyboardArrowUp,
            contentDescription = "Up",
            glowEnabled = glowEnabled,
            animationsEnabled = animationsEnabled,
            repeatOnLongPress = true,
            shape = CircleShape,
            minHeight = 48.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(54.dp)
        )
        TactileRemoteButton(
            onClick = onDown,
            testTag = "dpad_down_button",
            icon = Icons.Default.KeyboardArrowDown,
            contentDescription = "Down",
            glowEnabled = glowEnabled,
            animationsEnabled = animationsEnabled,
            repeatOnLongPress = true,
            shape = CircleShape,
            minHeight = 48.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(54.dp)
        )
        TactileRemoteButton(
            onClick = onLeft,
            testTag = "dpad_left_button",
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Left",
            glowEnabled = glowEnabled,
            animationsEnabled = animationsEnabled,
            repeatOnLongPress = true,
            shape = CircleShape,
            minHeight = 48.dp,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(54.dp)
        )
        TactileRemoteButton(
            onClick = onRight,
            testTag = "dpad_right_button",
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Right",
            glowEnabled = glowEnabled,
            animationsEnabled = animationsEnabled,
            repeatOnLongPress = true,
            shape = CircleShape,
            minHeight = 48.dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(54.dp)
        )
        TactileRemoteButton(
            onClick = onOk,
            testTag = "dpad_ok_button",
            label = "OK",
            contentDescription = "OK / Enter",
            containerColor = accent.copy(alpha = 0.25f),
            contentColor = accent,
            glowEnabled = glowEnabled,
            animationsEnabled = animationsEnabled,
            shape = CircleShape,
            minHeight = 68.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .size(72.dp)
        )
    }
}

@Composable
fun TouchpadSurface(
    onMove: (Float, Float) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .testTag("remote_touchpad_surface")
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        accent.copy(alpha = 0.08f)
                    )
                )
            )
            .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onMove(dragAmount.x * 1.4f, dragAmount.y * 1.4f)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = "Touchpad cursor area",
                tint = accent,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Swipe to move cursor • Tap to click",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LedTransmissionIndicator(
    pulseTick: Long,
    status: ConnectionStatus,
    modifier: Modifier = Modifier
) {
    var flashing by remember { mutableStateOf(false) }
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0L) {
            flashing = true
            delay(180)
            flashing = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "led_pulse")
    val idleAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "led_alpha"
    )

    val ledColor = when {
        flashing -> Color(0xFF00E5FF)
        status is ConnectionStatus.ConnectedVerified -> Color(0xFF00E676)
        status is ConnectionStatus.AwaitingTvApproval -> Color(0xFFFFC400)
        status is ConnectionStatus.Connecting -> Color(0xFF2979FF)
        status is ConnectionStatus.Error -> Color(0xFFFF1744)
        else -> Color(0xFF64748B)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (flashing) 14.dp else 10.dp)
                .clip(CircleShape)
                .background(ledColor.copy(alpha = if (flashing) 1f else idleAlpha))
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (flashing) "TX" else "LED",
            style = MaterialTheme.typography.labelSmall,
            color = ledColor
        )
    }
}

@Composable
fun ConnectionStatusBadge(status: ConnectionStatus, modifier: Modifier = Modifier) {
    val (text, color, icon) = when (status) {
        is ConnectionStatus.Disconnected -> Triple("Disconnected", MaterialTheme.colorScheme.onSurfaceVariant, Icons.Default.Sensors)
        is ConnectionStatus.Connecting -> Triple(status.detail, MaterialTheme.colorScheme.primary, Icons.Default.Wifi)
        is ConnectionStatus.AwaitingTvApproval -> Triple("Approve on TV", Color(0xFFFFC400), Icons.Default.Wifi)
        is ConnectionStatus.ConnectedVerified -> Triple(status.deviceSummary, Color(0xFF00E676), Icons.Default.CheckCircle)
        is ConnectionStatus.Error -> Triple(status.reason, MaterialTheme.colorScheme.error, Icons.Default.ErrorOutline)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
