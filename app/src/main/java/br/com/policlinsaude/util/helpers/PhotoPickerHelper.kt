package br.com.policlinsaude.util.helpers

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import br.com.policlinsaude.R
import br.com.policlinsaude.ui.dialogs.BottomSheetCommon
import java.io.File
import java.io.FileOutputStream

/**
 * Helper para seleção/tomada de imagem (câmera ou galeria).
 * Migrado/adaptado de `_legacy/.../core/helper/photoHelper.kt`.
 */
class PhotoPickerHelper(
    private val fragment: Fragment,
    private val onImageSelected: (Bitmap, File) -> Unit,
    private val onError: (String) -> Unit = {}
) {

    enum class Mode { CAMERA, GALLERY, CAMERA_AND_GALLERY }

    private var cameraFile: File? = null

    private val galleryLauncher =
        fragment.registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                val file = copyUriToCache(uri)
                val bitmap = decodeAndValidateImage(file)
                onImageSelected(bitmap, file)
            } catch (e: Exception) {
                onError(e.message ?: "Não foi possível carregar a imagem selecionada.")
            }
        }

    private val cameraLauncher =
        fragment.registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val file = cameraFile
            if (!success || file == null) {
                file?.delete()
                cameraFile = null
                return@registerForActivityResult
            }
            try {
                // Fotos de câmeras atuais costumam exceder 2 MB; re-encode para JPEG
                // otimizado (máx. 1920x1080) para não rejeitar o anexo no fluxo.
                val optimizedFile = reencodeCameraPhoto(file)
                file.delete()
                val bitmap = decodeAndValidateImage(optimizedFile)
                onImageSelected(bitmap, optimizedFile)
            } catch (e: Exception) {
                file.delete()
                onError(e.message ?: "Não foi possível processar a foto tirada.")
            } finally {
                cameraFile = null
            }
        }

    private val cameraPermissionLauncher =
        fragment.registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                launchCamera()
            } else {
                onError("Permissão da câmera negada. Autorize o acesso à câmera para tirar uma foto.")
            }
        }

    fun open(mode: Mode) {
        when (mode) {
            Mode.CAMERA -> openCameraWithPermission()
            Mode.GALLERY -> openGallery()
            Mode.CAMERA_AND_GALLERY -> showChooser()
        }
    }

    /**
     * Apresenta um BottomSheet para o usuário escolher a origem da imagem:
     * câmera (foto na hora), galeria ou cancelar.
     * Reaproveita o [BottomSheetCommon] já existente no app.
     */
    private fun showChooser() {
        val context = fragment.requireContext()
        BottomSheetCommon(
            title = context.getString(R.string.text_image_chooser_title),
            description = "",
            list = mutableListOf(
                context.getString(R.string.text_foto_camera),
                context.getString(R.string.text_foto_galeria),
                context.getString(R.string.action_cancel)
            ),
            isVisibleButtonApply = false,
            isVisibleClearFilter = false,
        ).apply {
            onItemSelected = { item ->
                when (item) {
                    context.getString(R.string.text_foto_camera) -> openCameraWithPermission()
                    context.getString(R.string.text_foto_galeria) -> openGallery()
                }
                dismissAllowingStateLoss()
            }
        }.show(fragment.childFragmentManager, "photo_chooser_bottom_sheet")
    }

    fun openGallery() {
        galleryLauncher.launch("image/*")
    }

    private fun openCameraWithPermission() {
        val context = fragment.requireContext()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchCamera() {
        try {
            val context = fragment.requireContext()
            cameraFile = File.createTempFile("camera_", ".jpg", context.cacheDir)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cameraFile!!
            )
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            cameraFile?.delete()
            cameraFile = null
            onError("Não foi possível abrir a câmera.")
        }
    }

    /**
     * Re-encode da foto capturada para JPEG otimizado (máx. 1920x1080, qualidade 85),
     * garantindo que o arquivo final fique dentro do limite de 2 MB do fluxo de anexos.
     */
    private fun reencodeCameraPhoto(source: File): File {
        val decoded = decodeScaledBitmap(source.absolutePath)
            ?: throw IllegalArgumentException(
                "Não foi possível interpretar a foto capturada. Tente novamente."
            )

        val ratio = minOf(
            MAX_CAMERA_WIDTH.toDouble() / decoded.width,
            MAX_CAMERA_HEIGHT.toDouble() / decoded.height,
            1.0
        )
        val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (ratio < 1.0) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        } else {
            decoded
        }

        val context = fragment.requireContext()
        val optimized = File.createTempFile("camera_optimized_", ".jpg", context.cacheDir)
        try {
            FileOutputStream(optimized).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, output)
            }
        } finally {
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        }
        return optimized
    }

    /** Decode com amostragem (inSampleSize) para evitar OOM em fotos grandes da câmera. */
    private fun decodeScaledBitmap(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= MAX_CAMERA_WIDTH ||
            bounds.outHeight / (sampleSize * 2) >= MAX_CAMERA_HEIGHT
        ) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(path, options)
    }

    private fun copyUriToCache(uri: Uri): File {
        val context = fragment.requireContext()
        val mimeType = context.contentResolver.getType(uri)
        if (mimeType != null && mimeType != "image/jpeg" && mimeType != "image/png" && mimeType != "image/webp") {
            throw IllegalArgumentException("Formato de imagem não suportado. Selecione uma imagem JPG, PNG ou WEBP.")
        }

        val file = File.createTempFile("gallery_", ".jpg", context.cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Não foi possível acessar a imagem selecionada.")
        return file
    }

    private fun decodeAndValidateImage(file: File): Bitmap {
        if (!file.exists() || file.length() == 0L) {
            throw IllegalStateException("O arquivo da imagem está vazio ou não existe.")
        }
        if (file.length() > MAX_FILE_SIZE) {
            throw IllegalArgumentException("A imagem não pode ter mais de 2 MB.")
        }

        val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            ?: throw IllegalArgumentException("Não foi possível interpretar a imagem. Selecione outra imagem.")

        if (bitmap.width <= 0 || bitmap.height <= 0) {
            bitmap.recycle()
            throw IllegalArgumentException("A imagem selecionada possui dimensões inválidas.")
        }
        if (bitmap.width < MIN_IMAGE_SIZE || bitmap.height < MIN_IMAGE_SIZE) {
            bitmap.recycle()
            throw IllegalArgumentException("A imagem é muito pequena. Selecione uma imagem com pelo menos ${MIN_IMAGE_SIZE}x${MIN_IMAGE_SIZE} pixels.")
        }
        return bitmap
    }

    companion object {
        private const val MAX_FILE_SIZE = 2L * 1024L * 1024L
        private const val MIN_IMAGE_SIZE = 100
        private const val MAX_CAMERA_WIDTH = 1920
        private const val MAX_CAMERA_HEIGHT = 1080
    }
}