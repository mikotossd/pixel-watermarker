package com.pixelwatermarker.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContract

/**
 * Same system photo picker as [androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia],
 * but it also asks the picker for location metadata.
 *
 * The Photo Picker hands out wrapper URIs whose GPS block stays redacted even when the app
 * holds ACCESS_MEDIA_LOCATION; MediaProvider only exposes the original bytes when the picker
 * itself was asked for location access (android.provider.extra.REQUEST_LOCATION_METADATA_ACCESS).
 * The picker then lets the user decide whether to share the location of that photo.
 */
class PickImageWithLocation : ActivityResultContract<Unit, android.net.Uri?>() {

    override fun createIntent(context: Context, input: Unit): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Intent(MediaStore.ACTION_PICK_IMAGES).apply {
                type = "image/*"
                putExtra(EXTRA_REQUEST_LOCATION_METADATA_ACCESS, true)
            }
        } else {
            // Android 12 and older have no system picker; the document picker exposes the
            // original file (and therefore its GPS tags when the permission is granted).
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
        }

    override fun parseResult(resultCode: Int, intent: Intent?): android.net.Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null

    private companion object {
        /**
         * Platform extra used by the Android photo picker; the constant is not part of the
         * public SDK yet, so it is spelled out here (same value androidx.photopicker sends).
         */
        const val EXTRA_REQUEST_LOCATION_METADATA_ACCESS =
            "android.provider.extra.REQUEST_LOCATION_METADATA_ACCESS"
    }
}
