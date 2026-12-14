package com.enddream.atomiclyric

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.cos
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Link
import android.graphics.BitmapFactory
import java.net.HttpURLConnection
import java.net.URL
import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.LocalNavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.window.WindowDialog
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.enddream.atomiclyric.glass.FloatingBottomBar
import com.enddream.atomiclyric.glass.FloatingBottomBarItem
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.blur
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

private object UiPrefs {
    private lateinit var sp: SharedPreferences

    fun init(c: Context) {
        sp = c.getSharedPreferences("ui", Context.MODE_PRIVATE)
    }

    var themeMode: Int
        get() = sp.getInt("theme", 1)
        set(v) = sp.edit().putInt("theme", v).apply()
    var monet: Boolean
        get() = sp.getBoolean("monet", false)
        set(v) = sp.edit().putBoolean("monet", v).apply()
    var blur: Boolean
        get() = sp.getBoolean("blur", true)
        set(v) = sp.edit().putBoolean("blur", v).apply()
    var floating: Boolean
        get() = sp.getBoolean("floating", true)
        set(v) = sp.edit().putBoolean("floating", v).apply()
    var glass: Boolean
        get() = sp.getBoolean("glass", true)
        set(v) = sp.edit().putBoolean("glass", v).apply()
    var uiScale: Float
        get() = sp.getFloat("uiScale", 1f)
        set(v) = sp.edit().putFloat("uiScale", v).apply()
}

private class UiState {
    var rev by mutableIntStateOf(0)
    var themeMode by mutableIntStateOf(UiPrefs.themeMode)
    var monet by mutableStateOf(UiPrefs.monet)
    var blur by mutableStateOf(UiPrefs.blur)
    var floating by mutableStateOf(UiPrefs.floating)
    var glass by mutableStateOf(UiPrefs.glass)
    var uiScale by mutableFloatStateOf(UiPrefs.uiScale)

    fun bump() {
        rev++
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UiPrefs.init(this)
        CfgStore.init(this)
        Logx.initApp(this)
        Dump.init(this)
        if (checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            Thread {
                RestartHelper.exec("pm grant " + packageName + " android.permission.WRITE_SECURE_SETTINGS")
            }.start()
        }
        Config.migrate(contentResolver)
        setContent {
            val ui = remember { UiState() }
            val dark = when (ui.themeMode) {
                0 -> isSystemInDarkTheme()
                2 -> true
                else -> false
            }
            val mode = when {
                ui.monet -> if (dark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
                ui.themeMode == 0 -> ColorSchemeMode.System
                ui.themeMode == 2 -> ColorSchemeMode.Dark
                else -> ColorSchemeMode.Light
            }
            val controller = remember(mode) { ThemeController(mode) }
            val density = LocalDensity.current
            val view = LocalView.current
            SideEffect {
                val w = (view.context as? Activity)?.window ?: return@SideEffect
                val c = WindowCompat.getInsetsController(w, view)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
            }
            CompositionLocalProvider(
                LocalDensity provides Density(density.density * ui.uiScale, density.fontScale)
            ) {
                MiuixTheme(controller = controller) {
                    App(ui)
                }
            }
        }
    }
}

private val WaveIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Wave",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        fun bar(x: Float, y: Float, w: Float, h: Float) {
            path(fill = SolidColor(Color.White)) {
                moveTo(x, y)
                lineTo(x + w, y)
                lineTo(x + w, y + h)
                lineTo(x, y + h)
                close()
            }
        }
        bar(3f, 9.5f, 2f, 5f)
        bar(7f, 6.5f, 2f, 11f)
        bar(11f, 3.5f, 2f, 17f)
        bar(15f, 6.5f, 2f, 11f)
        bar(19f, 9.5f, 2f, 5f)
    }.build()
}

@Composable
private fun App(ui: UiState) {
    var sub by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = 0) { 4 }
    val tab = pager.currentPage
    val tabs = listOf(
        Triple("主页", MiuixIcons.Home, 0),
        Triple("原子岛", WaveIcon, 1),
        Triple("设置", MiuixIcons.Settings, 2),
        Triple("关于", MiuixIcons.Info, 3),
    )

    var showRestart by remember { mutableStateOf(false) }
    BackHandler(enabled = sub.isNotEmpty()) { sub = "" }

    val updateCtx = LocalContext.current
    LaunchedEffect(Unit) { UpdateChecker.auto(updateCtx) }
    UpdateChecker.latest?.let { r ->
        AlertDialog(
            onDismissRequest = { UpdateChecker.dismiss() },
            title = { Text("发现新版本 " + r.tag) },
            text = {
                Text(
                    r.body.ifBlank { "前往发布页查看更新内容。" },
                    Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    openUrl(updateCtx, r.apk ?: r.page)
                    UpdateChecker.dismiss()
                }) { Text(if (r.apk != null) "下载新版" else "去发布页") }
            },
            dismissButton = {
                TextButton(onClick = { UpdateChecker.dismiss() }) { Text("稍后") }
            },
        )
    }

    val surfaceColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
    val glassActive = ui.glass

    Scaffold(
        topBar = {
            if (!(sub.isEmpty() && tab == 3)) {
            val title = when (sub) {
                "theme" -> "主题设置"
                "log" -> "查看日志"
                "lyrics" -> "歌词源设置"
                else -> when (tab) {
                    1 -> "原子岛"
                    2 -> "设置"
                    3 -> "关于"
                    else -> "Origin AtomicLyric"
                }
            }
            val barColor = if (ui.glass) Color.Transparent else surfaceColor
            val barModifier = if (ui.glass) {
                Modifier.fillMaxWidth().textureBlur(
                    backdrop = backdrop,
                    shape = RectangleShape,
                    blurRadius = 25f,
                    colors = BlurColors(
                        blendColors = listOf(
                            BlendColorEntry(color = surfaceColor.copy(alpha = 0.55f)),
                        ),
                    ),
                )
            } else {
                Modifier.fillMaxWidth()
            }
            key(sub) {
            Box(barModifier) {
            if (sub.isEmpty()) {
                TopAppBar(
                    title = title,
                    largeTitle = title,
                    color = barColor,
                    actions = {
                        if (tab == 0) {
                            IconButton(onClick = { showRestart = true }) {
                                Icon(MiuixIcons.Refresh, "重启", Modifier.size(24.dp))
                            }
                        }
                    },
                )
            } else {
                SmallTopAppBar(
                    title = title,
                    color = barColor,
                    navigationIcon = {
                        IconButton(onClick = { sub = "" }) {
                            Icon(MiuixIcons.Back, "返回", Modifier.size(24.dp))
                        }
                    },
                    actions = {},
                )
            }
            }
            }
            }
        },
    ) { padding ->
        val contentPadding = if (sub.isEmpty() && tab == 3) {
            androidx.compose.foundation.layout.PaddingValues(
                bottom = padding.calculateBottomPadding(),
            )
        } else {
            padding
        }
        Box(Modifier.fillMaxSize().padding(contentPadding)) {
            if (sub.isEmpty()) {
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize().then(
                        if (glassActive) Modifier.layerBackdrop(backdrop) else Modifier
                    ),
                    userScrollEnabled = true,
                    beyondViewportPageCount = 0,
                ) { page ->
                    when (page) {
                        0 -> HomePage(ui) { sub = it }
                        1 -> IslandPage(ui)
                        2 -> SettingsPage(ui, onOpenTheme = { sub = "theme" }, onOpenLog = { sub = "log" })
                        else -> AboutPage(ui)
                    }
                }
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (glassActive) Modifier.layerBackdrop(backdrop) else Modifier
                        )
                ) {
                    key(sub) {
                        when (sub) {
                            "theme" -> ThemePage(ui)
                            "lyrics" -> LyricSourcePage(ui)
                            else -> LogPage(ui)
                        }
                    }
                }
            }
            if (showRestart) {
                RestartSheet(LocalContext.current) { showRestart = false }
            }
            if (sub.isEmpty()) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .then(
                            if (ui.floating) {
                                Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(bottom = 8.dp)
                            } else {
                                Modifier.fillMaxWidth()
                            }
                        ),
                ) {
                    if (ui.floating) {
                        FloatingBottomBar(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            selectedIndex = tab,
                            onSelected = { scope.launch { pager.animateScrollToPage(it) } },
                            backdrop = backdrop,
                            tabsCount = tabs.size,
                            isBlurEnabled = ui.glass,
                        ) { activate ->
                            tabs.forEach { (label, icon, index) ->
                                FloatingBottomBarItem(
                                    selected = tab == index,
                                    onClick = { activate(index) },
                                    modifier = Modifier.defaultMinSize(minWidth = 72.dp),
                                ) {
                                    Icon(icon, label, Modifier.size(22.dp))
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Visible,
                                    )
                                }
                            }
                        }
                    } else {
                        val navModifier = if (ui.glass) {
                            Modifier.fillMaxWidth().textureBlur(
                                backdrop = backdrop,
                                shape = RectangleShape,
                                blurRadius = 25f,
                                colors = BlurColors(
                                    blendColors = listOf(
                                        BlendColorEntry(color = surfaceColor.copy(alpha = 0.55f)),
                                    ),
                                ),
                            )
                        } else {
                            Modifier.fillMaxWidth()
                        }
                        NavigationBar(
                            modifier = navModifier,
                            color = if (ui.glass) Color.Transparent else surfaceColor,
                        ) {
                            tabs.forEach { (label, icon, index) ->
                                NavigationBarItem(
                                    selected = tab == index,
                                    onClick = { scope.launch { pager.animateScrollToPage(index) } },
                                    icon = icon,
                                    label = label,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageColumn(
    ui: UiState,
    bottomSpace: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        key(ui.rev) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
        Spacer(Modifier.height(bottomSpace))
    }
}

@Composable
private fun HomePage(ui: UiState, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    var alive by remember { mutableStateOf(StatusCache.alive) }
    var framework by remember { mutableStateOf(XposedStatus.frameworkLabel()) }
    var lyric by remember { mutableStateOf(SuperLyricProbe.cached()) }
    LaunchedEffect(Unit) {
        while (true) {
            StatusCache.refresh(context)
            SuperLyricProbe.refresh(context)
            alive = StatusCache.alive
            framework = XposedStatus.frameworkLabel()
            lyric = SuperLyricProbe.cached()
            delay(1500)
        }
    }
    PageColumn(ui, bottomSpace = 120.dp) {
        Card {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (alive) "模块已激活" else "模块未激活",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "软件版本：" + versionName(context),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                if (alive) {
                    Text(text = "✓", fontSize = 38.sp, color = Color(0xFF5BCB7B))
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen("lyrics") }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "歌词源",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("SuperLyric", fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = lyricStatus(lyric),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Text(
                    text = "›",
                    fontSize = 28.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                InfoRow("设备型号", deviceModel())
                Spacer(Modifier.height(10.dp))
                InfoRow("软件版本", systemVersion())
                Spacer(Modifier.height(10.dp))
                InfoRow("Xposed 框架", framework)
            }
        }

        Card {
            Column(Modifier.padding(16.dp)) {
                Text("使用说明", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "在 LSPosed 中启用 Origin AtomicLyric，然后点击右上角重启一次原子岛组件后即可正常使用。\n“原子岛”页面中的所有设置调整后都无需重启原子岛组件，修改即时生效。\n歌词源可在「歌词源设置」中查看，并在 LSPosed 中同时启用对应模块。",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, fontSize = 14.sp)
        Text(value, fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

private fun lyricStatus(info: SuperLyricInfo): String = when {
    info.state == SuperLyricProbe.UNAVAILABLE -> "未连接 SuperLyric"
    info.state == SuperLyricProbe.DENIED -> "已安装 · 未连接"
    info.appVersion.isNotEmpty() -> "已连接 · 版本 " + info.appVersion
    else -> "已连接"
}

@Composable
private fun LyricSourcePage(ui: UiState) {
    val context = LocalContext.current
    var info by remember { mutableStateOf(SuperLyricProbe.cached()) }
    LaunchedEffect(Unit) {
        while (true) {
            SuperLyricProbe.refresh(context)
            info = SuperLyricProbe.cached()
            delay(1500)
        }
    }
    PageColumn(ui) {
        SmallTitle("获取来源")
        Card {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("SuperLyric", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "通过 Binder 接口获取歌词，需在 LSPosed 中启用 SuperLyric",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Text(text = "✓", fontSize = 20.sp, color = Color(0xFF5BCB7B))
            }
        }
        SmallTitle("状态")
        Card {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                InfoRow("连接状态", info.statusText)
                Spacer(Modifier.height(10.dp))
                InfoRow("SuperLyric 版本", info.appVersion.ifEmpty { "未安装" })
                Spacer(Modifier.height(10.dp))
                InfoRow(
                    "服务接口",
                    if (info.serverApi > 0) "super_lyric.v4 · API " + info.serverApi else "未连接",
                )
            }
        }
        Card {
            ArrowPreference(
                title = "重新检测",
                summary = "刷新一次连接状态",
                onClick = { SuperLyricProbe.refresh(context, true) },
            )
        }
    }
}

@Composable
private fun IslandPage(ui: UiState) {
    val context = LocalContext.current
    val cr = context.contentResolver
    var dialog by remember { mutableIntStateOf(0) }
    var colorDialog by remember { mutableStateOf(false) }
    var fadeDialog by remember { mutableStateOf(false) }
    fun put(key: String, value: Int) {
        try {
            putCfg(cr, key, value)
            putCfg(cr, Config.KEY_MODE_VER, 2)
        } catch (_: Throwable) {
        }
        ui.bump()
    }
    PageColumn(ui, bottomSpace = 120.dp) {
        SmallTitle("模块")
        Card {
            SwitchPreference(
                checked = Config.enabled(),
                onCheckedChange = { put(Config.KEY_ENABLED, if (it) 1 else 0) },
                title = "启用模块",
            )
        }

        SmallTitle("原子岛")
        Card {
            ArrowPreference(
                title = "左侧显示",
                summary = modeName(Config.leftMode()),
                onClick = { dialog = 1 },
            )
            ArrowPreference(
                title = "右侧显示",
                summary = modeName(Config.rightMode()),
                onClick = { dialog = 2 },
            )
            SwitchPreference(
                checked = Config.nextLine(),
                onCheckedChange = { put(Config.KEY_NEXT, if (it) 1 else 0) },
                title = "显示下一句歌词",
                summary = "关闭后只显示当前一句歌词",
            )
            SwitchPreference(
                checked = Config.wave(),
                onCheckedChange = { put(Config.KEY_WAVE, if (it) 1 else 0) },
                title = "音乐波形",
            )
            SwitchPreference(
                checked = Config.offsetTarget() == 0,
                onCheckedChange = { left ->
                    put(Config.KEY_OFFSET_TARGET, if (left) 0 else 1)
                    toast(context, if (left) "已切换到左栏" else "已切换到右栏")
                },
                title = "首字偏移作用于左栏",
                summary = "当前：" + offsetTargetName() + "，打开后调左栏",
            )
            SliderRow(
                title = "首字偏移",
                value = Config.leftInset().toFloat(),
                range = 0f..24f,
                steps = 24,
                defaultValue = 0f,
                format = { it.toInt().toString() + "dp" },
            ) { putCfg(cr, Config.KEY_LEFT_INSET, it.toInt()) }
        }

        SmallTitle("文字样式")
        Card {
            SliderRow(
                title = "大小",
                value = Config.fontDp().toFloat(),
                range = 7f..16f,
                steps = 8,
                defaultValue = 9f,
                format = { it.toInt().toString() + "dp" },
            ) { putCfg(cr, Config.KEY_FONT, it.toInt()) }
            SliderRow(
                title = "多行模式文字大小比例",
                value = Config.scalePct().toFloat(),
                range = 50f..100f,
                steps = 49,
                defaultValue = 80f,
                format = { it.toInt().toString() + "%" },
            ) { putCfg(cr, Config.KEY_SCALE, it.toInt()) }
            SwitchPreference(
                checked = Config.color() == 1,
                onCheckedChange = { put(Config.KEY_COLOR, if (it) 1 else 0) },
                title = "英数窄字体",
                summary = "用浅灰色细体显示英数",
            )
            SwitchPreference(
                checked = Config.italic(),
                onCheckedChange = { put(Config.KEY_ITALIC, if (it) 1 else 0) },
                title = "斜体",
            )
            SliderRow(
                title = "字重",
                value = Config.weight().toFloat(),
                range = 0f..2f,
                steps = 2,
                defaultValue = 0f,
                format = {
                    when (it.toInt()) {
                        1 -> "中等"
                        2 -> "粗体"
                        else -> "跟随系统"
                    }
                },
            ) { putCfg(cr, Config.KEY_WEIGHT, it.toInt()) }
            SwitchPreference(
                checked = Config.sysFont(),
                onCheckedChange = { put(Config.KEY_SYSFONT, if (it) 1 else 0) },
                title = "跟随系统字体",
                summary = "跟随手机系统字体；关闭时用固定无衬线字体",
            )
        }

        SmallTitle("颜色")
        Card {
            ArrowPreference(
                title = "歌词 / 标题 / 艺术家颜色",
                summary = "已读、未读歌词和标题、艺术家颜色",
                onClick = { colorDialog = true },
            )
        }

        SmallTitle("滚动显示")
        Card {
            SwitchPreference(
                checked = Config.scroll(),
                onCheckedChange = { put(Config.KEY_SCROLL, if (it) 1 else 0) },
                title = "歌词滚动",
                summary = "关闭后超出部分直接裁掉",
            )
            FadeEdgePreference(
                checked = Config.fadeEdge(),
                onCheckedChange = { put(Config.KEY_FADE_EDGE, if (it) 1 else 0) },
                onLongClick = { fadeDialog = true },
            )
            SwitchPreference(
                checked = Config.karaoke(),
                onCheckedChange = { put(Config.KEY_KARAOKE, if (it) 1 else 0) },
                title = "逐字歌词",
                summary = "按歌词源给出的每个字时间高亮；没有逐字数据时按整句均分",
            )
        }

        SmallTitle("歌词切换动画")
        Card {
            animList().forEachIndexed { i, name ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            try {
                                putCfg(cr, Config.KEY_ANIM, i)
                            } catch (_: Throwable) {
                            }
                            ui.bump()
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = name,
                        fontSize = 15.sp,
                        color = if (Config.anim() == i) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (Config.anim() == i) {
                        Text("✓", fontSize = 15.sp, color = MiuixTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    if (dialog != 0) {
        ModeDialog(
            left = dialog == 1,
            current = if (dialog == 1) Config.leftMode() else Config.rightMode(),
            onDismiss = { dialog = 0 },
            onPick = {
                put(if (dialog == 1) Config.KEY_LEFT else Config.KEY_RIGHT, it)
                dialog = 0
            },
        )
    }
    if (colorDialog) {
        ColorEditor(
            onDismiss = { colorDialog = false },
            onPick = { key, argb ->
                put(key, argb)
                colorDialog = false
            },
        )
    }
    if (fadeDialog) {
        FadeLenDialog(
            onDismiss = { fadeDialog = false },
            onSave = { dp ->
                put(Config.KEY_FADE_LEN, dp)
                fadeDialog = false
            },
        )
    }
}

@Composable
private fun FadeEdgePreference(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(checked) {
                detectTapGestures(
                    onTap = { onCheckedChange(!checked) },
                    onLongPress = { onLongClick() },
                )
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("滚动边缘淡出", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(
                "长按调整渐隐宽度 · 当前 ${Config.fadeLen()}dp",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun FadeLenDialog(onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var v by remember { mutableIntStateOf(Config.fadeLen()) }
    WindowDialog(show = true, title = "边缘渐隐宽度", onDismissRequest = onDismiss) {
        Column(Modifier.padding(vertical = 8.dp)) {
            SliderPreference(
                value = v.toFloat(),
                onValueChange = { v = it.toInt() },
                title = "渐隐宽度",
                valueText = "$v dp",
                valueRange = 2f..30f,
                steps = 0,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                TextButton(onClick = { onSave(v) }) { Text("保存") }
            }
        }
    }
}

private val colorPalette = intArrayOf(
    0xFFFFFFFF.toInt(), 0xFFFF8A3D.toInt(), 0xFFFFD54F.toInt(), 0xFFFF5252.toInt(),
    0xFFFF80AB.toInt(), 0xFFB388FF.toInt(), 0xFF448AFF.toInt(), 0xFF69F0AE.toInt(),
)

private fun colorHex(argb: Int): String = String.format("#%06X", argb and 0xFFFFFF)

private fun parseColorHex(text: String): Int? {
    val t = text.trim().removePrefix("#")
    if (t.length != 6) return null
    return try {
        0xFF000000.toInt() or t.toLong(16).toInt()
    } catch (_: Throwable) {
        null
    }
}

private fun colorKeyFor(tab: Int, read: Boolean): String = when (tab) {
    0 -> if (read) Config.KEY_COLOR_KARAOKE else Config.KEY_COLOR_LYRIC
    1 -> Config.KEY_COLOR_TITLE
    else -> Config.KEY_COLOR_ARTIST
}

private fun colorValueFor(tab: Int, read: Boolean): Int {
    val v = when (tab) {
        0 -> if (read) Config.karaokeColor() else Config.lyricColor()
        1 -> Config.titleColor()
        else -> Config.artistColor()
    }
    if (v != 0) return v
    return when {
        tab == 0 && read -> 0xFFFF8A3D.toInt()
        Config.color() == 1 -> 0xFFD0D0D0.toInt()
        else -> 0xFFFFFFFF.toInt()
    }
}

@Composable
private fun ColorEditor(
    onDismiss: () -> Unit,
    onPick: (String, Int) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    var read by remember { mutableStateOf(true) }
    val colorKey = colorKeyFor(tab, read)
    var argb by remember(colorKey) { mutableIntStateOf(colorValueFor(tab, read)) }
    var hex by remember(colorKey) { mutableStateOf(colorHex(colorValueFor(tab, read))) }
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, hsv)

    fun setColor(c: Int) {
        argb = c
        hex = colorHex(c)
    }

    WindowDialog(show = true, title = "颜色", onDismissRequest = onDismiss) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "恢复默认",
                    modifier = Modifier.clickable { onPick(colorKey, 0) }.padding(8.dp),
                    color = MiuixTheme.colorScheme.primary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "取消",
                    modifier = Modifier.clickable(onClick = onDismiss).padding(8.dp),
                )
                Text(
                    "保存",
                    modifier = Modifier.clickable { onPick(colorKey, argb) }.padding(8.dp),
                    color = MiuixTheme.colorScheme.primary,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SegmentButton("歌词", tab == 0, Modifier.weight(1f)) { tab = 0 }
                SegmentButton("标题", tab == 1, Modifier.weight(1f)) { tab = 1 }
                SegmentButton("艺术家", tab == 2, Modifier.weight(1f)) { tab = 2 }
            }
            if (tab == 0) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (read) "已读歌词" else "未读歌词",
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp,
                    )
                    Switch(checked = read, onCheckedChange = { read = it })
                }
            }
            key(tab, read) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(42.dp)
                        .background(Color(argb), RoundedCornerShape(10.dp))
                )
                Text(
                    "调色盘",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    fontSize = 12.sp,
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    colorPalette.forEach { c ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(c))
                                .clickable { setColor(c) }
                        )
                    }
                }
                OutlinedTextField(
                    value = hex,
                    onValueChange = {
                        hex = it
                        parseColorHex(it)?.let { c -> argb = c }
                    },
                    label = { Text("颜色代码") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }
}

private fun animList(): List<String> = listOf("无动效", "高效", "中等", "舒适", "淡入淡出")

private fun animName(i: Int): String = animList().getOrElse(i) { "中等" }

private fun offsetTargetName(): String =
    if (Config.offsetTarget() == 1) "右栏" else "左栏"

@Composable
private fun SettingsPage(
    ui: UiState,
    onOpenTheme: () -> Unit,
    onOpenLog: () -> Unit,
) {
    val context = LocalContext.current
    var levelDialog by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf("") }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) {
            return@rememberLauncherForActivityResult
        }
        try {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(ConfigBackup.export(context).toByteArray())
            }
            toast(context, "配置已备份")
        } catch (_: Throwable) {
            toast(context, "备份失败")
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            return@rememberLauncherForActivityResult
        }
        try {
            val text = context.contentResolver.openInputStream(uri)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            val count = ConfigBackup.restore(context, text)
            ui.bump()
            toast(context, if (count > 0) "已恢复 " + count + " 项" else "没有可恢复的配置")
        } catch (_: Throwable) {
            toast(context, "恢复失败")
        }
    }
    val exportLogLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri == null) {
            return@rememberLauncherForActivityResult
        }
        try {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(pendingExport.toByteArray())
            }
            toast(context, "日志已导出")
        } catch (_: Throwable) {
            toast(context, "导出失败")
        }
    }

    PageColumn(ui, bottomSpace = 120.dp) {
        SmallTitle("通用")
        Card {
            ArrowPreference(
                title = "主题设置",
                summary = themeName(ui.themeMode),
                onClick = onOpenTheme,
            )
        }

        SmallTitle("配置管理")
        Card {
            ArrowPreference(
                title = "备份",
                onClick = { backupLauncher.launch("OriginAtomicLyric-config.json") },
            )
            ArrowPreference(
                title = "恢复",
                onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            )
        }

        SmallTitle("调试信息")
        Card {
            ArrowPreference(
                title = "日志输出等级",
                summary = if (Config.logLevel() <= 1) "调试日志" else "一般日志",
                onClick = { levelDialog = true },
            )
            ArrowPreference(
                title = "查看日志",
                onClick = onOpenLog,
            )
            ArrowPreference(
                title = "导出全部日志",
                onClick = {
                    pendingExport = buildAllLogs(context)
                    exportLogLauncher.launch("OriginAtomicLyric-log.txt")
                },
            )
        }

    }

    WindowDialog(
        show = levelDialog,
        title = "日志输出等级",
        onDismissRequest = { levelDialog = false },
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            ModeRow(0, if (Config.logLevel() <= 1) 1 else 0, listOf("一般日志"), {
                setLogLevel(context, 2)
                levelDialog = false
                ui.bump()
            })
            ModeRow(1, if (Config.logLevel() <= 1) 1 else 0, listOf("调试日志"), {
                setLogLevel(context, 1)
                levelDialog = false
                ui.bump()
            })
        }
    }
}

private fun toast(context: Context, message: String) {
    try {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    } catch (_: Throwable) {
    }
}

private fun setLogLevel(context: Context, level: Int) {
    try {
        putCfg(context.contentResolver, Config.KEY_LOG_LEVEL, level)
    } catch (_: Throwable) {
    }
}

private fun buildAllLogs(context: Context): String = buildString {
    pullModuleLog(context)
    appendLine("Origin AtomicLyric 日志")
    appendLine("时间：" + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
    appendLine("应用版本：" + versionName(context))
    appendLine("设备型号：" + deviceModel())
    appendLine("系统版本：" + Build.DISPLAY)
    appendLine("Android：" + Build.VERSION.RELEASE + " (" + Build.VERSION.SDK_INT + ")")
    appendLine("Xposed 框架：" + XposedStatus.frameworkLabel())
    appendLine()
    appendLine("========== 应用日志 ==========")
    val app = readLog(Logx.appFile(), 2000)
    if (app.isEmpty()) appendLine("无日志") else app.forEach { appendLine(fmtFull(it)) }
    appendLine()
    appendLine("========== 模块日志 ==========")
    val mod = readLog(Logx.moduleFile(context), 2000)
    if (mod.isEmpty()) appendLine("无日志") else mod.forEach { appendLine(fmtFull(it)) }
    appendLine()
    appendLine("========== 模块日志（最近片段）==========")
    appendLine(readRingLog(context))
    appendLine()
    appendLine("========== 布局诊断（diag.log）==========")
    appendLine(buildDiagLog())
}

/** diag.log 的关键行（布局/滚动/逐字），让导出文件一眼能看出问题。 */
private val DIAG_KEYS = arrayOf(
    "LAYOUT", "REJ ", "KARAOKE", "SCROLL", "FIT ", "GEOM", "inject ", "dump fail",
)

/** 注入进程在 Settings 里留的最近日志片段；应用没持续拉日志时，靠它兜底。 */
private fun readRingLog(context: Context): String {
    val sb = StringBuilder()
    for (ch in listOf("i", "w", "k")) {
        val ring = try {
            Settings.Global.getString(context.contentResolver, "atomiclyric_log_ring_$ch")
        } catch (_: Throwable) {
            null
        }
        if (ring.isNullOrEmpty()) {
            continue
        }
        sb.appendLine("--- 通道 $ch ---")
        sb.appendLine(ring.trimEnd())
        sb.appendLine()
    }
    return if (sb.isEmpty()) "无（模块可能没在运行，或本次启动后还没触发过诊断）" else sb.toString()
}

private fun buildDiagLog(): String {
    val files = Dump.files().filter { it.exists() && it.length() > 0 }
    if (files.isEmpty()) {
        return "无诊断文件\n" + Dump.files().joinToString("\n") { it.absolutePath + "（不存在）" }
    }
    val sb = StringBuilder()
    files.forEach { f ->
        sb.appendLine()
        sb.appendLine("--- " + f.absolutePath + "（" + f.length() + " 字节，" +
            SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(f.lastModified())) + " 最后写入）---")
        val lines = try {
            f.bufferedReader().use { r -> r.readLines() }
        } catch (_: Throwable) {
            emptyList()
        }
        if (lines.isEmpty()) {
            sb.appendLine("（读取失败）")
            return@forEach
        }
        // 1) 关键行：取最近 120 条含关键词的
        val keys = lines.asReversed().filter { row -> DIAG_KEYS.any { row.contains(it) } }.take(120)
        sb.appendLine("[关键行 " + keys.size + " 条，新→旧]")
        if (keys.isEmpty()) {
            sb.appendLine("（无 LAYOUT/KARAOKE 等关键行；可能没触发过布局或诊断被限频）")
        } else {
            keys.forEach { sb.appendLine(it) }
        }
        // 2) 原始尾部，保留上下文
        sb.appendLine()
        sb.appendLine("[原始尾部 200 行]")
        lines.takeLast(200).forEach { sb.appendLine(it) }
    }
    return sb.toString()
}

@Composable
private fun ThemePage(ui: UiState) {
    PageColumn(ui) {
        Spacer(Modifier.height(4.dp))
        Card {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("跟随系统", "浅色", "深色").forEachIndexed { index, label ->
                    SegmentButton(
                        label = label,
                        selected = ui.themeMode == index,
                        modifier = Modifier.weight(1f),
                    ) {
                        ui.themeMode = index
                        UiPrefs.themeMode = index
                    }
                }
            }
        }

        Card {
            SwitchPreference(
                checked = ui.monet,
                onCheckedChange = { ui.monet = it; UiPrefs.monet = it },
                title = "启用 Monet 颜色",
                summary = "从壁纸取色（Android 12 及以上）",
            )
        }

        Card {
            SwitchPreference(
                checked = ui.blur,
                onCheckedChange = { ui.blur = it; UiPrefs.blur = it },
                title = "模糊",
                summary = "启用顶栏和底栏的模糊效果",
            )
            SwitchPreference(
                checked = ui.floating,
                onCheckedChange = { ui.floating = it; UiPrefs.floating = it },
                title = "悬浮底栏",
                summary = "使用 Apple 风格的悬浮底栏",
            )
            SwitchPreference(
                checked = ui.glass,
                onCheckedChange = { ui.glass = it; UiPrefs.glass = it },
                title = "液态玻璃",
                summary = "启用悬浮底栏的液态玻璃效果",
            )
        }


        Card {
            SliderRow(
                title = "界面缩放",
                value = ui.uiScale,
                range = 0.8f..1.2f,
                steps = 39,
                defaultValue = 1f,
                format = { ((it * 100).toInt()).toString() + "%" },
            ) {
                ui.uiScale = it
                UiPrefs.uiScale = it
            }
        }
    }
}

private fun sign(v: Int): String = if (v > 0) "+$v" else v.toString()

@Composable
private fun SliderRow(
    title: String,
    value: Float,
    range: kotlin.ranges.ClosedFloatingPointRange<Float>,
    steps: Int,
    defaultValue: Float,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
) {
    var v by remember { mutableFloatStateOf(value) }
    SliderPreference(
        value = v,
        onValueChange = {
            v = it
            onChange(it)
        },
        title = title,
        valueText = format(v),
        valueRange = range,
        steps = steps,
        endActions = {
            IconButton(onClick = {
                v = defaultValue
                onChange(defaultValue)
            }) {
                Icon(MiuixIcons.Refresh, "恢复默认", Modifier.size(18.dp))
            }
        },
    )
}

@Composable
private fun SegmentButton(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) cs.primary else cs.surfaceVariant)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = if (selected) cs.onPrimary else cs.onSurface,
        )
    }
}

private data class LogEntry(val time: Long, val level: String, val msg: String)

@Composable
private fun LogPage(ui: UiState) {
    val context = LocalContext.current
    var modEntries by remember { mutableStateOf(listOf<LogEntry>()) }
    var tick by remember { mutableIntStateOf(0) }
    var level by remember { mutableIntStateOf(0) }
    var pendingExport by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(pendingExport.toByteArray())
                }
            } catch (_: Throwable) {
            }
        }
    }
    LaunchedEffect(tick, ui.rev) {
        pullModuleLog(context)
        modEntries = readLog(Logx.moduleFile(context), 400)
        delay(1500)
        tick++
    }

    val levels = listOf("全部", "Debug", "Info", "Warn", "Error")
    val codes = listOf("", "D", "I", "W", "E")
    val list = remember(modEntries, level) {
        val code = codes.getOrElse(level) { "" }
        if (code.isEmpty()) modEntries else modEntries.filter { it.level == code }
    }

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            OverlayDropdownPreference(
                title = "日志等级",
                items = levels,
                selectedIndex = level,
                onSelectedIndexChange = { level = it },
            )
            ArrowPreference(
                title = "导出全部日志",
                onClick = {
                    pendingExport = buildAllLogs(context)
                    exportLauncher.launch("OriginAtomicLyric-log.txt")
                },
            )
            ArrowPreference(
                title = "清空日志",
                onClick = {
                    try {
                        Logx.appFile()?.delete()
                        Logx.moduleFile(context).delete()
                    } catch (_: Throwable) {
                    }
                    modEntries = emptyList()
                    ui.bump()
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        if (list.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("暂无日志", fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list) { e ->
                    Card {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LevelBadge(e.level)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "AtomicLyric",
                                    fontSize = 12.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = fmtTime(e.time),
                                    fontSize = 12.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(e.msg, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelBadge(level: String) {
    val color = when (level) {
        "W" -> Color(0xFFE0A030)
        "E", "C" -> Color(0xFFD05050)
        "D" -> Color(0xFF7A7A7A)
        else -> Color(0xFF4C9A5A)
    }
    val label = when (level) {
        "D" -> "DEBUG"
        "W" -> "WARN"
        "E" -> "ERROR"
        "C" -> "CRASH"
        else -> "INFO"
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(label, fontSize = 10.sp, color = color, fontWeight = FontWeight.Medium)
    }
}


private fun fmtTime(t: Long): String =
    SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(t))

private fun fmtFull(e: LogEntry): String = "${fmtTime(e.time)} ${e.level} ${e.msg}"

private fun readLog(file: File?, limit: Int): List<LogEntry> {
    if (file == null || !file.exists()) {
        return emptyList()
    }
    return try {
        file.readLines().asReversed().take(limit).mapNotNull { line ->
            val parts = line.split("|", limit = 3)
            if (parts.size < 3) {
                null
            } else {
                val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
                LogEntry(ts, parts[1], parts[2])
            }
        }
    } catch (_: Throwable) {
        emptyList()
    }
}

private fun pullModuleLog(context: Context) {
    try {
        val file = Logx.moduleFile(context)
        file.parentFile?.mkdirs()
        for (ch in listOf("i", "w")) {
            val seq = Settings.Global.getLong(context.contentResolver, "atomiclyric_log_seq_$ch", 0L)
            var last = Settings.Global.getLong(context.contentResolver, "atomiclyric_log_pulled_$ch", 0L)
            if (seq > 0L && seq < last) {
                last = 0L
            }
            if (seq > last) {
                val buf = Settings.Global.getString(context.contentResolver, "atomiclyric_log_buf_$ch") ?: ""
                if (buf.isNotEmpty()) {
                    file.appendText(buf)
                }
                Settings.Global.putLong(context.contentResolver, "atomiclyric_log_pulled_$ch", seq)
            }
        }
    } catch (_: Throwable) {
    }
}

@Composable
private fun RestartSheet(context: Context, onDismiss: () -> Unit) {
    var plugin by remember { mutableStateOf(true) }
    var music by remember { mutableStateOf(true) }
    WindowDialog(show = true, title = "重启", onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(
                "使用重启需授予ROOT权限",
                fontSize = 12.sp,
                color = Color(0xFFE53935),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            SwitchPreference(plugin, { plugin = it }, title = "原子岛进程")
            SwitchPreference(music, { music = it }, title = "音乐 APP")
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("取消", Modifier.fillMaxWidth(), fontSize = 15.sp, textAlign = TextAlign.Center)
                }
                Button(
                    onClick = {
                        onDismiss()
                        Thread {
                            if (!RestartHelper.root()) {
                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                    toast(context, "ROOT 未授权，重启需要 ROOT")
                                }
                                return@Thread
                            }
                            val sb = StringBuilder()
                            if (plugin) sb.append(RestartHelper.restartIsland())
                            if (music) {
                                RestartHelper.installedMusicApps(context).forEach {
                                    sb.append(RestartHelper.restartPackage(it.split("|")[0]))
                                }
                            }
                            val msg = sb.toString().trim().ifEmpty { "已发送重启命令" }
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                toast(context, msg.take(220))
                            }
                        }.start()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("确认", Modifier.fillMaxWidth(), fontSize = 15.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun ModeDialog(
    left: Boolean,
    current: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    WindowDialog(
        show = true,
        title = if (left) "左侧显示" else "右侧显示",
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            ModeRow(0, current, listOf("无内容"), onPick)
            ModeRow(1, current, listOf("标题"), onPick)
            ModeRow(2, current, listOf("艺术家"), onPick)
            ModeRow(3, current, listOf("专辑"), onPick)
            ModeRow(4, current, listOf("标题-艺术家"), onPick)
            ModeRow(5, current, listOf("标题", "艺术家"), onPick)
            ModeRow(6, current, listOf("标题", "艺术家-专辑"), onPick)
            ModeRow(7, current, listOf("歌词"), onPick)
        }
    }
}

@Composable
private fun ModeRow(index: Int, current: Int, lines: List<String>, onPick: (Int) -> Unit) {
    val cs = MiuixTheme.colorScheme
    val selected = current == index
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPick(index) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = lines[0],
                fontSize = 15.sp,
                color = if (selected) cs.primary else cs.onSurface,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            )
            if (lines.size > 1) {
                Text(
                    text = lines[1],
                    fontSize = 12.sp,
                    color = if (selected) cs.primary.copy(alpha = 0.8f) else cs.onSurfaceVariantSummary,
                )
            }
        }
        if (selected) {
            Text("✓", fontSize = 16.sp, color = cs.primary)
        }
    }
}


@Composable
private fun AboutPage(ui: UiState) {
    val context = LocalContext.current
    val cs = MiuixTheme.colorScheme
    val dark = isSystemInDarkTheme()
    var avatar by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var upAvatar by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(Unit) {
        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadBitmap("https://github.com/ImCSG.png?size=200") to
                loadBitmap("https://github.com/ENDDREAM-ZM.png?size=200")
        }
        avatar = loaded.first
        upAvatar = loaded.second
    }
    val colors = aboutGradientColors(0f, dark)
    val scrollState = rememberScrollState()
    val fade = with(LocalDensity.current) { 360.dp.toPx() }
    val bgAlpha = (1f - scrollState.value / fade).coerceIn(0f, 1f)
    val devUrl = "https://github.com/ImCSG"
    val upDevUrl = "https://github.com/ENDDREAM-ZM"
    val repoUrl = "https://github.com/ImCSG/Origin-AtomicLyric"
    val upstreamUrl = "https://github.com/ENDDREAM-ZM/Origin-AtomicLyric"
    val refs = listOf(
        Triple("Miuix", "0.9.4", "https://github.com/miuix-kotlin-multiplatform/miuix"),
        Triple("Jetpack Compose", "2026.04.01", "https://developer.android.com/jetpack/compose"),
        Triple("AndroidX Activity Compose", "1.12.4", "https://developer.android.com/jetpack/androidx/releases/activity"),
        Triple("libxposed API", "102.0.0", "https://github.com/libxposed/api"),
        Triple("libxposed Service", "102.0.0", "https://github.com/libxposed/service"),
        Triple("SuperLyricApi", "4.0", "https://github.com/HChenX/SuperLyricApi"),
        Triple("Kotlin", "2.3.21", "https://kotlinlang.org"),
        Triple("Android Gradle Plugin", "9.5.0", "https://developer.android.com/build"),
        Triple("Gradle", "9.8.2", "https://gradle.org"),
        Triple("JDK", "21", "https://adoptium.net"),
    )
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(600.dp)
                .alpha(bgAlpha)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            drawAboutGradientField(0f, colors, size)
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to Color.White,
                        0.64f to Color.White,
                        1f to Color.Transparent,
                    ),
                ),
                blendMode = BlendMode.DstIn,
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(WaveIcon, null, Modifier.size(96.dp), tint = Color(0xFF4B34C9))
                Spacer(Modifier.height(12.dp))
                Text(
                    "Origin AtomicLyric",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4B34C9),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "版本 " + versionName(context),
                    fontSize = 13.sp,
                    color = cs.onSurfaceVariantSummary,
                )
            }
            Spacer(Modifier.height(28.dp))

            SmallTitle("开发者")
            Card {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { openUrl(context, devUrl) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEDEDED)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = avatar
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            )
                        } else {
                            Icon(WaveIcon, null, Modifier.size(26.dp), tint = Color(0xFF4B34C9))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("ImCSG", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "@ImCSG · 下游维护",
                            fontSize = 13.sp,
                            color = cs.onSurfaceVariantSummary,
                        )
                    }
                    Icon(
                        MiuixIcons.Link,
                        null,
                        Modifier.size(18.dp),
                        tint = cs.onSurfaceVariantSummary,
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { openUrl(context, upDevUrl) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEDEDED)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val upBmp = upAvatar
                        if (upBmp != null) {
                            Image(
                                bitmap = upBmp.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            )
                        } else {
                            Icon(WaveIcon, null, Modifier.size(26.dp), tint = Color(0xFF4B34C9))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("ENDDREAM", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "@ENDDREAM-ZM · 原作者",
                            fontSize = 13.sp,
                            color = cs.onSurfaceVariantSummary,
                        )
                    }
                    Icon(
                        MiuixIcons.Link,
                        null,
                        Modifier.size(18.dp),
                        tint = cs.onSurfaceVariantSummary,
                    )
                }
            }

            SmallTitle("项目")
            Card {
                ArrowPreference(
                    title = "检查更新",
                    summary = UpdateChecker.status.ifEmpty { "自动检查新版本" },
                    onClick = { UpdateChecker.manual(context) },
                )
                ArrowPreference(
                    title = "下游项目",
                    summary = "github.com/ImCSG/Origin-AtomicLyric",
                    onClick = { openUrl(context, repoUrl) },
                )
                ArrowPreference(
                    title = "上游项目",
                    summary = "github.com/ENDDREAM-ZM/Origin-AtomicLyric",
                    onClick = { openUrl(context, upstreamUrl) },
                )
            }

            SmallTitle("引用")
            Card {
                refs.forEach { (title, summary, url) ->
                    ArrowPreference(
                        title = title,
                        summary = summary,
                        onClick = { openUrl(context, url) },
                    )
                }
            }
            Spacer(Modifier.height(120.dp))
        }
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url))
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Throwable) {
    }
}

private fun loadBitmap(url: String): android.graphics.Bitmap? {
    for (attempt in 0 until 2) {
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 12000
            conn.readTimeout = 12000
            conn.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36",
            )
            if (conn.responseCode in 200..299) {
                val bytes = conn.inputStream.use { it.readBytes() }
                conn.disconnect()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { return it }
            } else {
                conn.disconnect()
            }
        } catch (_: Throwable) {
        }
        if (attempt == 0) Thread.sleep(800)
    }
    return null
}

private fun aboutGradientColors(time: Float, dark: Boolean): List<Color> {
    val palettes = if (dark) DarkGradientPalettes else LightGradientPalettes
    val value = time / 12f
    val segment = floor(value).toInt() % 4
    val raw = value - floor(value)
    val progress = raw * raw * (3f - 2f * raw)
    val start = when (segment) {
        0 -> palettes[1]
        1 -> palettes[0]
        2 -> palettes[1]
        else -> palettes[2]
    }
    val end = when (segment) {
        0 -> palettes[0]
        1 -> palettes[1]
        2 -> palettes[2]
        else -> palettes[1]
    }
    return start.indices.map { lerp(start[it], end[it], progress) }
}

private fun DrawScope.drawAboutGradientField(time: Float, colors: List<Color>, fieldSize: Size) {
    val strengthened = colors.map(::strengthenColor)
    val translucent = strengthened.any { it.alpha < 0.8f }
    val radius = fieldSize.maxDimension * 0.62f
    val motion = time * 0.12f
    drawRect(
        brush = Brush.linearGradient(
            colors = strengthened.map { color ->
                color.copy(alpha = if (translucent) color.alpha * 0.72f else 0.58f)
            },
            start = Offset.Zero,
            end = Offset(fieldSize.width, fieldSize.height),
        ),
    )
    val centers = listOf(
        Offset(
            fieldSize.width * (0.18f + 0.10f * sin(motion)),
            fieldSize.height * (0.20f + 0.08f * cos(motion * 0.8f)),
        ),
        Offset(
            fieldSize.width * (0.82f + 0.10f * cos(motion * 0.9f)),
            fieldSize.height * (0.78f + 0.10f * sin(motion * 0.7f)),
        ),
        Offset(
            fieldSize.width * (0.22f + 0.12f * cos(motion * 0.65f)),
            fieldSize.height * (0.80f + 0.08f * sin(motion * 0.85f)),
        ),
        Offset(
            fieldSize.width * (0.80f + 0.12f * sin(motion * 0.72f)),
            fieldSize.height * (0.20f + 0.08f * cos(motion * 0.62f)),
        ),
    )
    centers.forEachIndexed { index, center ->
        val color = strengthened[index]
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = if (translucent) color.alpha * 0.96f else 0.88f),
                    color.copy(alpha = 0f),
                ),
                center = center,
                radius = radius,
            ),
            center = center,
            radius = radius,
        )
    }
}

private fun strengthenColor(color: Color): Color {
    val average = (color.red + color.green + color.blue) / 3f
    val saturation = 1.18f
    val offset = 0.015f
    return Color(
        red = (average + (color.red - average) * saturation - offset).coerceIn(0f, 1f),
        green = (average + (color.green - average) * saturation - offset).coerceIn(0f, 1f),
        blue = (average + (color.blue - average) * saturation - offset).coerceIn(0f, 1f),
        alpha = color.alpha,
    )
}

private val LightGradientPalettes = listOf(
    listOf(Color(1f, 0.90f, 0.94f), Color(1f, 0.84f, 0.89f), Color(0.97f, 0.73f, 0.82f), Color(0.64f, 0.65f, 0.98f)),
    listOf(Color(0.58f, 0.74f, 1f), Color(1f, 0.90f, 0.93f), Color(0.74f, 0.76f, 1f), Color(0.97f, 0.77f, 0.84f)),
    listOf(Color(0.98f, 0.86f, 0.90f), Color(0.60f, 0.73f, 0.98f), Color(0.92f, 0.93f, 1f), Color(0.56f, 0.69f, 1f)),
)

private val DarkGradientPalettes = listOf(
    listOf(Color(0.20f, 0.06f, 0.88f, 0.40f), Color(0.30f, 0.14f, 0.55f, 0.50f), Color(0f, 0.64f, 0.96f, 0.50f), Color(0.11f, 0.16f, 0.83f, 0.40f)),
    listOf(Color(0.07f, 0.15f, 0.79f, 0.50f), Color(0.62f, 0.21f, 0.67f, 0.50f), Color(0.06f, 0.25f, 0.84f, 0.50f), Color(0f, 0.20f, 0.78f, 0.50f)),
    listOf(Color(0.58f, 0.30f, 0.74f, 0.40f), Color(0.27f, 0.18f, 0.60f, 0.50f), Color(0.66f, 0.26f, 0.62f, 0.50f), Color(0.12f, 0.16f, 0.70f, 0.60f)),
)

private val XPosedTargets = setOf(
    "com.vivo.systemuiplugin",
    "com.vivo.musicwidgetmix",
    "com.android.systemui",
    "com.netease.cloudmusic",
    "com.tencent.qqmusic",
    "com.kugou.android",
)

private object XposedStatus {
    @Volatile
    private var service: XposedService? = null
    private var registered = false

    fun ensureRegistered() {
        if (registered) {
            return
        }
        synchronized(this) {
            if (registered) {
                return
            }
            registered = true
            try {
                XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                    override fun onServiceBind(service: XposedService) {
                        this@XposedStatus.service = service
                    }

                    override fun onServiceDied(service: XposedService) {
                        if (this@XposedStatus.service === service) {
                            this@XposedStatus.service = null
                        }
                    }
                })
            } catch (_: Throwable) {
                service = null
            }
        }
    }

    fun current(): XposedService? = service

    fun isActive(): Boolean {
        val svc = service ?: return false
        return try {
            svc.apiVersion >= 101 && svc.scope.any { it in XPosedTargets }
        } catch (_: Throwable) {
            false
        }
    }

    fun frameworkLabel(): String {
        val svc = service ?: return "未连接"
        return try {
            val name = svc.frameworkName.ifBlank { "LSPosed" }
            var version = svc.frameworkVersion.ifBlank { "?" }
            if (!version.startsWith("v")) {
                version = "v$version"
            }
            "$name $version · API ${svc.apiVersion}"
        } catch (_: Throwable) {
            "未连接"
        }
    }
}

private object StatusCache {
    var alive = false
        private set

    fun refresh(context: Context) {
        XposedStatus.ensureRegistered()
        alive = XposedStatus.isActive()
    }
}

private fun themeName(mode: Int): String = when (mode) {
    0 -> "跟随系统"
    2 -> "深色"
    else -> "浅色"
}

private fun modeName(mode: Int): String = when (mode) {
    1 -> "标题"
    2 -> "艺术家"
    3 -> "专辑"
    4 -> "标题 - 艺术家"
    5 -> "标题 / 艺术家"
    6 -> "标题 / 艺术家-专辑"
    7 -> "歌词"
    else -> "无内容"
}

private fun sysProp(key: String): String = try {
    val c = Class.forName("android.os.SystemProperties")
    c.getMethod("get", String::class.java).invoke(null, key) as? String ?: ""
} catch (_: Throwable) {
    ""
}

private fun deviceModel(): String {
    val code = Build.MODEL ?: ""
    val market = sysProp("ro.vivo.market.name").ifEmpty { sysProp("ro.product.marketname") }
    return market.ifEmpty { code }
}

private fun systemVersion(): String {
    val keys = arrayOf(
        "ro.build.display.id",
        "ro.vivo.os.build.display.id",
        "ro.vivo.os.version",
        "ro.build.version.incremental",
        "ro.system.build.version.incremental",
    )
    for (key in keys) {
        val v = sysProp(key).trim()
        if (v.isNotEmpty()) {
            return v
        }
    }
    return Build.DISPLAY ?: ""
}

private fun versionName(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
} catch (_: Throwable) {
    "?"
}

private object CfgStore {
    private const val GROUP = "atomiclyric"
    private val dir = java.io.File("/sdcard/Android/data/com.enddream.atomiclyric/files")
    private var prefs: android.content.SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) {
            return
        }
        prefs = context.getSharedPreferences(GROUP, Context.MODE_PRIVATE)
        Config.setSource(Config.Source { key, def -> get(key, def) })
    }

    fun get(key: String, def: Int): Int = try {
        prefs?.getInt(key, def) ?: def
    } catch (_: Throwable) {
        def
    }

    @Synchronized
    fun save(key: String, value: Int, cr: android.content.ContentResolver? = null) {
        try {
            prefs?.edit()?.putInt(key, value)?.apply()
        } catch (_: Throwable) {
        }
        if (cr != null) {
            try {
                Settings.Global.putInt(cr, key, value)
            } catch (_: Throwable) {
            }
        }
        try {
            XposedStatus.ensureRegistered()
            XposedStatus.current()?.getRemotePreferences(GROUP)?.edit()?.putInt(key, value)?.apply()
        } catch (_: Throwable) {
        }
        writeFile(key, value)
        Config.invalidate()
    }

    private fun writeFile(key: String, value: Int) {
        try {
            if (!dir.exists()) dir.mkdirs()
            val f = java.io.File(dir, "cfg.txt")
            val map = LinkedHashMap<String, Int>()
            if (f.exists()) {
                f.readText().lineSequence().forEach { line ->
                    val i = line.indexOf('=')
                    if (i > 0) {
                        line.substring(i + 1).trim().toIntOrNull()?.let { map[line.substring(0, i).trim()] = it }
                    }
                }
            }
            map[key] = value
            f.writeText(map.entries.joinToString("\n") { it.key + "=" + it.value } + "\n")
        } catch (_: Throwable) {
        }
    }
}

private fun putCfg(cr: android.content.ContentResolver, key: String, value: Int) {
    CfgStore.save(key, value, cr)
    CfgStore.save(Config.KEY_MODE_VER, 2, cr)
}
