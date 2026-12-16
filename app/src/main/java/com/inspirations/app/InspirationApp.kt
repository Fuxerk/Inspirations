package com.inspirations.app

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.inspirations.app.data.AppData
import com.inspirations.app.data.CounterItem
import com.inspirations.app.data.DiaryEntry
import com.inspirations.app.data.DoubanLinks
import com.inspirations.app.data.DoubanSession
import com.inspirations.app.data.MediaDisplay
import com.inspirations.app.data.MediaEntry
import com.inspirations.app.data.ThemeMode
import com.inspirations.app.data.TodoItem
import com.inspirations.app.ui.components.AppTab
import com.inspirations.app.ui.components.FloatingNavBar
import com.inspirations.app.ui.components.InspoBackground
import com.inspirations.app.ui.components.tapHapticFeedback
import com.inspirations.app.ui.screens.CounterEditor
import com.inspirations.app.ui.screens.CounterScreen
import com.inspirations.app.ui.screens.DiaryDetailScreen
import com.inspirations.app.ui.screens.DiaryEditor
import com.inspirations.app.ui.screens.DiaryScreen
import com.inspirations.app.ui.screens.MediaComposerSheet
import com.inspirations.app.ui.screens.MediaDetailScreen
import com.inspirations.app.ui.screens.MediaScreen
import com.inspirations.app.ui.screens.QuickComposerKind
import com.inspirations.app.ui.screens.QuickComposerSheet
import com.inspirations.app.ui.screens.QuickComposerSubmission
import com.inspirations.app.ui.screens.RecycleBinScreen
import com.inspirations.app.ui.screens.SearchFilter
import com.inspirations.app.ui.screens.SearchScreen
import com.inspirations.app.ui.screens.SettingsScreen
import com.inspirations.app.ui.screens.StatsScreen
import com.inspirations.app.ui.screens.TodoEditor
import com.inspirations.app.ui.screens.TodoScreen
import com.inspirations.app.ui.theme.InspirationTheme
import com.inspirations.app.ui.theme.LocalInspoPalette
import com.inspirations.app.ui.theme.Motion
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.inspirations.app.util.MemoryItem
import com.inspirations.app.util.TagUsage

private const val STATUS_BAR_SCROLL_THRESHOLD = 12f

private sealed interface Overlay {
    data object Search : Overlay
    data object Settings : Overlay
    data object Trash : Overlay
    data class DiaryDetail(val id: String) : Overlay
    data class DiaryEdit(val id: String?, val initialDate: String? = null) : Overlay
    data class MediaDetail(val id: String) : Overlay
    data class TodoEdit(val id: String?) : Overlay
    data class CounterEdit(val id: String?) : Overlay
}

private fun defaultSearchFilterFor(tab: AppTab): SearchFilter = when (tab) {
    AppTab.DIARY -> SearchFilter.DIARY
    AppTab.MEDIA -> SearchFilter.MEDIA
    AppTab.TODO -> SearchFilter.TODO
    AppTab.COUNTER -> SearchFilter.COUNTER
    AppTab.STATS -> SearchFilter.ALL
}

@Composable
fun InspirationApp(viewModel: AppViewModel = viewModel()) {
    val data = viewModel.data
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (data.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    InspirationTheme(darkTheme = darkTheme) {
        val palette = LocalInspoPalette.current
        val view = LocalView.current
        val context = LocalContext.current

        SideEffect {
            val window = (context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }

        // 页面向下滚动时隐藏系统状态栏，向上滚动或切换页面 / 打开浮层时恢复
        val statusBarHidden = remember { mutableStateOf(false) }
        val statusBarScrollAccumulator = remember { mutableFloatStateOf(0f) }
        val statusBarScrollConnection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val dy = available.y
                    if (dy == 0f) return Offset.Zero
                    val acc = statusBarScrollAccumulator.floatValue
                    if (dy < 0f) {
                        val next = if (acc <= 0f) acc + dy else dy
                        if (!statusBarHidden.value && next < -STATUS_BAR_SCROLL_THRESHOLD) {
                            statusBarHidden.value = true
                            statusBarScrollAccumulator.floatValue = 0f
                        } else {
                            statusBarScrollAccumulator.floatValue = next
                        }
                    } else {
                        val next = if (acc >= 0f) acc + dy else dy
                        if (statusBarHidden.value && next > STATUS_BAR_SCROLL_THRESHOLD) {
                            statusBarHidden.value = false
                            statusBarScrollAccumulator.floatValue = 0f
                        } else {
                            statusBarScrollAccumulator.floatValue = next
                        }
                    }
                    return Offset.Zero
                }
            }
        }
        LaunchedEffect(statusBarHidden.value) {
            val window = (context as? Activity)?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (statusBarHidden.value) {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        DisposableEffect(Unit) {
            onDispose {
                val window = (context as? Activity)?.window
                if (window != null) {
                    WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.statusBars())
                }
            }
        }

        var selectedTab by rememberSaveable { mutableStateOf(AppTab.DIARY) }
        val overlays = remember { mutableStateListOf<Overlay>() }
        var composerKind by remember { mutableStateOf<QuickComposerKind?>(null) }
        var mediaComposerOpen by remember { mutableStateOf(false) }
        var mediaLoginTick by remember { mutableIntStateOf(0) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var searchFilterName by rememberSaveable { mutableStateOf(SearchFilter.ALL.name) }
        val searchFilter = remember(searchFilterName) {
            runCatching { SearchFilter.valueOf(searchFilterName) }.getOrDefault(SearchFilter.ALL)
        }

        // 启动时若已开启自动写日记，自动打开新建日记输入面板，由用户自己填写内容
        LaunchedEffect(Unit) {
            if (viewModel.consumeAutoDiaryLaunchPrompt()) {
                selectedTab = AppTab.DIARY
                composerKind = QuickComposerKind.DIARY
            }
        }

        val diaryListState = rememberLazyListState()
        val mediaListState = rememberLazyListState()
        val todoListState = rememberLazyListState()
        val counterListState = rememberLazyListState()
        val statsListState = rememberLazyListState()
        val diaryTagHistory = remember(data.diaries) {
            TagUsage.orderedDiaryTags(data.diaries)
        }

        fun push(overlay: Overlay) {
            overlays.add(overlay)
        }

        fun pop() {
            if (overlays.isNotEmpty()) overlays.removeAt(overlays.lastIndex)
        }

        fun openSearch() {
            searchQuery = ""
            searchFilterName = defaultSearchFilterFor(selectedTab).name
            push(Overlay.Search)
        }

        fun openDoubanSubject(entry: MediaEntry) {
            DoubanLinks.open(context, entry.type, entry.doubanId)
        }

        BackHandler(enabled = overlays.isNotEmpty()) { pop() }
        BackHandler(enabled = overlays.isEmpty() && selectedTab != AppTab.DIARY) {
            selectedTab = AppTab.DIARY
        }

        val overlayTop = overlays.lastOrNull()

        LaunchedEffect(selectedTab, overlayTop, composerKind, mediaComposerOpen) {
            statusBarHidden.value = false
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .tapHapticFeedback()
                .nestedScroll(statusBarScrollConnection)
        ) {
            MainContent(
                data = data,
                selectedTab = selectedTab,
                diaryListState = diaryListState,
                mediaListState = mediaListState,
                todoListState = todoListState,
                counterListState = counterListState,
                statsListState = statsListState,
                mediaLoginTick = mediaLoginTick,
                onSelectTab = { selectedTab = it },
                onOpenSearch = { openSearch() },
                onActionClick = {
                    // 右下角按钮跟随当前页面：记录页与书影音游弹出底部输入面板；统计页进入设置
                    when (selectedTab) {
                        AppTab.DIARY -> composerKind = QuickComposerKind.DIARY
                        AppTab.MEDIA -> mediaComposerOpen = true
                        AppTab.TODO -> composerKind = QuickComposerKind.TODO
                        AppTab.COUNTER -> composerKind = QuickComposerKind.COUNTER
                        AppTab.STATS -> push(Overlay.Settings)
                    }
                },
                onOpenDiary = { push(Overlay.DiaryDetail(it.id)) },
                onEditDiary = { push(Overlay.DiaryEdit(it.id)) },
                onDeleteDiary = { id -> viewModel.deleteDiary(id) },
                onOpenMemory = { item ->
                    when {
                        item.id.startsWith("diary-") -> push(Overlay.DiaryDetail(item.id.removePrefix("diary-")))
                        item.id.startsWith("media-") -> push(Overlay.MediaDetail(item.id.removePrefix("media-")))
                        item.id.startsWith("todo-") -> push(Overlay.TodoEdit(item.id.removePrefix("todo-")))
                        item.id.startsWith("counter-") -> push(Overlay.CounterEdit(item.id.removePrefix("counter-")))
                    }
                },
                onAddDiaryComment = { id, text -> viewModel.addDiaryComment(id, text) },
                onDeleteDiaryComment = { id, commentId -> viewModel.deleteDiaryComment(id, commentId) },
                onEditTodo = { push(Overlay.TodoEdit(it.id)) },
                onDeleteTodo = { id -> viewModel.deleteTodo(id) },
                onToggleTodo = { id -> viewModel.toggleTodo(id) },
                onEditCounter = { push(Overlay.CounterEdit(it.id)) },
                onDeleteCounter = { id -> viewModel.deleteCounter(id) },
                onNewMedia = { mediaComposerOpen = true },
                onOpenMedia = { push(Overlay.MediaDetail(it.id)) },
                onIncrementCounter = { id, amount -> viewModel.incrementCounter(id, amount) },
                onUndoTodayCounter = { id -> viewModel.undoTodayCounter(id) },
                doubanSession = viewModel.doubanSession,
                onDoubanLogin = { cookie -> viewModel.loginDoubanWithCookie(cookie) },
                onDoubanLogout = { viewModel.logoutDouban() },
                onRefreshDouban = { force -> viewModel.refreshDoubanCollections(force) },
                semanticsHidden = overlayTop != null
            )

            AnimatedContent(
                targetState = overlayTop,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val enter = tween<Float>(durationMillis = Motion.FastMs, easing = Motion.EaseOut)
                    val exit = tween<Float>(durationMillis = Motion.ExitMs, easing = Motion.EaseOut)
                    if (targetState != null) {
                        (fadeIn(enter) + scaleIn(initialScale = 0.985f, animationSpec = enter)) togetherWith
                            fadeOut(exit)
                    } else {
                        fadeIn(exit) togetherWith fadeOut(exit)
                    }
                },
                label = "overlayContent"
            ) { overlay ->
                if (overlay == null) {
                    Box(modifier = Modifier.fillMaxSize())
                } else {
                    val blockerInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = blockerInteraction,
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        when (overlay) {
                            Overlay.Search -> SearchScreen(
                                data = data,
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                filter = searchFilter,
                                onFilterChange = { searchFilterName = it.name },
                                onBack = { pop() },
                                onOpenDiary = { push(Overlay.DiaryDetail(it.id)) },
                                onOpenMedia = { push(Overlay.MediaDetail(it.id)) },
                                onEditTodo = { push(Overlay.TodoEdit(it.id)) },
                                onEditCounter = { push(Overlay.CounterEdit(it.id)) }
                            )

                            Overlay.Settings -> SettingsScreen(
                                data = data,
                                currentDark = darkTheme,
                                onBack = { pop() },
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetAutoDiaryOnLaunch = { enabled -> viewModel.setAutoDiaryOnLaunch(enabled) },
                                onExport = { uri -> viewModel.exportBackup(uri) },
                                onReadBackup = { uri -> viewModel.readBackup(uri) },
                                onApplyImport = { imported -> viewModel.applyImportedData(imported) },
                                onDiscardImport = { viewModel.discardPendingImport() },
                                onClearAll = { viewModel.clearAll() },
                                onOpenTrash = { push(Overlay.Trash) }
                            )

                            Overlay.Trash -> RecycleBinScreen(
                                data = data,
                                onBack = { pop() },
                                onRestore = { id -> viewModel.restoreTrash(id) },
                                onDeleteForever = { id -> viewModel.deleteTrashForever(id) },
                                onEmptyTrash = { viewModel.emptyTrash() },
                                onPurgeExpired = { viewModel.purgeExpiredTrash() }
                            )

                            is Overlay.DiaryDetail -> {
                                val entry = data.diaries.firstOrNull { it.id == overlay.id }
                                if (entry == null) {
                                    LaunchedEffect(overlay.id) { pop() }
                                } else {
                                    DiaryDetailScreen(
                                        entry = entry,
                                        onBack = { pop() },
                                        onEdit = { push(Overlay.DiaryEdit(entry.id)) }
                                    )
                                }
                            }

                            is Overlay.DiaryEdit -> {
                                val entry = overlay.id?.let { id -> data.diaries.firstOrNull { it.id == id } }
                                if (overlay.id != null && entry == null) {
                                    LaunchedEffect(overlay.id) { pop() }
                                } else {
                                    DiaryEditor(
                                        existing = entry,
                                        initialDate = overlay.initialDate,
                                        tagSuggestions = diaryTagHistory,
                                        onBack = { pop() },
                                        onSave = { saved ->
                                            viewModel.upsertDiary(saved)
                                            pop()
                                        },
                                        onDelete = { id ->
                                            viewModel.deleteDiary(id)
                                            pop()
                                        }
                                    )
                                }
                            }

                            is Overlay.MediaDetail -> {
                                val entry = data.media.firstOrNull { it.id == overlay.id }
                                if (entry == null) {
                                    LaunchedEffect(overlay.id) { pop() }
                                } else {
                                    MediaDetailScreen(
                                        entry = entry,
                                        onBack = { pop() },
                                        onOpenDouban = { openDoubanSubject(entry) },
                                        mediaTerm = MediaDisplay.mediaTerm(data.media),
                                        onSave = { status, rating, review ->
                                            viewModel.updateDoubanInterest(entry.id, status, rating, review)
                                        }
                                    )
                                }
                            }

                            is Overlay.TodoEdit -> {
                                val item = overlay.id?.let { id -> data.todos.firstOrNull { it.id == id } }
                                if (overlay.id != null && item == null) {
                                    LaunchedEffect(overlay.id) { pop() }
                                } else {
                                    TodoEditor(
                                        existing = item,
                                        onBack = { pop() },
                                        onSave = { saved ->
                                            viewModel.upsertTodo(saved)
                                            pop()
                                        },
                                        onDelete = { id ->
                                            viewModel.deleteTodo(id)
                                            pop()
                                        }
                                    )
                                }
                            }

                            is Overlay.CounterEdit -> {
                                val counter = overlay.id?.let { id -> data.counters.firstOrNull { it.id == id } }
                                if (overlay.id != null && counter == null) {
                                    LaunchedEffect(overlay.id) { pop() }
                                } else {
                                    CounterEditor(
                                        existing = counter,
                                        onBack = { pop() },
                                        onSave = { saved ->
                                            viewModel.upsertCounter(saved)
                                            pop()
                                        },
                                        onDelete = { id ->
                                            viewModel.deleteCounter(id)
                                            pop()
                                        },
                                        onClearCheckIns = { id -> viewModel.clearCounterCheckIns(id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        composerKind?.let { kind ->
            QuickComposerSheet(
                kind = kind,
                historyTags = diaryTagHistory,
                onDismiss = { composerKind = null },
                onSubmit = { submission ->
                    when (submission) {
                        is QuickComposerSubmission.Diary ->
                            viewModel.addDiaryFromComposer(
                                title = submission.title,
                                content = submission.content,
                                tags = submission.tags,
                                images = submission.images
                            )

                        is QuickComposerSubmission.Todo ->
                            viewModel.addTodoFromComposer(submission.title, submission.note, submission.priority, submission.dueDate)

                        is QuickComposerSubmission.Counter ->
                            viewModel.addCounterFromComposer(
                                name = submission.name,
                                unit = submission.unit,
                                step = submission.step,
                                goal = submission.goal,
                                icon = submission.icon
                            )
                    }
                    composerKind = null
                }
            )
        }

        if (mediaComposerOpen) {
            MediaComposerSheet(
                sessionName = viewModel.doubanSession?.name,
                onDismiss = { mediaComposerOpen = false },
                onRequestLogin = {
                    mediaComposerOpen = false
                    selectedTab = AppTab.MEDIA
                    mediaLoginTick += 1
                },
                onSearch = { type, query -> viewModel.searchDouban(type, query) },
                onAdd = { type, status, rating, review, item ->
                    viewModel.addDoubanInterest(type, status, item, rating, review)
                },
                mediaTerm = MediaDisplay.mediaTerm(data.media),
                typeCounts = MediaDisplay.typeCounts(data.media, null)
            )
        }
    }
}

@Composable
private fun MainContent(
    data: AppData,
    selectedTab: AppTab,
    diaryListState: androidx.compose.foundation.lazy.LazyListState,
    mediaListState: androidx.compose.foundation.lazy.LazyListState,
    todoListState: androidx.compose.foundation.lazy.LazyListState,
    counterListState: androidx.compose.foundation.lazy.LazyListState,
    statsListState: androidx.compose.foundation.lazy.LazyListState,
    mediaLoginTick: Int,
    onSelectTab: (AppTab) -> Unit,
    onOpenSearch: () -> Unit,
    onActionClick: () -> Unit,
    onOpenDiary: (DiaryEntry) -> Unit,
    onEditDiary: (DiaryEntry) -> Unit,
    onDeleteDiary: (String) -> Unit,
    onOpenMemory: (MemoryItem) -> Unit,
    onAddDiaryComment: (String, String) -> Unit,
    onDeleteDiaryComment: (String, String) -> Unit,
    onEditTodo: (TodoItem) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onToggleTodo: (String) -> Unit,
    onEditCounter: (CounterItem) -> Unit,
    onDeleteCounter: (String) -> Unit,
    onNewMedia: () -> Unit,
    onOpenMedia: (MediaEntry) -> Unit,
    onIncrementCounter: (String, Int) -> Unit,
    onUndoTodayCounter: (String) -> Unit,
    doubanSession: DoubanSession?,
    onDoubanLogin: suspend (String) -> Result<DoubanSession>,
    onDoubanLogout: () -> Unit,
    onRefreshDouban: suspend (Boolean) -> Result<Int>,
    semanticsHidden: Boolean
) {
    val palette = LocalInspoPalette.current

    // 仅通过底部导航切换页面，不再支持左右滑动切页
    val tabs = AppTab.entries
    val pagerPosition: () -> Float = { tabs.indexOf(selectedTab).coerceAtLeast(0).toFloat() }

    val backdrop = rememberLayerBackdrop()
    val rootModifier = if (semanticsHidden) {
        Modifier.fillMaxSize().background(palette.background).clearAndSetSemantics {}
    } else {
        Modifier.fillMaxSize().background(palette.background)
    }

    Box(modifier = rootModifier) {
        // 记录整页内容作为液态玻璃的采样底图
        InspoBackground(modifier = Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (fadeIn(tween(Motion.FastMs, easing = Motion.EaseOut)) +
                        slideInHorizontally(tween(Motion.FastMs, easing = Motion.EaseOut)) { direction * it / 12 }) togetherWith
                        (fadeOut(tween(Motion.ExitMs, easing = Motion.EaseOut)) +
                            slideOutHorizontally(tween(Motion.ExitMs, easing = Motion.EaseOut)) { -direction * it / 12 })
                },
                label = "mainTabTransition",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                AppTab.DIARY -> DiaryScreen(
                    data = data,
                    listState = diaryListState,
                    onSearch = onOpenSearch,
                    onOpenDiary = onOpenDiary,
                    onEditDiary = onEditDiary,
                    onDeleteDiary = onDeleteDiary,
                    onAddComment = onAddDiaryComment,
                    onDeleteComment = onDeleteDiaryComment
                )

                AppTab.MEDIA -> MediaScreen(
                    data = data,
                    listState = mediaListState,
                    doubanSession = doubanSession,
                    loginTick = mediaLoginTick,
                    onSearch = onOpenSearch,
                    onNewMedia = onNewMedia,
                    onOpenMedia = onOpenMedia,
                    onDoubanLogin = onDoubanLogin,
                    onDoubanLogout = onDoubanLogout,
                    onRefreshDouban = onRefreshDouban
                )

                AppTab.TODO -> TodoScreen(
                    data = data,
                    listState = todoListState,
                    onSearch = onOpenSearch,
                    onEditTodo = onEditTodo,
                    onDeleteTodo = onDeleteTodo,
                    onToggleTodo = onToggleTodo
                )

                AppTab.COUNTER -> CounterScreen(
                    data = data,
                    listState = counterListState,
                    onSearch = onOpenSearch,
                    onEditCounter = onEditCounter,
                    onDeleteCounter = onDeleteCounter,
                    onIncrement = onIncrementCounter,
                    onUndoToday = onUndoTodayCounter
                )

                AppTab.STATS -> StatsScreen(
                    data = data,
                    listState = statsListState,
                    onSearch = onOpenSearch,
                    onOpenMemory = onOpenMemory,
                    onAddComment = onAddDiaryComment,
                    onDeleteComment = onDeleteDiaryComment
                )
                }
            }
        }

        FloatingNavBar(
            pagerPosition = pagerPosition,
            onSelectTab = onSelectTab,
            onAction = onActionClick,
            backdrop = backdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 10.dp)
        )
    }
}
