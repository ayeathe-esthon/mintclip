package com.aythex.mintclip

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.aythex.mintclip.ui.theme.MintClipTheme
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val viewModel by viewModels<CompressViewModel>()
        setContent {
            MintClipTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    CompressScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding),
                        snackbarHostState = snackbarHostState,
                        onShare = { shareClips(viewModel.outputClips) }
                    )
                }
            }
        }
    }

    private fun shareClips(clips: List<CompressedClip>) {
        if (clips.isEmpty()) {
            Toast.makeText(this, "No clips are ready to share.", Toast.LENGTH_SHORT).show()
            return
        }

        val uris = try {
            clips.map { clip ->
                FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    File(clip.path)
                )
            }
        } catch (exception: IllegalArgumentException) {
            Toast.makeText(this, "Could not prepare clips for sharing.", Toast.LENGTH_SHORT).show()
            return
        }

        val shareIntent = Intent(
            if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE
        ).apply {
            type = "video/mp4"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newUri(contentResolver, "Compressed clips", uris.first()).apply {
                uris.drop(1).forEach { addItem(ClipData.Item(it)) }
            }
            if (uris.size == 1) {
                putExtra(Intent.EXTRA_STREAM, uris.first())
            } else {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }

        val whatsappIntent = Intent(shareIntent).setPackage("com.whatsapp")
        try {
            if (whatsappIntent.resolveActivity(packageManager) != null) {
                startActivity(whatsappIntent)
            } else {
                startActivity(Intent.createChooser(shareIntent, "Share clips"))
            }
        } catch (exception: ActivityNotFoundException) {
            Toast.makeText(this, "No app is available to share these clips.", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun CompressScreen(
    viewModel: CompressViewModel,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState,
    onShare: () -> Unit
) {
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = viewModel::selectVideo
    )
    val selected = viewModel.selectedUri != null
    var advancedExpanded by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = viewModel.progress,
        animationSpec = tween(durationMillis = 450),
        label = "compression progress"
    )

    LaunchedEffect(viewModel.errorMessage) {
        viewModel.errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "MintClip",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Make your videos share-ready.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        VideoPickerCard(
            fileName = viewModel.selectedFileName,
            durationSeconds = viewModel.selectedDurationSeconds,
            enabled = !viewModel.isCompressing,
            onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }
        )

        if (selected) {
            SettingsCard {
                Text("Clip settings", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Split into clips", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Keep each video WhatsApp-ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = viewModel.splitIntoClips,
                        onCheckedChange = viewModel::updateSplitIntoClips,
                        enabled = !viewModel.isCompressing
                    )
                }

                if (viewModel.splitIntoClips) {
                    Text(
                        "Maximum clip length",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60, 90).forEach { seconds ->
                            SegmentOption(
                                label = "${seconds}s",
                                selected = viewModel.maxClipLengthSeconds == seconds,
                                enabled = !viewModel.isCompressing,
                                modifier = Modifier.weight(1f),
                                onClick = { viewModel.updateMaxClipLengthSeconds(seconds) }
                            )
                        }
                    }
                }
            }
        }

        AdvancedSettingsCard(
            expanded = advancedExpanded,
            onToggle = { advancedExpanded = !advancedExpanded }
        ) {
            Text(
                "Resolution",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(480, 540, 720, 1080).forEach { height ->
                    SegmentOption(
                        label = "${height}p",
                        selected = viewModel.qualityHeight == height,
                        enabled = !viewModel.isCompressing,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateQualityHeight(height) }
                    )
                }
            }

            Text(
                "Video bitrate",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf<Int?>(null, 1_000_000, 2_000_000).forEach { bitrate ->
                    SegmentOption(
                        label = bitrate?.let { "${it / 1_000_000} Mbps" } ?: "Auto",
                        selected = viewModel.videoBitrateBps == bitrate,
                        enabled = !viewModel.isCompressing,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateVideoBitrateBps(bitrate) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4_000_000, 8_000_000).forEach { bitrate ->
                    SegmentOption(
                        label = "${bitrate / 1_000_000} Mbps",
                        selected = viewModel.videoBitrateBps == bitrate,
                        enabled = !viewModel.isCompressing,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateVideoBitrateBps(bitrate) }
                    )
                }
            }

            Text(
                "Frame rate cap",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf<Int?>(null, 30).forEach { frameRate ->
                    SegmentOption(
                        label = frameRate?.let { "$it fps" } ?: "Original",
                        selected = viewModel.frameRateCapFps == frameRate,
                        enabled = !viewModel.isCompressing,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateFrameRateCapFps(frameRate) }
                    )
                }
            }
        }

        Button(
            onClick = viewModel::compress,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            enabled = !viewModel.isCompressing,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text("Compress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        AnimatedVisibility(
            visible = viewModel.isCompressing,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Compressing", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Clip ${viewModel.currentClipNumber} of ${viewModel.totalClips}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        AnimatedVisibility(
            visible = viewModel.errorMessage != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    viewModel.errorMessage.orEmpty(),
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        AnimatedVisibility(
            visible = viewModel.outputClips.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Your clips", style = MaterialTheme.typography.titleMedium)
                    Text(
                        viewModel.inputSizeBytes?.let(::formatSize) ?: "Original size unknown",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                viewModel.outputClips.forEachIndexed { index, clip ->
                    ClipResultRow(
                        name = File(clip.path).nameWithoutExtension.ifBlank { "Clip ${index + 1}" },
                        size = formatSize(clip.sizeBytes),
                        settings = clipSettingsSummary(clip),
                        savings = savingsLabel(viewModel.inputSizeBytes, clip.sizeBytes)
                    )
                }
                if (!viewModel.isCompressing) {
                    Button(
                        onClick = onShare,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            "Share to WhatsApp",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPickerCard(
    fileName: String?,
    durationSeconds: Long?,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val selected = fileName != null
    val cardColor = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardColor, RoundedCornerShape(20.dp))
            .drawBehind {
                val inset = 1.dp.toPx()
                drawRoundRect(
                    color = borderColor,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = DrawStroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(10.dp.toPx(), 7.dp.toPx())
                        )
                    )
                )
            }
            .clickable(enabled = enabled, onClick = onClick)
            .animateContentSize()
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        VideoGlyph()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                if (selected) "Selected video" else "Pick a video",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                fileName ?: "Tap to browse your library",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (durationSeconds != null) {
                Text(
                    formatDuration(durationSeconds),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            if (selected) "CHANGE" else "PICK",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun VideoGlyph() {
    val iconColor = MaterialTheme.colorScheme.primary
    val playColor = MaterialTheme.colorScheme.secondary
    Canvas(Modifier.size(52.dp)) {
        val strokeWidth = 2.dp.toPx()
        drawRoundRect(
            color = iconColor,
            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.08f, size.height * 0.18f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.62f, size.height * 0.64f),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = DrawStroke(width = strokeWidth)
        )
        val play = Path().apply {
            moveTo(size.width * 0.48f, size.height * 0.36f)
            lineTo(size.width * 0.48f, size.height * 0.64f)
            lineTo(size.width * 0.72f, size.height * 0.50f)
            close()
        }
        drawPath(
            path = play,
            color = playColor,
            style = Fill
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
private fun AdvancedSettingsCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggle)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Advanced / experiment", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Resolution, bitrate and frame rate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    if (expanded) "HIDE" else "SHOW",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun SegmentOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ClipResultRow(name: String, size: String, settings: String, savings: String?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "$size  |  $settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (savings != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                ) {
                    Text(
                        savings,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

private fun formatDuration(seconds: Long): String {
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    val remainingSeconds = seconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, remainingSeconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, remainingSeconds)
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1_024 -> "$bytes B"
    bytes < 1_048_576 -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1_024.0)
    bytes < 1_073_741_824 -> String.format(Locale.getDefault(), "%.1f MB", bytes / 1_048_576.0)
    else -> String.format(Locale.getDefault(), "%.1f GB", bytes / 1_073_741_824.0)
}

private fun savingsLabel(inputBytes: Long?, outputBytes: Long): String? {
    if (inputBytes == null || inputBytes <= 0L) return null
    val percent = ((inputBytes - outputBytes) * 100.0 / inputBytes).roundToInt()
    return if (percent >= 0) "-$percent%" else "${abs(percent)}% larger"
}

private fun clipSettingsSummary(clip: CompressedClip): String {
    val bitrate = clip.videoBitrateBps?.let { "${it / 1_000_000} Mbps" } ?: "Auto"
    val frameRate = clip.frameRateCapFps?.let { "Max $it fps" } ?: "Original fps"
    return "${clip.resolutionHeight}p / $bitrate / $frameRate"
}
