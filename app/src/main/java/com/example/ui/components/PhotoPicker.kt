package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Modular PhotoPicker controller supporting both:
 * 1. Android Photo Picker (`PickMultipleVisualMedia`) — zero permissions, native gallery sheet.
 * 2. Storage Access Framework (`OpenMultipleDocuments`) — browse file system / cloud folders.
 */
class PhotoPickerController(
    private val launchPhotoPicker: () -> Unit,
    private val launchSafDocumentPicker: () -> Unit
) {
    fun pickFromGallery() {
        launchPhotoPicker()
    }

    fun pickFromFilesSaf() {
        launchSafDocumentPicker()
    }
}

@Composable
fun rememberPhotoPickerController(
    maxItems: Int = 25,
    onPhotosSelected: (List<Uri>) -> Unit
): PhotoPickerController {
    val visualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = maxItems)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onPhotosSelected(uris)
        }
    }

    val safDocumentsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onPhotosSelected(uris)
        }
    }

    return remember(visualMediaLauncher, safDocumentsLauncher) {
        PhotoPickerController(
            launchPhotoPicker = {
                visualMediaLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            launchSafDocumentPicker = {
                safDocumentsLauncher.launch(arrayOf("image/*"))
            }
        )
    }
}
