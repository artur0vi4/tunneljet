package com.amurcanov.tgwsproxy.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
            .background(Hack.bgDeep)
    ) {
        HackBackdrop(Modifier.matchParentSize())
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
        online -> Hack.green
        isRunning || isStarting -> Hack.amber
        else -> Hack.textDim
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

    val onToggle: () -> Unit = {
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // Верхняя строка: имя и версия
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TUNNELJET",
                style = MaterialTheme.typography.titleLarge,
                color = Hack.green
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(if (online) Hack.green else Hack.greenMuted)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "v$versionName",
                    style = MaterialTheme.typography.labelMedium,
                    color = Hack.textDim
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Терминальное окно: главный статус и минимум информации
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Hack.panel.copy(alpha = 0.92f))
                .border(1.dp, Hack.panelBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Hack.panelHeader)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "root@tunneljet:~#",
                    style = MaterialTheme.typography.labelMedium,
                    color = Hack.greenDim
                )
                Text(
                    text = "${ProxyController.BIND_IP}:${ProxyController.PORT}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Hack.textDim
                )
            }
            HorizontalDivider(color = Hack.panelBorder, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "$ ./tunneljet --status",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Hack.textDim
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.displayMedium,
                    color = statusColor,
                    maxLines = 1
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "> ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Hack.greenDim
                    )
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Hack.greenBright.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    )
                    BlinkingCursor()
                }
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = Hack.panelBorder.copy(alpha = 0.6f))
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.terminal_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Hack.textDim
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Главная кнопка: запуск/остановка
        Button(
            onClick = onToggle,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(2.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (active) Hack.panel else Hack.green,
                contentColor = if (active) Hack.red else Hack.bgDeep,
                disabledContainerColor = Hack.panel,
                disabledContentColor = Hack.textDim
            ),
            border = BorderStroke(1.dp, if (active) Hack.red else Hack.green),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Hack.amber
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = stringResource(if (active) R.string.action_stop else R.string.action_start),
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(Modifier.height(10.dp))

        // Применить прокси в Telegram
        OutlinedButton(
            onClick = { applyProxyToTelegram(context, proxyUrl) },
            enabled = isRunning,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(2.dp),
            border = BorderStroke(1.dp, if (isRunning) Hack.green else Hack.panelBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Hack.greenBright,
                disabledContentColor = Hack.textDim.copy(alpha = 0.55f)
            )
        ) {
            Text(
                text = stringResource(R.string.apply_in_telegram),
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { showAbout = true }) {
                Text(
                    text = stringResource(R.string.about),
                    style = MaterialTheme.typography.labelMedium,
                    color = Hack.greenDim
                )
            }
            TextButton(onClick = { openUrlInBrowser(context, FUNDING_URL) }) {
                Text(
                    text = stringResource(R.string.thanks) + " ♥",
                    style = MaterialTheme.typography.labelMedium,
                    color = Hack.greenDim
                )
            }
        }
    }

    if (showAbout) {
        AboutDialog(
            onDismiss = { showAbout = false },
            onOpenRepo = { openUrlInBrowser(context, REPO_URL) }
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
            .width(9.dp)
            .height(17.dp)
            .alpha(cursorAlpha)
            .background(Hack.green)
    )
}

/** Фон: сетка, бегущая полоса развёртки и лёгкие CRT-строчки. */
@Composable
private fun HackBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "backdrop")
    val scan by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan"
    )
    Canvas(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(Hack.bgDeep, Hack.bg, Hack.bgDeep))
        )
    ) {
        val gridStep = 26.dp.toPx()
        val gridColor = Hack.grid.copy(alpha = 0.35f)
        var gx = 0f
        while (gx <= size.width) {
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
            gx += gridStep
        }
        var gy = 0f
        while (gy <= size.height) {
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            gy += gridStep
        }
        val band = 90.dp.toPx()
        val sy = size.height * scan
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Hack.green.copy(alpha = 0.05f), Color.Transparent),
                startY = sy - band,
                endY = sy + band
            ),
            topLeft = Offset(0f, sy - band),
            size = Size(size.width, band * 2f)
        )
        val lineStep = 4.dp.toPx()
        var ly = 0f
        while (ly <= size.height) {
            drawLine(Color.Black.copy(alpha = 0.16f), Offset(0f, ly), Offset(size.width, ly), strokeWidth = 1f)
            ly += lineStep
        }
    }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit, onOpenRepo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Hack.panel,
        shape = RoundedCornerShape(2.dp),
        titleContentColor = Hack.green,
        textContentColor = Hack.greenBright,
        title = {
            Column {
                Text(
                    text = stringResource(R.string.about_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Hack.green
                )
                Text(
                    text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelMedium,
                    color = Hack.textDim
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.about_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Hack.greenBright
                )
                Text(
                    text = stringResource(R.string.about_credits),
                    style = MaterialTheme.typography.bodySmall,
                    color = Hack.textDim
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.close),
                    style = MaterialTheme.typography.labelMedium,
                    color = Hack.green
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenRepo) {
                Text(
                    text = "GITHUB",
                    style = MaterialTheme.typography.labelMedium,
                    color = Hack.greenDim
                )
            }
        }
    )
}
