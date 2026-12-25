package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.GameProgress
import com.example.ui.theme.CrownGridTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareStatsPreviewSheet(
    progress: GameProgress,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val palette = CrownGridTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedFormat by remember { mutableStateOf(ShareCardFormat.FEED_4_5) }
    var isExporting by remember { mutableStateOf(false) }
    var inlineFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(inlineFeedback) {
        if (inlineFeedback != null) {
            delay(2200L)
            inlineFeedback = null
        }
    }

    val canDirectInstagramStory = remember(context) {
        StatsCardShareExporter.canShareToInstagramStory(context)
    }
    val summaryText = remember(progress) {
        StatsShareFormatter.buildShareSummaryText(progress)
    }
    val imageCaption = remember(progress) {
        StatsShareFormatter.buildImageCaptionText(progress)
    }

    val previewBitmap by produceState<Bitmap?>(initialValue = null, progress, selectedFormat, palette) {
        value = withContext(Dispatchers.Default) {
            StatsCardShareExporter.renderBitmap(context, progress, selectedFormat, palette)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bg,
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { TactileSheetDragHandle() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("share_preview_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Share Scorecard",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = selectedFormat.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                    TactileIconSquareButton(
                        onClick = onDismiss,
                        contentDescription = "Close share preview",
                        icon = Icons.Rounded.Close,
                        tint = palette.textPrimary,
                        modifier = Modifier.testTag("share_close_button"),
                    )
                }

                // Format Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShareCardFormat.entries.forEach { format ->
                        val isSelected = format == selectedFormat
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) palette.heroFill else palette.card,
                            border = if (isSelected) null else BorderStroke(1.dp, palette.stroke),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedFormat = format }
                                .testTag(
                                    if (format == ShareCardFormat.FEED_4_5) {
                                        "share_format_feed"
                                    } else {
                                        "share_format_story"
                                    },
                                ),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = format.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isSelected) palette.onHeroFill else palette.textSecondary,
                                )
                            }
                        }
                    }
                }

                // Live Preview Card Frame
                NeoCard(
                    backgroundColor = palette.card,
                    borderColor = palette.stroke,
                    shadowOffset = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val ratio = selectedFormat.widthPx.toFloat() / selectedFormat.heightPx.toFloat()
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Crown Grid shareable scorecard preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .heightIn(max = 310.dp)
                                    .aspectRatio(ratio)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .height(240.dp)
                                    .fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = palette.crownGold,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }

                // Text Preview Snippet
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.stroke),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "TEXT SCORECARD PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textSecondary,
                        )
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.textPrimary,
                        )
                    }
                }

                // Primary Image Export Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NeoButton(
                        onClick = {
                            if (isExporting) return@NeoButton
                            isExporting = true
                            scope.launch {
                                val result = runCatching {
                                    withContext(Dispatchers.IO) {
                                        val cached = previewBitmap
                                        val bmp = cached
                                            ?: StatsCardShareExporter.renderBitmap(
                                                context,
                                                progress,
                                                selectedFormat,
                                                palette,
                                            )
                                        try {
                                            StatsCardShareExporter.exportBitmapToUri(
                                                context,
                                                bmp,
                                                selectedFormat,
                                                palette,
                                            )
                                        } finally {
                                            if (cached == null) {
                                                bmp.recycle()
                                            }
                                        }
                                    }
                                }
                                isExporting = false
                                result.onSuccess { uri ->
                                    StatsCardShareExporter.launchImageShareChooser(context, uri, imageCaption)
                                }.onFailure {
                                    inlineFeedback = "Couldn't prepare scorecard image. Try Share Text instead."
                                    onShowMessage("Couldn't prepare scorecard image. Try sharing text instead.")
                                }
                            }
                        },
                        enabled = !isExporting,
                        containerColor = palette.heroFill,
                        contentColor = palette.onHeroFill,
                        minHeight = 48.dp,
                        shadowOffset = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_image_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.IosShare,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (isExporting) "Preparing..." else "Share Image",
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    if (canDirectInstagramStory) {
                        NeoButton(
                            onClick = {
                                if (isExporting) return@NeoButton
                                isExporting = true
                                scope.launch {
                                    val result = runCatching {
                                        withContext(Dispatchers.IO) {
                                            val storyBmp = StatsCardShareExporter.renderBitmap(
                                                context,
                                                progress,
                                                ShareCardFormat.STORY_9_16,
                                                palette,
                                            )
                                            try {
                                                StatsCardShareExporter.exportBitmapToUri(
                                                    context,
                                                    storyBmp,
                                                    ShareCardFormat.STORY_9_16,
                                                    palette,
                                                )
                                            } finally {
                                                storyBmp.recycle()
                                            }
                                        }
                                    }
                                    isExporting = false
                                    result.onSuccess { uri ->
                                        StatsCardShareExporter.launchInstagramStory(
                                            context,
                                            uri,
                                            imageCaption,
                                            palette,
                                        )
                                    }.onFailure {
                                        inlineFeedback = "Couldn't open Instagram Story. Try Share Image instead."
                                        onShowMessage("Couldn't open Instagram Story. Try Share Image instead.")
                                    }
                                }
                            },
                            enabled = !isExporting,
                            containerColor = palette.card,
                            contentColor = palette.textPrimary,
                            fillWidth = false,
                            minHeight = 48.dp,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.testTag("share_ig_story_button"),
                        ) {
                            CrownBrandIcon(
                                tint = palette.crownGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "IG Story",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Secondary Text & Clipboard Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NeoButton(
                        onClick = {
                            StatsCardShareExporter.launchTextShareChooser(context, summaryText)
                        },
                        containerColor = palette.card,
                        contentColor = palette.textPrimary,
                        minHeight = 48.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_text_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextFields,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Share Text", fontWeight = FontWeight.Bold)
                    }

                    NeoButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("Crown Grid Scorecard", summaryText),
                            )
                            inlineFeedback = "Scorecard copied to clipboard!"
                            onShowMessage("Scorecard copied to clipboard!")
                        },
                        containerColor = palette.card,
                        contentColor = palette.textPrimary,
                        minHeight = 48.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = palette.crownGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Copy Text", fontWeight = FontWeight.Bold)
                    }
                }

                AnimatedVisibility(visible = inlineFeedback != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.successEmerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_feedback_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.onCrownGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = inlineFeedback.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.onCrownGold,
                            )
                        }
                    }
                }
            }
        }
    }
}
