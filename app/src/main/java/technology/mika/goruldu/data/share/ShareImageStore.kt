package technology.mika.goruldu.data.share

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import technology.mika.goruldu.data.AppConfig
import technology.mika.goruldu.di.IoDispatcher

/** Writes rendered share cards: to the cache for the share sheet, or to the gallery through MediaStore. */
@Singleton
class ShareImageStore @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    /** Saving without a storage permission needs scoped storage, which starts at API 29. */
    val canSaveToGallery: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    @Throws(IOException::class)
    suspend fun writeForSharing(bitmap: Bitmap): Uri = withContext(io) {
        val directory = File(context.cacheDir, SHARE_DIRECTORY)
        if (!directory.exists() && !directory.mkdirs()) throw IOException("share directory could not be created")
        val file = File(directory, SHARE_FILE)
        file.outputStream().use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)) {
                throw IOException("bitmap could not be encoded")
            }
        }
        FileProvider.getUriForFile(context, context.packageName + AppConfig.FILE_PROVIDER_SUFFIX, file)
    }

    @Throws(IOException::class)
    suspend fun saveToGallery(bitmap: Bitmap) = withContext(io) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) throw IOException("gallery saving needs API 29")
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, GALLERY_PREFIX + System.currentTimeMillis() + PNG_EXTENSION)
            put(MediaStore.Images.Media.MIME_TYPE, PNG_MIME_TYPE)
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + File.separator + GALLERY_FOLDER)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: throw IOException("gallery entry could not be created")
        try {
            val output = resolver.openOutputStream(uri) ?: throw IOException("gallery entry could not be opened")
            output.use {
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it)) {
                    throw IOException("bitmap could not be encoded")
                }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (exception: IOException) {
            resolver.delete(uri, null, null)
            throw exception
        }
    }

    companion object {
        const val PNG_MIME_TYPE = "image/png"
        private const val SHARE_DIRECTORY = "shared"
        private const val SHARE_FILE = "goruldu-karne.png"
        private const val GALLERY_FOLDER = "Goruldu"
        private const val GALLERY_PREFIX = "goruldu-"
        private const val PNG_EXTENSION = ".png"
        private const val PNG_QUALITY = 100
    }
}
