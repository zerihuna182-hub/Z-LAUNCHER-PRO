package com.zlauncher.pro.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zlauncher.pro.UiState
import com.zlauncher.pro.data.AppInfo
import com.zlauncher.pro.data.IconCache
import com.zlauncher.pro.ui.components.AppCell
import com.zlauncher.pro.ui.components.AppMenuBuilder
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val SWIPE_UP_DISTANCE_DP = 72

private val TextShadow = Shadow(color = Color.Black.copy(alpha = 0.6f), offset = Offset(0f, 3f), blurRadius = 8f)

@Composable
fun HomeScreen(
    state: UiState,
    iconCache: IconCache,
    menu: AppMenuBuilder,
    onLaunch: (AppInfo) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOpenDrawer by rememberUpdatedState(onOpenDrawer)
    val thresholdPx = with(LocalDensity.current) { SWIPE_UP_DISTANCE_DP.dp.toPx() }
    val haptics = LocalHapticFeedback.current
    var backgroundMenu by remember { mutableStateOf(false) }

    Box(
        modifier
            .fillMaxSize()
            // Swipe up anywhere on the home screen -> app drawer.
            .pointerInput(thresholdPx) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -thresholdPx) currentOpenDrawer()
                        total = 0f
                    },
                    onDragCancel = { total = 0f },
                    onVerticalDrag = { _, dy -> total += dy },
                )
            }
    ) {
        // Background layer: long-press on empty space opens a small menu.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        backgroundMenu = true
                    })
                }
        )

        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            ClockHeader(Modifier.padding(horizontal = 24.dp, vertical = 12.dp))

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (state.ready) {
                    if (state.homeApps.isEmpty()) {
                        Text(
                            text = "Your home screen is empty.\nSwipe up, then long-press an app to add it.",
                            color = Color.White,
                            fontSize = 14.sp,
                            style = TextStyle(shadow = TextShadow),
                            modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        )
                    } else {
                        HomeGrid(state, iconCache, menu, onLaunch)
                    }
                }
            }

            // Little handle hinting at the swipe-up gesture.
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.55f))
            )

            Dock(state, iconCache, menu, onLaunch)
        }

        Box(Modifier.align(Alignment.Center)) {
            if (backgroundMenu) {
                DropdownMenu(expanded = true, onDismissRequest = { backgroundMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("All apps") },
                        onClick = { backgroundMenu = false; onOpenDrawer() },
                    )
                    DropdownMenuItem(
                        text = { Text("Launcher settings") },
                        onClick = { backgroundMenu = false; onOpenSettings() },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeGrid(
    state: UiState,
    iconCache: IconCache,
    menu: AppMenuBuilder,
    onLaunch: (AppInfo) -> Unit,
) {
    val columns = state.settings.columns
    val rows = remember(state.homeApps, columns) { state.homeApps.chunked(columns) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { app ->
                    key(app.key) {
                        AppCell(
                            app = app,
                            iconCache = iconCache,
                            showLabel = state.settings.showLabels,
                            onWallpaper = true,
                            actions = { menu.build(app) },
                            onClick = { onLaunch(app) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Dock(
    state: UiState,
    iconCache: IconCache,
    menu: AppMenuBuilder,
    onLaunch: (AppInfo) -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .height(72.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (state.dockApps.isEmpty()) {
            if (state.ready) {
                Text("Long-press an app to add it to the dock", color = Color.White, fontSize = 12.sp)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                state.dockApps.forEach { app ->
                    key(app.key) {
                        AppCell(
                            app = app,
                            iconCache = iconCache,
                            showLabel = false,
                            onWallpaper = true,
                            actions = { menu.build(app) },
                            onClick = { onLaunch(app) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockHeader(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000L - (System.currentTimeMillis() % 60_000L) + 50L)
        }
    }
    val is24 = remember { DateFormat.is24HourFormat(context) }
    val time = remember(now, is24) {
        now.format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", Locale.getDefault()))
    }
    val date = remember(now) {
        now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
    }
    Column(modifier) {
        Text(
            text = time,
            color = Color.White,
            fontSize = 52.sp,
            fontWeight = FontWeight.Light,
            style = TextStyle(shadow = TextShadow),
        )
        Text(
            text = date,
            color = Color.White,
            fontSize = 16.sp,
            style = TextStyle(shadow = TextShadow),
        )
    }
}
