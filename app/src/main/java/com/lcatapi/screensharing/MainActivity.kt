package com.lcatapi.screensharing

import android.app.Activity
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.Dp
import com.lcatapi.screensharing.ui.components.EndpointCard
import com.lcatapi.screensharing.ui.components.InfoNote
import com.lcatapi.screensharing.ui.components.PreviewSurface
import com.lcatapi.screensharing.ui.components.ScreenHeader
import com.lcatapi.screensharing.ui.components.SettingSwitchRow
import com.lcatapi.screensharing.ui.components.SharingActions
import com.lcatapi.screensharing.ui.components.StatusBanner
import com.lcatapi.screensharing.ui.theme.Layout
import com.lcatapi.screensharing.ui.theme.Motion
import com.lcatapi.screensharing.ui.theme.ScreenSharingTheme
import com.lcatapi.screensharing.ui.theme.Sizes
import com.lcatapi.screensharing.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { launchScreenCapturePermission() }

    internal val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val intent = Intent(this, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            startForegroundService(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScreenSharingTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = { ScreenHeader(title = "屏幕共享") }
                ) { innerPadding ->
                    ScreenSharingPanel(Modifier.padding(innerPadding))
                }
            }
        }
    }

    internal fun requestScreenCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            launchScreenCapturePermission()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchScreenCapturePermission() {
        val manager = getSystemService(MediaProjectionManager::class.java)
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }
}

@Composable
private fun ScreenSharingPanel(modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var running by remember { mutableStateOf(ScreenCaptureService.isRunning) }
    var previewEnabled by rememberSaveable { mutableStateOf(false) }

    val onStart: () -> Unit = {
        (context as MainActivity).requestScreenCapture()
        running = true
    }
    val onStop: () -> Unit = {
        context.stopService(Intent(context, ScreenCaptureService::class.java))
        running = false
    }
    val onPreviewEnabledChange: (Boolean) -> Unit = { previewEnabled = it }

    // 横屏 / 平板（≥600dp）改为左右两栏：左侧配置与状态，右侧预览，避免竖版拉长导致大片空白
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= Layout.wideBreakpoint
        // 预览高度上限：按可视高度的一定比例，并夹在固定上下限之间，
        // 避免竖屏捕获把预览拉满整屏、或超大屏上预览过分铺开
        val previewMaxHeight = (maxHeight * Layout.previewMaxViewportFraction)
            .coerceIn(Sizes.previewMinHeight, Sizes.previewMaxHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.md, vertical = Spacing.md)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = Layout.contentMaxWidth)
                    .align(Alignment.CenterHorizontally)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                        verticalAlignment = Alignment.Top
                    ) {
                        InfoSection(
                            running = running,
                            onStart = onStart,
                            onStop = onStop,
                            modifier = Modifier.weight(1f)
                        )
                        PreviewSection(
                            running = running,
                            previewEnabled = previewEnabled,
                            onPreviewEnabledChange = onPreviewEnabledChange,
                            previewMaxHeight = previewMaxHeight,
                            showTopDivider = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        InfoSection(
                            running = running,
                            onStart = onStart,
                            onStop = onStop
                        )
                        PreviewSection(
                            running = running,
                            previewEnabled = previewEnabled,
                            onPreviewEnabledChange = onPreviewEnabledChange,
                            previewMaxHeight = previewMaxHeight,
                            showTopDivider = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoSection(
    running: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        StatusBanner(
            active = running,
            text = if (running) "共享已开启" else "尚未开启"
        )
        EndpointCard(
            label = "WebRTC",
            value = "ws://127.0.0.1:${ScreenCaptureService.PORT}/webrtc"
        )
        EndpointCard(
            label = "备用预览",
            value = "http://127.0.0.1:${ScreenCaptureService.PORT}/mjpeg"
        )
        SharingActions(
            startLabel = "授权并开始",
            startEnabled = !running,
            onStart = onStart,
            stopLabel = "停止",
            stopEnabled = running,
            onStop = onStop
        )
        InfoNote(
            text = "请允许录音权限以采集系统播放音频，然后在系统弹窗中确认共享。服务仅允许本机访问。"
        )
    }
}

@Composable
private fun PreviewSection(
    running: Boolean,
    previewEnabled: Boolean,
    onPreviewEnabledChange: (Boolean) -> Unit,
    previewMaxHeight: Dp,
    showTopDivider: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        if (showTopDivider) {
            HorizontalDivider(
                thickness = Sizes.divider,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
        SettingSwitchRow(
            title = "本机预览",
            checked = previewEnabled,
            onCheckedChange = onPreviewEnabledChange,
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .background(MaterialTheme.colorScheme.background)
        )
        AnimatedVisibility(
            visible = previewEnabled,
            enter = fadeIn(animationSpec = tween(Motion.Standard)),
            exit = fadeOut(animationSpec = tween(Motion.Feedback))
        ) {
            ScreenPreview(running, previewMaxHeight)
        }
    }
}

@Composable
private fun ScreenPreview(running: Boolean, maxHeight: Dp) {
    val frame by produceState<ImageBitmap?>(null) {
        ScreenCaptureService.frames.collectLatest { jpeg ->
            value = withContext(Dispatchers.Default) {
                jpeg?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            }
        }
    }
    PreviewSurface(
        isRunning = running,
        frame = frame,
        emptyLabel = "请先开启屏幕共享",
        loadingLabel = "正在等待画面",
        maxHeight = maxHeight
    )
}