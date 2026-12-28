package com.amurcanov.tgwsproxy.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amurcanov.tgwsproxy.AppReleaseInfo
import com.amurcanov.tgwsproxy.BuildConfig
import com.amurcanov.tgwsproxy.ProxyController
import com.amurcanov.tgwsproxy.ProxyService
import com.amurcanov.tgwsproxy.R
import com.amurcanov.tgwsproxy.SettingsStore
import com.amurcanov.tgwsproxy.applyProxyToTelegram
import com.amurcanov.tgwsproxy.fetchLatestReleaseInfo
import com.amurcanov.tgwsproxy.isNewerVersion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val REPO_URL = "https://github.com/artur0vi4/tunneljet"
private const val FUNDING_URL = "https://github.com/artur0vi4/tunneljet/blob/main/docs/RU/Funding.md"
private const val UPDATE_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
private const val UPDATE_POSTPONE_MS = 24L * 60L * 60L * 1000L

/**
 * Корень приложения: единственный экран + авто-проверка обновлений (не чаще
 * раза в сутки) и диалог обновления. Секрет прокси создаётся один раз и
 * переиспользуется из прошлых версий.
 */
@Composable
fun TunneljetApp(settingsStore: SettingsStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion = remember { "v${BuildConfig.VERSION_NAME.removePrefix("v")}" }
    var pendingRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }

    LaunchedEffect(settingsStore) {
        ProxyController.ensureSecretKey(settingsStore)
    }

    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        val lastCheck = settingsStore.updateLastCheckAt.first()
        if (lastCheck > 0L && now - lastCheck < UPDATE_CHECK_INTERVAL_MS) return@LaunchedEffect
        val release = fetchLatestReleaseInfo(currentVersion) ?: return@LaunchedEffect
        settingsStore.saveUpdateLastCheckAt(now)
        val postponed = settingsStore.updatePostponeVersion.first() == release.versionTag &&
            now < settingsStore.updatePostponeUntil.first()
        if (isNewerVersion(currentVersion, release.versionTag) && !postponed) {
            pendingRelease = release
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Neon.bgTop)
    ) {
        NeonBackdrop(Modifier.matchParentSize())
        MainScreen(settingsStore)
    }

    pendingRelease?.let { release ->
        AppUpdateDialog(
            release = release,
            onPostpone = {
                pendingRelease = null
                scope.launch {
                    settingsStore.saveUpdatePostpone(
                        release.versionTag,
                        System.currentTimeMillis() + UPDATE_POSTPONE_MS
                    )
                }
            },
            onUpdate = {
                pendingRelease = null
                openUrlInBrowser(context, release.releaseUrl)
            }
        )
    }
}

@Composable
private fun MainScreen(settingsStore: SettingsStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isRunning by ProxyService.isRunning.collectAsStateWithLifecycle()
    val isVerifiedRunning by ProxyService.isVerifiedRunning.collectAsStateWithLifecycle()
    val secretKey by settingsStore.secretKey.collectAsStateWithLifecycle(initialValue = "")

    var isStarting by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    val versionName = remember { BuildConfig.VERSION_NAME.removePrefix("v") }

    LaunchedEffect(isRunning, isVerifiedRunning) {
        if (isVerifiedRunning || !isRunning) {
            isStarting = false
        }
    }

    val active = isRunning || isStarting
    val online = isVerifiedRunning
    val busy = isStarting || (isRunning && !isVerifiedRunning)

    val statusText = when {
        online -> stringResource(R.string.status_connected)
        isRunning || isStarting -> stringResource(R.string.status_connecting)
        else -> stringResource(R.string.status_disconnected)
    }
    val statusColor = when {
        online -> Neon.cyan
        isRunning || isStarting -> Neon.amber
        else -> Neon.text
    }
    val detailText = when {
        online -> stringResource(
            R.string.status_detail_online,
            ProxyController.BIND_IP,
            ProxyController.PORT
        )
        isRunning || isStarting -> stringResource(R.string.status_detail_connecting)
        else -> stringResource(R.string.status_detail_offline)
    }

    val secretForUrl = secretKey.trim().takeIf { ProxyController.isValidSecret(it) }
        ?: "00000000000000000000000000000000"
    val proxyUrl = remember(secretForUrl) {
        "https://t.me/proxy?server=${ProxyController.BIND_IP}&port=${ProxyController.PORT}&secret=dd$secretForUrl"
    }

    val onToggleRefresh: () -> Unit = {
        if (active) {
            isStarting = false
            ProxyController.stop(context)
        } else {
            isStarting = true
            scope.launch {
                if (!ProxyController.start(context)) {
                    isStarting = false
                }
            }
            Unit
        }
    }

    NeonScreen(
        versionName = versionName,
        statusText = statusText,
        statusColor = statusColor,
        detailText = detailText,
        hintText = stringResource(R.string.terminal_hint),
        active = active,
        busy = busy,
        applyEnabled = isRunning,
        onToggle = onToggleRefresh,
        onApply = { applyProxyToTelegram(context, proxyUrl) },
        onAbout = { showAbout = true },
        onThanks = { openUrlInBrowser(context, FUNDING_URL) }
    )

    if (showAbout) {
        AboutDialog(
            onDismiss = { showAbout = false },
            onOpenRepo = { openUrlInBrowser(context, REPO_URL) }
        )
    }
}

/**
 * Чистое представление единственного экрана (вариант B — Neon Cyberpunk).
 * Без побочных эффектов и обращений к сервису, поэтому его можно рендерить
 * в @Preview и переиспользовать в тестах.
 */
@Composable
internal fun NeonScreen(
    versionName: String,
    statusText: String,
    statusColor: Color,
    detailText: String,
    hintText: String,
    active: Boolean,
    busy: Boolean,
    applyEnabled: Boolean,
    onToggle: () -> Unit,
    onApply: () -> Unit,
    onAbout: () -> Unit,
    onThanks: () -> Unit
) {
    val panelShape = remember { CutCornerShape(topEnd = 22.dp, bottomStart = 22.dp) }
    val primaryShape = remember { CutCornerShape(topEnd = 15.dp, bottomStart = 15.dp) }
    val secondaryShape = remember { CutCornerShape(topEnd = 13.dp, bottomStart = 13.dp) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Верхняя строка: глитч-логотип и версия
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlitchText(
                text = "TUNNELJET",
                color = Neon.cyan,
                fontSize = 21.sp,
                letterSpacing = 4.sp,
                shadowOffset = 2.dp,
                shadowAlpha = 0.65f
            )
            Column(horizontalAlignment = Alignment.End) {
                // Личное клеймо автора F1 · MZ-7 (NeonLab): гептагон + MZ + чёрточка + 0x7BE
                Image(
                    painter = painterResource(id = R.drawable.ic_f1_mz7),
                    contentDescription = "ARTUR0VI4 // JAMURAI",
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer { rotationZ = 45f }
                            .background(Neon.cyan)
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "v$versionName",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Neon.textDim
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Неоновая панель со срезанными углами и градиентной рамкой
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(panelShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Neon.cyan,
                            Neon.cyan.copy(alpha = 0.25f),
                            Neon.violet.copy(alpha = 0.55f),
                            Neon.magenta
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.dp)
                    .clip(panelShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0A0D26).copy(alpha = 0.97f),
                                Color(0xFF050612).copy(alpha = 0.98f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Neon.cyan.copy(alpha = 0.10f),
                                    Neon.magenta.copy(alpha = 0.06f)
                                )
                            )
                        )
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "root@tunneljet:~#",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Neon.cyan
                    )
                    Text(
                        text = "${ProxyController.BIND_IP}:${ProxyController.PORT}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = Neon.textDim
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Neon.cyan.copy(alpha = 0.22f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "$ ./tunneljet --status",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = Neon.textDim2
                    )
                    Spacer(Modifier.height(14.dp))
                    GlitchText(
                        text = statusText,
                        color = statusColor,
                        fontSize = 36.sp,
                        letterSpacing = 2.6.sp,
                        shadowOffset = 2.5.dp,
                        shadowAlpha = 0.62f
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "> ",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Neon.magenta
                        )
                        Text(
                            text = detailText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = Neon.text,
                            modifier = Modifier.weight(1f)
                        )
                        BlinkingCursor()
                    }
                    Spacer(Modifier.height(22.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Neon.magenta.copy(alpha = 0.65f),
                                        Neon.cyan.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = Neon.hint
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Главная кнопка: неоновый градиент маджента → фиолетовый, срезанные углы
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(primaryShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Neon.magenta, Color(0xFFA347FF), Color(0xFF6E6BFF))
                    )
                )
                .clickable(role = Role.Button, onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Neon.btnText
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = stringResource(if (active) R.string.action_stop else R.string.action_start),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 16.sp,
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = NeonDisplay
                    ),
                    color = Neon.btnText
                )
            }
        }

        Spacer(Modifier.height(11.dp))

        // «Применить в Telegram»: тёмная кнопка с неоновой циановой рамкой
        OutlinedButton(
            onClick = onApply,
            enabled = applyEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = secondaryShape,
            border = BorderStroke(1.dp, if (applyEnabled) Neon.cyan else Neon.cyan.copy(alpha = 0.28f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Neon.secondaryBg,
                contentColor = Neon.cyanSoft,
                disabledContainerColor = Neon.secondaryBg.copy(alpha = 0.65f),
                disabledContentColor = Color(0xFF6C7DB5)
            ),
            contentPadding = PaddingValues(horizontal = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.apply_in_telegram),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = NeonDisplay
                )
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onAbout) {
                Text(
                    text = stringResource(R.string.about),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Neon.textDim
                )
            }
            TextButton(onClick = onThanks) {
                Text(
                    text = stringResource(R.string.thanks) + " ♥",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Neon.textDim
                )
            }
        }
    }
}

/**
 * Текст с RGB-расслоением: два цветных слоя со сдвигом (маджента/фиолетовый)
 * под основным. Используется для логотипа и крупного статуса.
 */
@Composable
private fun GlitchText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    letterSpacing: TextUnit = 2.5.sp,
    fontFamily: FontFamily = NeonDisplay,
    fontWeight: FontWeight = FontWeight.Black,
    shadowOffset: Dp = 2.5.dp,
    shadowAlpha: Float = 0.65f
) {
    val style = TextStyle(
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = fontSize,
        letterSpacing = letterSpacing
    )
    Box(modifier = modifier) {
        Text(
            text = text,
            style = style,
            color = Neon.magenta.copy(alpha = shadowAlpha),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(x = shadowOffset, y = 0.dp)
        )
        Text(
            text = text,
            style = style,
            color = Neon.violet.copy(alpha = shadowAlpha),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(x = -shadowOffset, y = 0.dp)
        )
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun BlinkingCursor() {
    val transition = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 560, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )
    Box(
        modifier = Modifier
            .width(10.dp)
            .height(18.dp)
            .alpha(cursorAlpha)
            .background(Neon.cyan)
    )
}

/**
 * Статичный неоновый фон в стиле варианта B: глубокий сине-чёрный градиент,
 * цветные радиальные засветки, перспективная неоновая сетка-пол и слабые
 * CRT-строчки. Никаких постоянных анимаций — не тратит батарею.
 */
@Composable
internal fun NeonBackdrop(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(Neon.bgTop, Neon.bgMid, Neon.bgBottom))
        )
    ) {
        // Радиальные неоновые засветки
        val magentaCenter = Offset(size.width * -0.05f, size.height * -0.02f)
        val magentaRadius = size.width * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Neon.magenta.copy(alpha = 0.20f), Color.Transparent),
                center = magentaCenter,
                radius = magentaRadius
            ),
            radius = magentaRadius,
            center = magentaCenter
        )
        val cyanCenter = Offset(size.width * 0.98f, size.height * 0.20f)
        val cyanRadius = size.width * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Neon.cyan.copy(alpha = 0.16f), Color.Transparent),
                center = cyanCenter,
                radius = cyanRadius
            ),
            radius = cyanRadius,
            center = cyanCenter
        )
        val violetCenter = Offset(size.width * 0.5f, size.height * 1.04f)
        val violetRadius = size.width * 0.95f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Neon.violet.copy(alpha = 0.30f), Color.Transparent),
                center = violetCenter,
                radius = violetRadius
            ),
            radius = violetRadius,
            center = violetCenter
        )

        // Перспективная неоновая сетка-пол
        val horizonY = size.height * 0.70f
        val bottomY = size.height
        val vanishX = size.width / 2f
        val stroke = 1.dp.toPx()

        for (i in 1..12) {
            val t = i / 12f
            val y = horizonY + (bottomY - horizonY) * (t * t)
            val alpha = 0.04f + 0.18f * t
            drawLine(
                color = Neon.magenta.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = stroke
            )
        }
        val columns = 16
        for (k in -columns..columns) {
            val xBottom = vanishX + k * (size.width / 6.0f)
            val xTop = vanishX + k * (size.width / 42.0f)
            val start = Offset(xTop, horizonY)
            val end = Offset(xBottom, bottomY)
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Neon.cyan.copy(alpha = 0f),
                        Neon.cyan.copy(alpha = 0.20f)
                    ),
                    start = start,
                    end = end
                ),
                start = start,
                end = end,
                strokeWidth = stroke
            )
        }

        // Лёгкие статичные CRT-строчки
        val lineStep = 4.dp.toPx()
        var ly = 0f
        while (ly <= size.height) {
            drawLine(
                color = Color.Black.copy(alpha = 0.13f),
                start = Offset(0f, ly),
                end = Offset(size.width, ly),
                strokeWidth = 1f
            )
            ly += lineStep
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit, onOpenRepo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.panelSolid,
        shape = CutCornerShape(topEnd = 20.dp, bottomStart = 20.dp),
        titleContentColor = Neon.cyan,
        textContentColor = Neon.text,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_f1_mz7),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.about_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = NeonDisplay,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            letterSpacing = 3.sp
                        ),
                        color = Neon.cyan
                    )
                    Text(
                        text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelMedium,
                        color = Neon.textDim
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.about_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.text
                )
                Text(
                    text = stringResource(R.string.about_credits),
                    style = MaterialTheme.typography.bodySmall,
                    color = Neon.textDim
                )
                Text(
                    text = "ARTUR0VI4 // JAMURAI",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Neon.cyan.copy(alpha = 0.85f)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.close),
                    style = MaterialTheme.typography.labelMedium,
                    color = Neon.cyan
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenRepo) {
                Text(
                    text = "GITHUB",
                    style = MaterialTheme.typography.labelMedium,
                    color = Neon.textDim2
                )
            }
        }
    )
}

// ---------------------------------------------------------------------------
// @Preview для визуальной проверки без устройства (android preview render)
// ---------------------------------------------------------------------------

@Preview(name = "Neon Offline", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewNeonOffline() {
    TunneljetTheme {
        Box(modifier = Modifier.fillMaxSize().background(Neon.bgTop)) {
            NeonBackdrop(Modifier.matchParentSize())
            NeonScreen(
                versionName = "1.1.0",
                statusText = "OFFLINE",
                statusColor = Neon.text,
                detailText = "tunnel is down · awaiting command",
                hintText = "tip: start proxy, then tap Apply in Telegram",
                active = false,
                busy = false,
                applyEnabled = false,
                onToggle = {},
                onApply = {},
                onAbout = {},
                onThanks = {}
            )
        }
    }
}

@Preview(name = "Neon Online", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewNeonOnline() {
    TunneljetTheme {
        Box(modifier = Modifier.fillMaxSize().background(Neon.bgTop)) {
            NeonBackdrop(Modifier.matchParentSize())
            NeonScreen(
                versionName = "1.1.0",
                statusText = "ONLINE",
                statusColor = Neon.cyan,
                detailText = "secure tunnel · 127.0.0.1:1443",
                hintText = "tip: start proxy, then tap Apply in Telegram",
                active = true,
                busy = false,
                applyEnabled = true,
                onToggle = {},
                onApply = {},
                onAbout = {},
                onThanks = {}
            )
        }
    }
}

@Preview(name = "Neon Linking", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewNeonLinking() {
    TunneljetTheme {
        Box(modifier = Modifier.fillMaxSize().background(Neon.bgTop)) {
            NeonBackdrop(Modifier.matchParentSize())
            NeonScreen(
                versionName = "1.1.0",
                statusText = "LINKING",
                statusColor = Neon.amber,
                detailText = "establishing secure route…",
                hintText = "tip: start proxy, then tap Apply in Telegram",
                active = true,
                busy = true,
                applyEnabled = false,
                onToggle = {},
                onApply = {},
                onAbout = {},
                onThanks = {}
            )
        }
    }
}
