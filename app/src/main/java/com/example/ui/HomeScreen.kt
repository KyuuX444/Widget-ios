package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WidgetSizeType
import com.example.ui.components.AlbumGallerySection
import com.example.ui.components.CustomizationSection
import com.example.ui.components.WidgetPreviewSection
import com.example.ui.components.rememberPhotoPickerController

enum class IosTab(
    val title: String,
    val headerTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    WIDGET("Widget", "Photo Widget", Icons.Filled.Widgets, Icons.Outlined.Widgets),
    ALBUMS("Albums", "Albums", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    SETTINGS("Settings", "Settings", Icons.Filled.Tune, Icons.Outlined.Tune)
}

@Composable
fun HomeScreen(
    uiState: PhotoWidgetUiState,
    viewModel: PhotoWidgetViewModel,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showInstallGuideDialog by remember { mutableStateOf(false) }
    var currentTab by rememberSaveable { mutableStateOf(IosTab.WIDGET) }

    // Navigate back to the primary WIDGET tab when on secondary tabs
    BackHandler(enabled = currentTab != IosTab.WIDGET) {
        currentTab = IosTab.WIDGET
    }

    val photoPickerController = rememberPhotoPickerController(
        maxItems = 30,
        onPhotosSelected = { uris ->
            viewModel.importPhotos(uris)
        }
    )

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 760.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWideScreen) {
                    IosBottomTabBar(
                        currentTab = currentTab,
                        onTabSelected = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            if (isWideScreen) {
                // iPadOS-inspired 2-column Split View on Tablets / Foldables
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("home_lazy_column"),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        IosTopNavigationHeader(
                            title = "Photo Widget",
                            subtitle = "${uiState.selectedAlbum?.name ?: "Album"} · ${uiState.totalPhotoCount} Photos",
                            isImporting = uiState.isImporting,
                            onAddPhotosClick = { photoPickerController.pickFromGallery() },
                            onGuideClick = { showInstallGuideDialog = true },
                            modifier = Modifier.widthIn(max = 1100.dp)
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 1100.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                WidgetPreviewSection(
                                    settings = uiState.settings,
                                    activePhoto = uiState.activePhoto,
                                    albumName = uiState.selectedAlbum?.name ?: "Album",
                                    albumPhotoCount = uiState.currentAlbumPhotos.size,
                                    installedWidgetCount = uiState.installedWidgetCount,
                                    onSizeSelected = viewModel::setPreviewSize,
                                    onNextPhotoClick = viewModel::advanceToNextPhotoNow,
                                    onAddPhotosClick = { photoPickerController.pickFromGallery() },
                                    onPinWidgetClick = viewModel::requestPinWidgetToHomeScreen,
                                    onSyncWidgetsClick = viewModel::forceRefreshWidgets
                                )

                                CustomizationSection(
                                    settings = uiState.settings,
                                    onDisplayModeChange = viewModel::setDisplayMode,
                                    onSlideshowEnabledChange = viewModel::setSlideshowEnabled,
                                    onIntervalChange = viewModel::setSlideshowInterval,
                                    onOrderChange = viewModel::setSlideshowOrder,
                                    onCornerRadiusChange = viewModel::setCornerRadiusDp,
                                    onScaleModeChange = viewModel::setScaleMode,
                                    onCropAlignmentChange = viewModel::setCropAlignment,
                                    onTransitionChange = viewModel::setPhotoTransition,
                                    onShowQuickNextChange = viewModel::setShowQuickNextButton,
                                    onThemeModeChange = viewModel::setThemeMode
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                AlbumGallerySection(
                                    albums = uiState.albums,
                                    selectedAlbum = uiState.selectedAlbum,
                                    albumPhotoCounts = uiState.albumPhotoCounts,
                                    totalPhotoCount = uiState.totalPhotoCount,
                                    currentAlbumPhotos = uiState.currentAlbumPhotos,
                                    activePhotoId = uiState.activePhoto?.id ?: -1L,
                                    displayMode = uiState.settings.displayMode,
                                    onSelectAlbum = viewModel::selectAlbum,
                                    onCreateAlbum = viewModel::createAlbum,
                                    onRenameAlbum = viewModel::renameAlbum,
                                    onDeleteAlbum = viewModel::deleteAlbum,
                                    onPickFromGallery = { photoPickerController.pickFromGallery() },
                                    onPickFromFilesSaf = { photoPickerController.pickFromFilesSaf() },
                                    onSelectPhotoForWidget = viewModel::selectManualPhoto,
                                    onMovePhotoOrder = viewModel::movePhotoOrder,
                                    onDeletePhoto = viewModel::deletePhoto
                                )
                            }
                        }
                    }
                }
            } else {
                // iPhone iOS 18 Tabbed Layout with Large Title Navigation Bar
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "ios_tab_content",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) { tab ->
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("home_lazy_column"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        item {
                            IosTopNavigationHeader(
                                title = tab.headerTitle,
                                subtitle = when (tab) {
                                    IosTab.WIDGET -> "${uiState.selectedAlbum?.name ?: "Album"} · ${uiState.currentAlbumPhotos.size} Photos"
                                    IosTab.ALBUMS -> "${uiState.albums.size} Albums · ${uiState.totalPhotoCount} Total Photos"
                                    IosTab.SETTINGS -> "Slideshow, Frame & Appearance"
                                },
                                isImporting = uiState.isImporting,
                                onAddPhotosClick = { photoPickerController.pickFromGallery() },
                                onGuideClick = { showInstallGuideDialog = true },
                                modifier = Modifier.widthIn(max = 600.dp)
                            )
                        }

                        when (tab) {
                            IosTab.WIDGET -> {
                                item {
                                    WidgetPreviewSection(
                                        settings = uiState.settings,
                                        activePhoto = uiState.activePhoto,
                                        albumName = uiState.selectedAlbum?.name ?: "Album",
                                        albumPhotoCount = uiState.currentAlbumPhotos.size,
                                        installedWidgetCount = uiState.installedWidgetCount,
                                        onSizeSelected = viewModel::setPreviewSize,
                                        onNextPhotoClick = viewModel::advanceToNextPhotoNow,
                                        onAddPhotosClick = { photoPickerController.pickFromGallery() },
                                        onPinWidgetClick = viewModel::requestPinWidgetToHomeScreen,
                                        onSyncWidgetsClick = viewModel::forceRefreshWidgets,
                                        onOpenAlbumsTab = { currentTab = IosTab.ALBUMS },
                                        onOpenCustomizeTab = { currentTab = IosTab.SETTINGS },
                                        modifier = Modifier.widthIn(max = 600.dp)
                                    )
                                }
                            }

                            IosTab.ALBUMS -> {
                                item {
                                    AlbumGallerySection(
                                        albums = uiState.albums,
                                        selectedAlbum = uiState.selectedAlbum,
                                        albumPhotoCounts = uiState.albumPhotoCounts,
                                        totalPhotoCount = uiState.totalPhotoCount,
                                        currentAlbumPhotos = uiState.currentAlbumPhotos,
                                        activePhotoId = uiState.activePhoto?.id ?: -1L,
                                        displayMode = uiState.settings.displayMode,
                                        onSelectAlbum = viewModel::selectAlbum,
                                        onCreateAlbum = viewModel::createAlbum,
                                        onRenameAlbum = viewModel::renameAlbum,
                                        onDeleteAlbum = viewModel::deleteAlbum,
                                        onPickFromGallery = { photoPickerController.pickFromGallery() },
                                        onPickFromFilesSaf = { photoPickerController.pickFromFilesSaf() },
                                        onSelectPhotoForWidget = viewModel::selectManualPhoto,
                                        onMovePhotoOrder = viewModel::movePhotoOrder,
                                        onDeletePhoto = viewModel::deletePhoto,
                                        modifier = Modifier.widthIn(max = 600.dp)
                                    )
                                }
                            }

                            IosTab.SETTINGS -> {
                                item {
                                    CustomizationSection(
                                        settings = uiState.settings,
                                        onDisplayModeChange = viewModel::setDisplayMode,
                                        onSlideshowEnabledChange = viewModel::setSlideshowEnabled,
                                        onIntervalChange = viewModel::setSlideshowInterval,
                                        onOrderChange = viewModel::setSlideshowOrder,
                                        onCornerRadiusChange = viewModel::setCornerRadiusDp,
                                        onScaleModeChange = viewModel::setScaleMode,
                                        onCropAlignmentChange = viewModel::setCropAlignment,
                                        onTransitionChange = viewModel::setPhotoTransition,
                                        onShowQuickNextChange = viewModel::setShowQuickNextButton,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        modifier = Modifier.widthIn(max = 600.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInstallGuideDialog) {
        WidgetPlacementGuideDialog(
            onDismiss = { showInstallGuideDialog = false },
            onPinSize = { size ->
                showInstallGuideDialog = false
                viewModel.requestPinWidgetToHomeScreen(size)
            }
        )
    }
}

/**
 * Authentic iOS Top Navigation Action Bar + Large Title (`UINavigationBar.prefersLargeTitles`).
 */
@Composable
private fun IosTopNavigationHeader(
    title: String,
    subtitle: String,
    isImporting: Boolean,
    onAddPhotosClick: () -> Unit,
    onGuideClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        // Top UINavigationBar Button Row (iOS Blue text buttons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "How to Add",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onGuideClick)
                    .padding(vertical = 4.dp, horizontal = 4.dp)
                    .testTag("widget_guide_button")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(visible = isImporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onAddPhotosClick)
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .testTag("header_add_photos_pill"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add Photos",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Add Photos",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Large iOS Title
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 33.sp,
                letterSpacing = (-0.9).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Authentic iOS UITabBar with 0.5dp top hairline separator, 3 tabs (Widget, Albums, Settings),
 * iOS Blue active state, and proper bottom navigation bar window insets.
 */
@Composable
private fun IosBottomTabBar(
    currentTab: IosTab,
    onTabSelected: (IosTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosTab.entries.forEach { tab ->
                    val isSelected = tab == currentTab
                    val tint = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onTabSelected(tab) }
                            )
                            .padding(vertical = 4.dp)
                            .testTag("ios_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.title,
                            tint = tint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPlacementGuideDialog(
    onDismiss: () -> Unit,
    onPinSize: (WidgetSizeType) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Add to Home Screen",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose a widget size below to pin directly, or touch and hold an empty area on your Home Screen and select Widgets → Photo Widget.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetSizeType.entries.forEach { size ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPinSize(size) }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = size.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = size.gridLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
