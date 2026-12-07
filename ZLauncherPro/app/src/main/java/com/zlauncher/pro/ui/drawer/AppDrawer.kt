package com.zlauncher.pro.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.zlauncher.pro.UiState
import com.zlauncher.pro.data.AppInfo
import com.zlauncher.pro.data.IconCache
import com.zlauncher.pro.ui.components.AppCell
import com.zlauncher.pro.ui.components.AppMenuBuilder

/** Closes the drawer when the user pulls down past the top of the list and releases. */
private class PullDownToClose(
    private val thresholdPx: Float,
    private val onClose: () -> Unit,
) : NestedScrollConnection {
    private var pulled = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y < 0f) pulled = 0f
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.Drag && available.y > 0f) pulled += available.y
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (pulled > thresholdPx) onClose()
        pulled = 0f
        return Velocity.Zero
    }
}

@Composable
fun AppDrawer(
    state: UiState,
    iconCache: IconCache,
    menu: AppMenuBuilder,
    onLaunch: (AppInfo) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val thresholdPx = with(LocalDensity.current) { 96.dp.toPx() }

    val closeAndHideKeyboard by rememberUpdatedState {
        keyboard?.hide()
        onClose()
    }
    val pullToClose = remember(thresholdPx) { PullDownToClose(thresholdPx) { closeAndHideKeyboard() } }

    val filtered = remember(state.allApps, query) {
        val q = query.trim()
        if (q.isEmpty()) state.allApps else state.allApps.filter { it.label.contains(q, ignoreCase = true) }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            // Swallow touches so nothing reaches the home screen underneath.
            .pointerInput(Unit) { detectTapGestures { } }
            .systemBarsPadding()
            .imePadding()
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 10.dp, bottom = 6.dp)
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Search apps") },
            shape = RoundedCornerShape(28.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                filtered.singleOrNull()?.let {
                    keyboard?.hide()
                    onLaunch(it)
                } ?: keyboard?.hide()
            }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )

        if (state.ready && filtered.isEmpty()) {
            Text(
                text = "No apps found",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(32.dp),
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(state.settings.columns),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().nestedScroll(pullToClose),
        ) {
            items(items = filtered, key = { it.key }) { app ->
                AppCell(
                    app = app,
                    iconCache = iconCache,
                    showLabel = true,
                    onWallpaper = false,
                    actions = { menu.build(app) },
                    onClick = {
                        keyboard?.hide()
                        onLaunch(app)
                    },
                )
            }
        }
    }
}
