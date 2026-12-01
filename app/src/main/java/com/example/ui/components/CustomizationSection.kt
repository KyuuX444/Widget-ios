package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ImageCropAlignment
import com.example.data.ImageScaleMode
import com.example.data.PhotoTransition
import com.example.data.SlideshowInterval
import com.example.data.SlideshowOrder
import com.example.data.ThemeMode
import com.example.data.WidgetDisplayMode
import com.example.data.WidgetSettings
import kotlin.math.roundToInt

@Composable
fun CustomizationSection(
    settings: WidgetSettings,
    onDisplayModeChange: (WidgetDisplayMode) -> Unit,
    onSlideshowEnabledChange: (Boolean) -> Unit,
    onIntervalChange: (SlideshowInterval) -> Unit,
    onOrderChange: (SlideshowOrder) -> Unit,
    onCornerRadiusChange: (Int) -> Unit,
    onScaleModeChange: (ImageScaleMode) -> Unit,
    onCropAlignmentChange: (ImageCropAlignment) -> Unit,
    onTransitionChange: (PhotoTransition) -> Unit,
    onShowQuickNextChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. DISPLAY MODE & SLIDESHOW (iOS Settings Inset Grouped)
        IosGroupedSection(
            title = "Display Mode & Slideshow",
            footer = if (settings.displayMode == WidgetDisplayMode.MANUAL) {
                "Manual Mode: Displays the single photo you choose in your album without automatic rotation."
            } else {
                "Automatic Mode: Rotates photos every ${settings.interval.label.lowercase()} in the background."
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(29.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF007AFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesomeMotion,
                                contentDescription = "Mode",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(13.dp))
                        Text(
                            text = "Widget Mode",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Box(modifier = Modifier.width(175.dp)) {
                        IosSegmentedControl(
                            options = WidgetDisplayMode.entries,
                            selectedOption = settings.displayMode,
                            onOptionSelected = onDisplayModeChange,
                            labelProvider = { it.label },
                            testTagPrefix = "display_mode"
                        )
                    }
                }
            }

            AnimatedVisibility(visible = settings.displayMode == WidgetDisplayMode.AUTOMATIC) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    IosHairlineDivider(startIndent = 58.dp)

                    // Automatic Slideshow Toggle
                    IosSettingsRow(
                        title = "Slideshow Rotation",
                        icon = Icons.Outlined.Schedule,
                        iconBadgeColor = Color(0xFF34C759)
                    ) {
                        IosSwitch(
                            checked = settings.slideshowEnabled,
                            onCheckedChange = onSlideshowEnabledChange,
                            modifier = Modifier.testTag("slideshow_toggle_switch")
                        )
                    }

                    IosHairlineDivider(startIndent = 58.dp)

                    // Playback Order: Sequential vs Shuffle
                    IosSettingsRow(
                        title = "Order",
                        icon = Icons.Outlined.Shuffle,
                        iconBadgeColor = Color(0xFF5856D6)
                    ) {
                        Box(modifier = Modifier.width(175.dp)) {
                            IosSegmentedControl(
                                options = SlideshowOrder.entries,
                                selectedOption = settings.order,
                                onOptionSelected = onOrderChange,
                                labelProvider = { it.label },
                                testTagPrefix = "slideshow_order"
                            )
                        }
                    }

                    IosHairlineDivider(startIndent = 58.dp)

                    // Interval Selector (5m, 15m, 30m, 1h, 6h, 12h, 24h)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Refresh Interval",
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = settings.interval.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SlideshowInterval.entries.forEach { interval ->
                                val isSelected = interval == settings.interval
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color(0xFF767680).copy(alpha = 0.14f)
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onIntervalChange(interval) }
                                        .testTag("interval_chip_${interval.shortLabel}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = interval.shortLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                Color.White
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. FRAME & IMAGE CUSTOMIZATION
        IosGroupedSection(
            title = "Frame & Content",
            footer = "iOS default widget curvature uses a 26pt squircle with edge-to-edge Fill."
        ) {
            // Fit / Fill Mode
            IosSettingsRow(
                title = "Content Mode",
                icon = Icons.Outlined.AspectRatio,
                iconBadgeColor = Color(0xFFFF9500)
            ) {
                Box(modifier = Modifier.width(150.dp)) {
                    IosSegmentedControl(
                        options = ImageScaleMode.entries,
                        selectedOption = settings.scaleMode,
                        onOptionSelected = onScaleModeChange,
                        labelProvider = { it.label },
                        testTagPrefix = "scale_mode"
                    )
                }
            }

            AnimatedVisibility(visible = settings.scaleMode == ImageScaleMode.FILL) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    IosHairlineDivider(startIndent = 58.dp)

                    IosSettingsRow(
                        title = "Crop Focus",
                        icon = Icons.Outlined.Crop,
                        iconBadgeColor = Color(0xFFFF2D55)
                    ) {
                        Box(modifier = Modifier.width(195.dp)) {
                            IosSegmentedControl(
                                options = ImageCropAlignment.entries,
                                selectedOption = settings.cropAlignment,
                                onOptionSelected = onCropAlignmentChange,
                                labelProvider = {
                                    when (it) {
                                        ImageCropAlignment.CENTER -> "Center"
                                        ImageCropAlignment.TOP -> "Top"
                                        ImageCropAlignment.BOTTOM -> "Bottom"
                                    }
                                },
                                testTagPrefix = "crop_alignment"
                            )
                        }
                    }
                }
            }

            IosHairlineDivider(startIndent = 58.dp)

            // Corner Radius Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(29.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF5AC8FA)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RoundedCorner,
                                contentDescription = "Corner Radius",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(13.dp))
                        Text(
                            text = "Corner Radius",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${settings.cornerRadiusDp} pt",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Slider(
                    value = settings.cornerRadiusDp.toFloat(),
                    onValueChange = { onCornerRadiusChange(it.roundToInt()) },
                    valueRange = 0f..44f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("corner_radius_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "0pt", 16 to "16pt", 26 to "iOS 26pt", 36 to "36pt").forEach { (ptVal, label) ->
                        val active = settings.cornerRadiusDp == ptVal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else Color(0xFF767680).copy(alpha = 0.14f)
                                )
                                .clickable { onCornerRadiusChange(ptVal) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            IosHairlineDivider(startIndent = 58.dp)

            // Transition Style
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(29.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFFAF52DE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Animation,
                            contentDescription = "Transition",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(13.dp))
                    Text(
                        text = "Preview Transition",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IosSegmentedControl(
                    options = PhotoTransition.entries,
                    selectedOption = settings.transition,
                    onOptionSelected = onTransitionChange,
                    labelProvider = {
                        when (it) {
                            PhotoTransition.CROSSFADE -> "Fade"
                            PhotoTransition.SUBTLE_ZOOM -> "Scale"
                            PhotoTransition.SMOOTH_SLIDE -> "Slide"
                            PhotoTransition.NONE -> "None"
                        }
                    },
                    testTagPrefix = "photo_transition"
                )
            }

            IosHairlineDivider(startIndent = 58.dp)

            // Quick Next Hotspot Button on Widget (Off by default for pure iOS borderless look)
            IosSettingsRow(
                title = "Show Skip Button on Widget",
                subtitle = "Keep off for pure borderless iOS look",
                icon = Icons.Outlined.TouchApp,
                iconBadgeColor = Color(0xFF8E8E93)
            ) {
                IosSwitch(
                    checked = settings.showQuickNextButton,
                    onCheckedChange = onShowQuickNextChange,
                    modifier = Modifier.testTag("quick_next_button_switch")
                )
            }
        }

        // 3. APPEARANCE (LIGHT / DARK / SYSTEM MODE)
        IosGroupedSection(
            title = "Appearance"
        ) {
            IosSettingsRow(
                title = "Theme",
                icon = Icons.Outlined.DarkMode,
                iconBadgeColor = Color(0xFF1C1C1E)
            ) {
                Box(modifier = Modifier.width(195.dp)) {
                    IosSegmentedControl(
                        options = ThemeMode.entries,
                        selectedOption = settings.themeMode,
                        onOptionSelected = onThemeModeChange,
                        labelProvider = { it.label },
                        testTagPrefix = "theme_mode"
                    )
                }
            }
        }
    }
}
