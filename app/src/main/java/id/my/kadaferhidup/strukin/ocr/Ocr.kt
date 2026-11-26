package id.my.kadaferhidup.strukin.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import id.my.kadaferhidup.strukin.core.SusunBaris
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * OCR di HP dengan ML Kit (model ikut di APK, tanpa internet), lalu potongan teks
 * disusun ulang per baris berdasarkan posisinya di foto.
 */
object Ocr {
    suspend fun bacaTeks(context: Context, uri: Uri): String = withContext(Dispatchers.Default) {
        val gambar = InputImage.fromFilePath(context, uri)
        val pengenal = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val hasil: Text = suspendCancellableCoroutine { lanjut ->
                pengenal.process(gambar)
                    .addOnSuccessListener { lanjut.resumeWith(Result.success(it)) }
                    .addOnFailureListener { lanjut.resumeWith(Result.failure(it)) }
            }
            val potongan = ArrayList<SusunBaris.Potongan>()
            for (blok in hasil.textBlocks) {
                for (baris in blok.lines) {
                    val k = baris.boundingBox ?: continue
                    potongan.add(SusunBaris.Potongan(baris.text, k.left, k.top, k.right, k.bottom))
                }
            }
            SusunBaris.susun(potongan)
        } finally {
            pengenal.close()
        }
    }
}
