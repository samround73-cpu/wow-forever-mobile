package app.gamenative.ui.screen.xserver

import android.content.Context
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ControlCamera
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gamenative.R
import app.gamenative.externaldisplay.IMEInputReceiver
import app.gamenative.ui.component.InlineKey
import app.gamenative.ui.component.InlineKeyboard
import app.gamenative.ui.screen.wow.MobileDiagnosticsDialog
import app.gamenative.ui.screen.wow.usesTabletLayout
import com.winlator.xserver.XKeycode
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val overlayBackground = Color(0xEB191610)
private val overlayBorder = Color(0xB2977846)
private val overlayAccent = Color(0xFFEAC783)
private val overlayText = Color(0xFFF5E5C9)
private val socialShortcuts = listOf(
    R.string.mobile_friends to XKeycode.KEY_END,
    R.string.mobile_guild to XKeycode.KEY_PRIOR,
    R.string.mobile_group_finder to XKeycode.KEY_NEXT,
)

/** Gives the menus and dialogs over the game the same bronze look as the controls. */
@Composable
internal fun MobileHudTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = overlayAccent,
            onPrimary = Color(0xFF2A2114),
            secondaryContainer = Color(0xFF5E4824),
            onSecondaryContainer = overlayText,
            surface = Color(0xFF1D1911),
            onSurface = overlayText,
            surfaceVariant = Color(0xFF3A3020),
            onSurfaceVariant = Color(0xFFD2C2A3),
            surfaceContainer = Color(0xFF221D14),
            surfaceContainerHigh = Color(0xFF262015),
            surfaceContainerHighest = Color(0xFF3A3020),
            outline = Color(0xFF977846),
            outlineVariant = Color(0xFF5A4A2F),
        ),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}

@Composable
internal fun BoxScope.MobileGameOverlay(
    controls: MobileTouchControls,
    receiver: IMEInputReceiver?,
    visible: Boolean,
    canPlayWithTouch: Boolean,
    fullscreen: Boolean?,
    onToggleFullscreen: () -> Unit,
    loginFailed: Boolean,
    browserConnectionStalled: Boolean,
    onRetryBrowserLogin: () -> Unit,
    gameSurfaceBounds: () -> RectF?,
    frameRate: MobileFrameRate,
) {
    if (!visible || receiver == null || controls.overlayHidden) return
    DisposableEffect(controls, receiver, canPlayWithTouch) {
        onDispose {
            controls.closeChat()
            controls.showChatFullscreen(false)
            controls.closeHudEditor()
            controls.releaseAll()
        }
    }
    val playing = controls.playing && canPlayWithTouch
    val chatting = playing && controls.chatting
    val chatFullscreen = playing && controls.chatFullscreen
    val editor = controls.hudEditor.takeIf { playing }
    val editingControls = editor == MobileHudEditor.Controls
    var showMenu by remember { mutableStateOf(false) }
    var showSocial by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showSensitivity by remember { mutableStateOf(false) }
    var showFrameRate by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("forever_touch", Context.MODE_PRIVATE) }
    var toolbarMinimized by remember(preferences) { mutableStateOf(preferences.getBoolean("toolbar_minimized", false)) }
    var positions by remember(preferences) { mutableStateOf(readMobileHudPositions(preferences)) }
    var draftPositions by remember { mutableStateOf(positions) }
    var savedStyle by remember(preferences) { mutableStateOf(readMobileHudStyle(preferences)) }
    var draftStyle by remember { mutableStateOf(savedStyle) }
    val style = if (editingControls) draftStyle else savedStyle
    var sensitivity by remember(preferences) {
        mutableFloatStateOf(preferences.getFloat("camera_sensitivity", 1f).coerceIn(.55f, 1.8f))
    }
    SideEffect { controls.lookSensitivity = sensitivity }
    LaunchedEffect(controls, preferences) { controls.hideControls(preferences.getBoolean("hide_controls", false)) }

    val compactToolbar = toolbarMinimized && !chatting && !chatFullscreen && editor == null
    fun setToolbarMinimized(minimized: Boolean) {
        toolbarMinimized = minimized
        preferences.edit().putBoolean("toolbar_minimized", minimized).apply()
    }

    fun finishEditor(save: Boolean) {
        if (save && editingControls) {
            writeMobileHudPositions(preferences, draftPositions)
            positions = draftPositions
            writeMobileHudStyle(preferences, draftStyle)
            savedStyle = draftStyle
        }
        controls.closeHudEditor(save)
    }

    BackHandler(enabled = editor != null) { finishEditor(save = !editingControls) }

    fun composeMessage() {
        controls.setChatActive(true)
        controls.showChatKeyboard(true)
    }

    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val tabletDensity = if (LocalConfiguration.current.usesTabletLayout) density.density else null
    // XServerScreen pads both the renderer and overlay for visible system bars.
    val insets = WindowInsets.safeDrawing.exclude(WindowInsets.systemBars)
    val left = insets.getLeft(density, direction).toFloat()
    val right = insets.getRight(density, direction).toFloat()
    val top = insets.getTop(density).toFloat()
    val bottom = insets.getBottom(density).toFloat()
    val topMargin = with(density) { 5.dp.toPx() }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var toolbar by remember { mutableStateOf(IntSize.Zero) }
    var overlayTop by remember(chatFullscreen) { mutableFloatStateOf(Float.NaN) }
    var composerTop by remember(chatFullscreen) { mutableFloatStateOf(Float.NaN) }
    var lastChatHeight by remember(chatFullscreen) { mutableIntStateOf(-1) }
    LaunchedEffect(chatFullscreen, composerTop, overlayTop, viewport) {
        if (!chatFullscreen || !composerTop.isFinite() || !overlayTop.isFinite() || viewport.height <= 0) return@LaunchedEffect
        // Coalesce composer changes before resizing the game's chat history.
        delay(40)
        val bounds = gameSurfaceBounds()
        val gameHeight = bounds?.height()?.takeIf { it > 0f } ?: viewport.height.toFloat()
        val gameTop = bounds?.top ?: 0f
        val bottom = ((composerTop - overlayTop - gameTop) / gameHeight * 1000f).roundToInt().coerceIn(0, 1000)
        if (bottom != lastChatHeight && controls.transferChat("h" + bottom.toString().padStart(4, '0'), receiver::typeText)) {
            lastChatHeight = bottom
        }
    }

    val chatPosition = if (chatFullscreen) Modifier.onGloballyPositioned { overlayTop = it.positionInWindow().y } else Modifier
    Box(Modifier.matchParentSize().onSizeChanged { viewport = it }.then(chatPosition)) {
        if (controls.savingArc) {
            Box(
                Modifier.align(Alignment.Center).fillMaxWidth(.66f).fillMaxHeight(.48f)
                    .background(Color(0xFF191610), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.mobile_arc_saving), color = overlayText)
            }
            return@Box
        }
        if (chatFullscreen || chatting) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(.95f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(bottom = 6.dp),
            ) {
                MobileFullscreenChatInput(
                    modifier = Modifier.onGloballyPositioned { composerTop = it.positionInWindow().y },
                    keyboardVisible = controls.chatKeyboardVisible,
                    onKeyboardVisibility = controls::showChatKeyboard,
                    clipboardText = receiver::clipboardText,
                    onFocusChanged = controls::focusChatComposer,
                    onSend = { packet -> controls.transferChat(packet, receiver::typeText) },
                    onClose = { if (chatFullscreen) controls.showChatFullscreen(false) else controls.closeChat() },
                )
            }
            return@Box
        }
        if (controls.guestKeyboardVisible) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(.95f).safeDrawingPadding(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF151E2B),
            ) {
                Column {
                    IconButton(onClick = { controls.showGuestKeyboard(false) }, modifier = Modifier.align(Alignment.End)) {
                        Icon(Icons.Filled.KeyboardHide, stringResource(R.string.mobile_keyboard_hide))
                    }
                    InlineKeyboard(
                        onText = receiver::typeText,
                        allowGerman = false,
                        showTab = true,
                        onKey = { key ->
                            when (key) {
                                InlineKey.BACKSPACE -> controls.tap(XKeycode.KEY_BKSP)
                                InlineKey.ENTER -> controls.tap(XKeycode.KEY_ENTER)
                                InlineKey.PASTE -> receiver.pasteFromClipboard()
                                InlineKey.LEFT -> controls.tap(XKeycode.KEY_LEFT)
                                InlineKey.RIGHT -> controls.tap(XKeycode.KEY_RIGHT)
                                InlineKey.TAB -> controls.tap(XKeycode.KEY_TAB)
                            }
                        },
                    )
                }
            }
            return@Box
        }
        val activePositions = if (editingControls) draftPositions else positions
        val safeArea = Rect(left, top, viewport.width - right, viewport.height - bottom)
        val layout = remember(viewport, safeArea, activePositions, tabletDensity, style.scale) {
            MobileLayout.fit(
                viewport.width.toFloat(), viewport.height.toFloat(), left, right, bottom, top,
                positions = activePositions, tabletDensity = tabletDensity, scale = style.scale,
            )
        }
        val toolbarSize = toolbar
        val defaultToolbar = Rect(
            Offset(safeArea.center.x - toolbarSize.width / 2f, top + topMargin),
            Size(toolbarSize.width.toFloat(), toolbarSize.height.toFloat()),
        )
        val toolbarBounds = safeArea.placeMobileHudElement(defaultToolbar, activePositions[MobileHudElement.Toolbar])

        if (playing && !chatting && !chatFullscreen && editor != MobileHudEditor.Skills && viewport != IntSize.Zero) {
            SideEffect { controls.updateLayout(layout) }
            if (editingControls || !controls.controlsHidden) {
                MobileControlSurface(controls, layout, editingControls, style)
            }
        }

        if (editor != MobileHudEditor.Skills && !chatting && !chatFullscreen) {
            val toolbarModifier = if (playing && !chatting && !chatFullscreen && safeArea.width > 0f) {
                Modifier.align(Alignment.TopCenter)
                    .absoluteOffset {
                        val centeredLeft = (viewport.width - toolbarSize.width) / 2f
                        IntOffset((toolbarBounds.left - centeredLeft).roundToInt(), toolbarBounds.top.roundToInt())
                    }
                    .widthIn(max = with(density) { safeArea.width.toDp() })
                    .onSizeChanged { toolbar = it }
            } else {
                Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 5.dp)
                    .onSizeChanged { if (!compactToolbar) toolbar = it }
            }
            Surface(
                modifier = toolbarModifier.hudOpacity(if (playing) style.opacity else 1f),
                border = BorderStroke(1.dp, if (editingControls) overlayAccent else overlayBorder),
                color = overlayBackground,
                contentColor = overlayText,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 3.dp,
            ) {
                if (compactToolbar) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { setToolbarMinimized(false) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.mobile_expand_toolbar), tint = overlayAccent)
                        }
                    }
                    return@Surface
                }
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (playing) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val enabled = !editingControls
                            ToolbarAction(R.string.mobile_character, Icons.Filled.Person, enabled) {
                                controls.tap(XKeycode.KEY_F3, modified = true)
                            }
                            ToolbarAction(R.string.mobile_bags, Icons.Filled.Backpack, enabled) {
                                controls.tap(XKeycode.KEY_F9, modified = true)
                            }
                            ToolbarAction(R.string.mobile_map, Icons.Filled.Map, enabled) {
                                controls.tap(XKeycode.KEY_F11, modified = true)
                            }
                            ToolbarAction(R.string.mobile_quests, Icons.Filled.Assignment, enabled) {
                                controls.tap(XKeycode.KEY_F5, modified = true)
                            }
                            ToolbarAction(R.string.mobile_spellbook, Icons.Filled.AutoStories, enabled) {
                                controls.tap(XKeycode.KEY_F6, modified = true)
                            }
                            ToolbarAction(R.string.mobile_talents, Icons.Filled.AccountTree, enabled) {
                                controls.tap(XKeycode.KEY_F4, modified = true)
                            }
                            ToolbarAction(R.string.mobile_professions, Icons.Filled.Construction, enabled) {
                                controls.tap(XKeycode.KEY_INSERT, modified = true)
                            }
                            Box {
                                ToolbarAction(R.string.mobile_social, Icons.Filled.Groups, enabled) { showSocial = true }
                                DropdownMenu(expanded = showSocial, onDismissRequest = { showSocial = false }) {
                                    for ((label, key) in socialShortcuts) {
                                        DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                                            showSocial = false
                                            controls.tap(key, modified = true)
                                        })
                                    }
                                }
                            }
                        }
                    } else {
                        ToolbarText(R.string.keyboard, Icons.Filled.Keyboard) { controls.showGuestKeyboard(true) }
                        ToolbarText(R.string.mobile_paste, Icons.Filled.ContentPaste) { receiver.pasteFromClipboard() }
                    }

                    if (loginFailed && !playing && canPlayWithTouch) {
                        ToolbarText(R.string.mobile_retry_browser_login, accent = true, onClick = onRetryBrowserLogin)
                    }
                    if (canPlayWithTouch && !playing) {
                        ToolbarText(
                            R.string.mobile_play_controls,
                            icon = Icons.Filled.SportsEsports,
                            accent = true,
                        ) {
                            receiver.hideKeyboard()
                            controls.togglePlaying()
                        }
                    }

                    if (!chatting && !chatFullscreen && editor == null) {
                        IconButton(onClick = { setToolbarMinimized(true) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.mobile_collapse_toolbar))
                        }
                    }

                    if (!chatting && !chatFullscreen) Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(44.dp), enabled = !editingControls) {
                            Icon(Icons.Filled.MoreVert, stringResource(R.string.mobile_more))
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            if (loginFailed && !playing && !canPlayWithTouch) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.mobile_retry_browser_login)) }, onClick = {
                                    showMenu = false
                                    onRetryBrowserLogin()
                                })
                            }
                            if (playing) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.mobile_edit_layout)) }, onClick = {
                                    showMenu = false
                                    draftPositions = positions
                                    draftStyle = savedStyle
                                    controls.openHudEditor(MobileHudEditor.Controls)
                                })
                                DropdownMenuItem(text = { Text(stringResource(R.string.mobile_arrange_skills)) }, onClick = {
                                    showMenu = false
                                    controls.openHudEditor(MobileHudEditor.Skills)
                                })
                                DropdownMenuItem(text = { Text(stringResource(R.string.mobile_collections)) }, onClick = {
                                    showMenu = false
                                    controls.tap(XKeycode.KEY_DEL, modified = true)
                                })
                                val hidden = controls.hiddenByPlayer
                                val hideLabel = if (hidden) R.string.mobile_show_controls else R.string.mobile_hide_controls
                                DropdownMenuItem(text = { Text(stringResource(hideLabel)) }, onClick = {
                                    showMenu = false
                                    controls.hideControls(!hidden)
                                    preferences.edit().putBoolean("hide_controls", !hidden).apply()
                                })
                                DropdownMenuItem(text = { Text(stringResource(R.string.mobile_camera_sensitivity)) }, onClick = {
                                    showMenu = false
                                    showSensitivity = true
                                })
                                DropdownMenuItem(text = { Text(stringResource(R.string.mobile_login_controls)) }, onClick = {
                                    showMenu = false
                                    controls.togglePlaying()
                                    receiver.hideKeyboard()
                                })
                            }
                            DropdownMenuItem(text = { Text(stringResource(R.string.mobile_game_menu)) }, onClick = {
                                showMenu = false
                                controls.tap(XKeycode.KEY_ESC)
                            })
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.mobile_frame_rate)) },
                                trailingIcon = {
                                    if (frameRate.chosen > 0) Text(stringResource(R.string.mobile_frame_rate_value, frameRate.chosen))
                                },
                                onClick = {
                                    showMenu = false
                                    showFrameRate = true
                                },
                            )
                            if (fullscreen != null) {
                                val action = if (fullscreen) R.string.mobile_exit_fullscreen else R.string.mobile_enter_fullscreen
                                DropdownMenuItem(text = { Text(stringResource(action)) }, onClick = {
                                    showMenu = false
                                    onToggleFullscreen()
                                })
                            }
                            DropdownMenuItem(text = { Text(stringResource(R.string.mobile_hide_touch_overlay)) }, onClick = {
                                showMenu = false
                                controls.toggleOverlayHidden(context)
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.mobile_diagnostics)) }, onClick = {
                                showMenu = false
                                showDiagnostics = true
                            })
                        }
                    }
                }
            }
        }

        if (playing && editor == null && !safeArea.isEmpty) {
            val gameWidth = viewport.width.toFloat()
            val gameHeight = viewport.height.toFloat()
            // Match the managed dock in ForeverTouchChat.lua and stay inside safe areas.
            val end = minOf(gameWidth * .28f, gameHeight * .34f) + maxOf(gameWidth * .045f, gameHeight * .14f) +
                gameHeight * .01f
            val center = gameHeight * .191f
            val height = 40.dp
            val halfHeight = with(density) { height.toPx() / 2 }
            val x = maxOf(end, right)
            val y = maxOf(center - halfHeight, top)
            Surface(
                modifier = Modifier.align(Alignment.TopEnd)
                    .absoluteOffset { IntOffset(-x.roundToInt(), y.roundToInt()) }
                    .widthIn(max = with(density) { (gameWidth - x - left).coerceAtLeast(0f).toDp() })
                    .hudOpacity(style.opacity),
                color = overlayBackground.copy(alpha = .55f),
                contentColor = overlayText,
                border = BorderStroke(1.dp, overlayBorder.copy(alpha = .4f)),
                shape = RoundedCornerShape(22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChatDockButton(R.string.mobile_chat, Icons.Filled.Edit, compact = true, onClick = ::composeMessage)
                    ChatDockButton(R.string.mobile_chat_fullscreen, Icons.Filled.Fullscreen, compact = true) {
                        controls.showChatFullscreen(true)
                    }
                }
            }
        }

        if (browserConnectionStalled && !playing && !compactToolbar && toolbar.height > 0) {
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding()
                    .padding(top = with(density) { toolbar.height.toDp() } + 9.dp),
                border = BorderStroke(1.dp, overlayBorder),
                color = overlayBackground,
                shape = RoundedCornerShape(16.dp),
            ) {
                ToolbarText(R.string.mobile_check_connection, accent = true) { showDiagnostics = true }
            }
        }

        if (editingControls && !safeArea.isEmpty) {
            val elements = mapOf(
                MobileHudElement.Movement to layout.stick,
                MobileHudElement.Camera to layout.camera,
                MobileHudElement.Toolbar to toolbarBounds,
            ) + layout.shortcuts.mapKeys { it.key.element }
            MobileHudDragLayer(elements, safeArea) { element, position ->
                draftPositions = draftPositions + (element to position)
            }
        }
        if (editor != null) {
            MobileHudEditorBar(
                editor = editor,
                style = draftStyle,
                onStyle = { draftStyle = it },
                onReset = {
                    if (editingControls) {
                        draftPositions = emptyMap()
                        draftStyle = MobileHudStyle()
                    } else {
                        controls.resetSkillsEditor()
                    }
                },
                onCancel = { finishEditor(save = false) },
                onSave = { finishEditor(save = true) },
            )
        }
    }

    if (showDiagnostics) {
        MobileDiagnosticsDialog(onRetryBrowserLogin.takeIf { browserConnectionStalled && !playing }) {
            showDiagnostics = false
        }
    }
    if (showFrameRate) MobileFrameRateDialog(frameRate) { showFrameRate = false }
    if (showSensitivity) {
        AlertDialog(
            onDismissRequest = { showSensitivity = false },
            title = { Text(stringResource(R.string.mobile_camera_sensitivity)) },
            text = {
                Column {
                    Text("${(sensitivity * 100).roundToInt()} %")
                    Slider(
                        value = sensitivity,
                        onValueChange = { sensitivity = it },
                        onValueChangeFinished = { preferences.edit().putFloat("camera_sensitivity", sensitivity).apply() },
                        valueRange = .55f..1.8f,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSensitivity = false }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    sensitivity = 1f
                    preferences.edit().remove("camera_sensitivity").apply()
                }) { Text(stringResource(R.string.mobile_reset)) }
            },
        )
    }
}

@Composable
private fun ChatDockButton(label: Int, icon: ImageVector, compact: Boolean = false, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(if (compact) 40.dp else 44.dp)) {
        Icon(icon, stringResource(label), modifier = Modifier.size(if (compact) 18.dp else 19.dp))
    }
}

/** Fades a control without an offscreen buffer, which a screen-sized layer would otherwise need for every frame. */
private fun Modifier.hudOpacity(opacity: Float) =
    if (opacity >= 1f) this else graphicsLayer {
        alpha = opacity
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }

@Composable
private fun ToolbarAction(label: Int, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = overlayText,
            disabledContentColor = overlayText.copy(alpha = .74f),
        ),
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, modifier = Modifier.size(21.dp), tint = overlayAccent)
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun ToolbarText(
    label: Int,
    icon: ImageVector? = null,
    accent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (accent) overlayAccent else overlayText,
            disabledContentColor = overlayText.copy(alpha = .74f),
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
private fun BoxScope.MobileHudEditorBar(
    editor: MobileHudEditor,
    style: MobileHudStyle,
    onStyle: (MobileHudStyle) -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        // The skill arcs fill the middle, but the controls sit along the bottom edge.
        modifier = Modifier
            .align(if (editor == MobileHudEditor.Controls) Alignment.Center else Alignment.BottomCenter)
            .safeDrawingPadding()
            .padding(bottom = 6.dp),
        color = overlayBackground,
        border = BorderStroke(1.dp, overlayBorder),
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 3.dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(
                    if (editor == MobileHudEditor.Controls) R.string.mobile_edit_layout_hint
                    else R.string.mobile_edit_skills_hint,
                ),
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = overlayText,
            )
            if (editor == MobileHudEditor.Controls) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(horizontal = 12.dp)) {
                    HudSlider(R.string.mobile_hud_size, style.scale, HUD_SCALE_RANGE) { onStyle(style.copy(scale = it)) }
                    HudSlider(R.string.mobile_hud_opacity, style.opacity, HUD_OPACITY_RANGE) {
                        onStyle(style.copy(opacity = it))
                    }
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                ToolbarText(R.string.mobile_layout_default, onClick = onReset)
                val skills = editor == MobileHudEditor.Skills
                ToolbarText(if (skills) R.string.mobile_layout_discard else android.R.string.cancel, onClick = onCancel)
                ToolbarText(if (skills) R.string.mobile_layout_done else R.string.mobile_layout_save, accent = true, onClick = onSave)
            }
        }
    }
}

@Composable
private fun HudSlider(label: Int, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val name = stringResource(label)
    Column(Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "$name · ${(value * 100).roundToInt()} %",
            modifier = Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = overlayText,
        )
        Slider(
            value = value,
            onValueChange = { onChange((it * 20).roundToInt() / 20f) },
            valueRange = range,
            modifier = Modifier.height(32.dp).semantics { contentDescription = name },
            colors = SliderDefaults.colors(
                thumbColor = overlayAccent,
                activeTrackColor = overlayAccent,
                inactiveTrackColor = overlayBorder.copy(alpha = .4f),
            ),
        )
    }
}

@Composable
private fun BoxScope.MobileHudDragLayer(
    elements: Map<MobileHudElement, Rect>,
    safeArea: Rect,
    onMove: (MobileHudElement, Offset) -> Unit,
) {
    val current by rememberUpdatedState(elements)
    val move by rememberUpdatedState(onMove)
    Box(Modifier.matchParentSize().pointerInput(safeArea) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            val element = current.entries.firstOrNull { (_, bounds) -> bounds.contains(down.position) }
                ?: return@awaitEachGesture
            drag(down.id) { change ->
                val center = element.value.center + (change.position - down.position)
                val position = safeArea.mobileHudPosition(element.value, center)
                val moved = safeArea.placeMobileHudElement(element.value, position)
                if (current.none { (other, bounds) -> other != element.key && moved.overlaps(bounds) }) {
                    move(element.key, position)
                }
                change.consume()
            }
        }
    })
}

@Composable
private fun BoxScope.MobileControlSurface(
    controls: MobileTouchControls,
    layout: MobileLayout,
    editing: Boolean,
    hudStyle: MobileHudStyle,
) {
    val measurer = rememberTextMeasurer()
    val cameraLabel = stringResource(R.string.mobile_camera)
    val jumpLabel = stringResource(R.string.mobile_jump)
    val targetLabel = stringResource(R.string.mobile_target)
    val interactLabel = stringResource(R.string.mobile_interact)
    val autoRunLabel = stringResource(R.string.mobile_auto_run)
    // Measured once per label set: the canvas redraws for every stick movement, which should only move shapes.
    // Labels shrink with small controls so that they stay inside, and keep their size on large ones.
    val textScale = minOf(1f, hudStyle.scale)
    val shortcutText = remember(measurer, textScale, jumpLabel, targetLabel, interactLabel) {
        val style = TextStyle(color = overlayText, fontSize = 12.sp * textScale, textAlign = TextAlign.Center)
        mapOf(
            MobileShortcut.Jump to measurer.measure(jumpLabel, style.copy(fontSize = 11.sp * textScale)),
            MobileShortcut.Target to measurer.measure(targetLabel, style),
            MobileShortcut.Interact to measurer.measure(interactLabel, style),
        )
    }
    val cameraText = remember(measurer, textScale, cameraLabel) {
        measurer.measure(cameraLabel, TextStyle(color = overlayText.copy(alpha = .84f), fontSize = 11.sp * textScale))
    }
    val autoRunText = remember(measurer, textScale, autoRunLabel) {
        measurer.measure(autoRunLabel, TextStyle(color = overlayAccent, fontSize = 11.sp * textScale))
    }
    val upIcon = rememberVectorPainter(Icons.Filled.KeyboardDoubleArrowUp)
    val cameraIcon = rememberVectorPainter(Icons.Filled.ControlCamera)

    Canvas(Modifier.matchParentSize().hudOpacity(hudStyle.opacity)) {
        if (layout.stick.width <= 0f) return@Canvas
        val outline = Stroke(1.5.dp.toPx())
        val rim = if (editing) overlayAccent else overlayBorder
        drawStick(controls, layout, rim, outline, upIcon, autoRunText)

        val pressed = controls.pressedShortcuts
        for ((shortcut, bounds) in layout.shortcuts) {
            val down = shortcut in pressed
            drawButton(bounds, CornerRadius(bounds.height / 2f), if (down) overlayAccent else rim, outline, down)
            val text = shortcutText.getValue(shortcut)
            if (shortcut == MobileShortcut.Jump) {
                drawIconAndLabel(upIcon, text, bounds, 22.dp.toPx() * textScale)
            } else {
                drawText(text, topLeft = bounds.center - Offset(text.size.width / 2f, text.size.height / 2f))
            }
        }

        val cameraCorner = CornerRadius(layout.camera.height * .36f)
        drawRoundRect(
            overlayBackground.copy(alpha = if (controls.cameraHeld) .32f else .19f),
            topLeft = layout.camera.topLeft,
            size = layout.camera.size,
            cornerRadius = cameraCorner,
        )
        drawIconAndLabel(cameraIcon, cameraText, layout.camera, 20.dp.toPx() * textScale)
        drawRoundRect(
            if (controls.cameraHeld) overlayAccent else rim,
            topLeft = layout.camera.topLeft,
            size = layout.camera.size,
            cornerRadius = cameraCorner,
            style = if (controls.cameraHeld || editing) outline else Stroke(
                width = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
            ),
        )
    }
}

private fun DrawScope.drawStick(
    controls: MobileTouchControls,
    layout: MobileLayout,
    rim: Color,
    outline: Stroke,
    upIcon: Painter,
    autoRunText: TextLayoutResult,
) {
    val radius = layout.stick.width / 2f
    val zone = layout.stickZone
    // The base follows the thumb within the stick's touch area, so a slightly missed touch still feels centered.
    val center = controls.stickAnchor?.let {
        val inset = radius * .70f
        val bounds = if (zone.width > inset * 2f && zone.height > inset * 2f) zone else layout.stick
        Offset(
            it.x.coerceIn(bounds.left + inset, bounds.right - inset),
            it.y.coerceIn(bounds.top + inset, bounds.bottom - inset),
        )
    } ?: layout.stick.center
    val active = controls.stickAnchor != null
    val running = controls.autoRun
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0x861A140D), Color(0xC21D1911)), center, radius),
        radius = radius,
        center = center,
        alpha = if (active) 1f else .86f,
    )
    drawCircle(if (active || running) overlayAccent.copy(alpha = .9f) else rim, radius, center, style = outline)
    drawCircle(rim.copy(alpha = .28f), radius * .88f, center, style = outline)

    val knobRadius = radius * .36f
    val position = if (running) Offset(0f, -1f) else controls.stickPosition
    val knob = center + position * (radius * .53f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFF7DFA9), Color(0xFFC9A05A)),
            knob - Offset(knobRadius * .3f, knobRadius * .4f),
            knobRadius * 1.5f,
        ),
        radius = knobRadius,
        center = knob,
        alpha = if (active || running) .95f else .78f,
    )
    if (running) {
        drawIcon(upIcon, knob, knobRadius * 1.5f, Color(0xFF2A2114))
        drawText(autoRunText, topLeft = center + Offset(-autoRunText.size.width / 2f, radius * .28f))
    }

    // While the thumb pushes past the rim, show where lifting it locks the run.
    val ready = controls.autoRunReady
    if (active && (ready || controls.stickPosition.y < -.9f)) {
        val lock = center - Offset(0f, layout.stick.width * AUTO_RUN_REACH)
        drawCircle(overlayBackground.copy(alpha = if (ready) .92f else .6f), radius * .4f, lock)
        drawCircle(if (ready) overlayAccent else rim, radius * .4f, lock, style = outline)
        drawIcon(upIcon, lock, radius * .5f, overlayAccent.copy(alpha = if (ready) 1f else .7f))
    }
}

private fun DrawScope.drawButton(bounds: Rect, corner: CornerRadius, rim: Color, outline: Stroke, down: Boolean) {
    val colors = if (down) {
        listOf(overlayAccent.copy(alpha = .34f), overlayAccent.copy(alpha = .52f))
    } else {
        listOf(Color(0xC2322A1D), Color(0xCC15120C))
    }
    drawRoundRect(
        Brush.verticalGradient(colors, bounds.top, bounds.bottom),
        topLeft = bounds.topLeft,
        size = bounds.size,
        cornerRadius = corner,
    )
    drawRoundRect(rim, topLeft = bounds.topLeft, size = bounds.size, cornerRadius = corner, style = outline)
}

private fun DrawScope.drawIcon(icon: Painter, center: Offset, size: Float, tint: Color) {
    translate(center.x - size / 2f, center.y - size / 2f) {
        with(icon) { draw(Size(size, size), colorFilter = ColorFilter.tint(tint)) }
    }
}

private fun DrawScope.drawIconAndLabel(icon: Painter, label: TextLayoutResult, bounds: Rect, iconSize: Float) {
    val top = bounds.center.y - (iconSize + label.size.height) / 2f
    drawIcon(icon, Offset(bounds.center.x, top + iconSize / 2f), iconSize, overlayAccent)
    drawText(label, topLeft = Offset(bounds.center.x - label.size.width / 2f, top + iconSize))
}
