package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ImageCropAlignment
import com.example.data.ImageScaleMode
import com.example.data.PhotoEntity
import com.example.data.PhotoTransition
import com.example.data.WidgetDisplayMode
import com.example.data.WidgetSettings
import com.example.data.WidgetSizeType
import java.io.File

@Composable
fun WidgetPreviewSection(
    settings: WidgetSettings,
    activePhoto: PhotoEntity?,
    albumName: String,
    albumPhotoCount: Int,
    installedWidgetCount: Int,
    onSizeSelected: (WidgetSizeType) -> Unit,
    onNextPhotoClick: () -> Unit,
    onAddPhotosClick: () -> Unit,
    onPinWidgetClick: (WidgetSizeType) -> Unit,
    onSyncWidgetsClick: () -> Unit,
    onOpenAlbumsTab: (() -> Unit)? = null,
    onOpenCustomizeTab: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val animatedCorner by animateDpAsState(
        targetValue = settings.cornerRadiusDp.dp,
        animationSpec = spring(),
        label = "widget_corner_radius"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Authentic iOS Widget Gallery Sheet Stage
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Size Picker at top of Widget Gallery card
                IosSegmentedControl(
                    options = WidgetSizeType.entries,
                    selectedOption = settings.previewSize,
                    onOptionSelected = onSizeSelected,
                    labelProvider = { it.label },
                    testTagPrefix = "preview_size"
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Simulated iPhone Home Screen Widget Canvas
                val maxWidgetWidth = when (settings.previewSize) {
                    WidgetSizeType.SMALL -> 168.dp
                    WidgetSizeType.MEDIUM -> 336.dp
                    WidgetSizeType.LARGE -> 280.dp
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val frameShape = RoundedCornerShape(animatedCorner)
                    Box(
                        modifier = Modifier
                            .widthIn(max = maxWidgetWidth)
                            .fillMaxWidth()
                            .aspectRatio(settings.previewSize.aspectRatio)
                            .shadow(
                                elevation = 16.dp,
                                shape = frameShape,
                                ambientColor = Color.Black.copy(alpha = 0.16f),
                                spotColor = Color.Black.copy(alpha = 0.22f)
                            )
                            .clip(frameShape)
                            .background(Color(0xFF1C1C1E))
                            .border(
                                width = 0.5.dp,
                                color = Color.White.copy(alpha = 0.14f),
                                shape = frameShape
                            )
                            .clickable { onNextPhotoClick() }
                            .testTag("widget_live_preview_frame")
                    ) {
                        if (activePhoto != null) {
                            AnimatedContent(
                                targetState = activePhoto,
                                transitionSpec = {
                                    buildPhotoTransition(settings.transition)
                                },
                                label = "photo_widget_transition",
                                modifier = Modifier.fillMaxSize()
                            ) { photo ->
                                val alignment = when (settings.cropAlignment) {
                                    ImageCropAlignment.TOP -> BiasAlignment(0f, -0.85f)
                                    ImageCropAlignment.CENTER -> Alignment.Center
                                    ImageCropAlignment.BOTTOM -> BiasAlignment(0f, 0.85f)
                                }
                                val contentScale = when (settings.scaleMode) {
                                    ImageScaleMode.FILL -> ContentScale.Crop
                                    ImageScaleMode.FIT -> ContentScale.Fit
                                }

                                Box(modifier = Modifier.fillMaxSize()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(File(photo.localFilePath))
                                            .crossfade(false)
                                            .build(),
                                        contentDescription = photo.title,
                                        contentScale = contentScale,
                                        alignment = alignment,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Authentic subtle iOS bottom-left album memory caption only if user hasn't enabled corner button
                                    // Kept completely clean like native iOS Photos Widget
                                }
                            }

                            if (settings.showQuickNextButton) {
                                IconButton(
                                    onClick = onNextPhotoClick,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .testTag("preview_next_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SkipNext,
                                        contentDescription = "Next Photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = onAddPhotosClick)
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = "Add Photos",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "No Photos Selected",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Tap to add from Photos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Authentic iOS Home Screen Widget Label + Page Dots underneath the widget
                Text(
                    text = "Photo Widget",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Authentic iOS Widget Gallery Page Dots (• • •)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetSizeType.entries.forEach { size ->
                        val isCurrent = size == settings.previewSize
                        Box(
                            modifier = Modifier
                                .size(if (isCurrent) 7.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                                .clickable { onSizeSelected(size) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Authentic iOS Capsule "+ Add Widget" Button + Subtle Action Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onPinWidgetClick(settings.previewSize) },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("pin_widget_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add Widget",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add ${settings.previewSize.label} Widget",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Next photo pill button
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNextPhotoClick)
                            .testTag("cycle_photo_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.SkipNext,
                                contentDescription = "Next Photo",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Refresh / Sync widgets pill button
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onSyncWidgetsClick)
                            .testTag("sync_widget_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Sync Widgets",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Authentic iOS Edit Widget Summary Table (Inset Grouped)
        if (onOpenAlbumsTab != null && onOpenCustomizeTab != null) {
            IosGroupedSection(
                title = "Widget Configuration",
                footer = if (installedWidgetCount > 0) {
                    "$installedWidgetCount Photo Widget active on your Home Screen. Tap the widget preview above anytime to preview the next photo."
                } else {
                    "Tap \"Add ${settings.previewSize.label} Widget\" above to place this widget directly on your Android Home Screen."
                }
            ) {
                IosSettingsRow(
                    title = "Album",
                    icon = Icons.Outlined.PhotoLibrary,
                    iconBadgeColor = Color(0xFF007AFF),
                    onClick = onOpenAlbumsTab
                ) {
                    IosDisclosureValue(valueText = "$albumName ($albumPhotoCount)")
                }

                IosHairlineDivider()

                IosSettingsRow(
                    title = "Mode",
                    icon = Icons.Outlined.AutoAwesomeMotion,
                    iconBadgeColor = Color(0xFF34C759),
                    onClick = onOpenCustomizeTab
                ) {
                    IosDisclosureValue(valueText = settings.displayMode.label)
                }

                IosHairlineDivider()

                IosSettingsRow(
                    title = "Refresh",
                    icon = Icons.Outlined.Schedule,
                    iconBadgeColor = Color(0xFFFF9500),
                    onClick = onOpenCustomizeTab
                ) {
                    val refreshText = if (settings.displayMode == WidgetDisplayMode.MANUAL) {
                        "Manual Static"
                    } else if (!settings.slideshowEnabled) {
                        "Paused"
                    } else {
                        "${settings.interval.shortLabel} · ${settings.order.label}"
                    }
                    IosDisclosureValue(valueText = refreshText)
                }

                IosHairlineDivider()

                IosSettingsRow(
                    title = "Frame Style",
                    icon = Icons.Outlined.RoundedCorner,
                    iconBadgeColor = Color(0xFF5856D6),
                    onClick = onOpenCustomizeTab
                ) {
                    IosDisclosureValue(
                        valueText = "${settings.scaleMode.label} · ${settings.cornerRadiusDp}pt"
                    )
                }
            }
        }
    }
}

private fun buildPhotoTransition(transition: PhotoTransition): ContentTransform {
    return when (transition) {
        PhotoTransition.CROSSFADE -> {
            fadeIn(animationSpec = tween(320)) togetherWith fadeOut(animationSpec = tween(320))
        }
        PhotoTransition.SUBTLE_ZOOM -> {
            (fadeIn(tween(320)) + scaleIn(initialScale = 0.92f, animationSpec = tween(320))) togetherWith
                (fadeOut(tween(260)) + scaleOut(targetScale = 1.05f, animationSpec = tween(260)))
        }
        PhotoTransition.SMOOTH_SLIDE -> {
            (slideInHorizontally(tween(300)) { it / 2 } + fadeIn(tween(300))) togetherWith
                (slideOutHorizontally(tween(260)) { -it / 2 } + fadeOut(tween(260)))
        }
        PhotoTransition.NONE -> {
            EnterTransition.None togetherWith ExitTransition.None
        }
    }
}
