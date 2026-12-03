package pe.tuempuje.app.profile

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.Writer
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import pe.tuempuje.app.domain.model.ResumePrivacy
import pe.tuempuje.app.domain.model.ResumeSource

/** Extraction is local, bounded and serialized. Nothing is transmitted by this class. */
class ResumeTextExtractor(context: Context) {
    private val appContext = context.applicationContext
    companion object { private val lock = Mutex() }
    suspend fun extract(uri: Uri, knownIdentity: List<String> = emptyList()): ResumeSource = lock.withLock {
        withContext(Dispatchers.IO) {
            val coroutine = currentCoroutineContext()
            val bytes = readCvForAnalysis(appContext.contentResolver, uri)
            PDFBoxResourceLoader.init(appContext)
            val memory = MemoryUsageSetting.setupTempFileOnly().setTempDir(appContext.cacheDir)
            PDDocument.load(bytes.inputStream(), memory).use { document ->
                require(!document.isEncrypted) { "Este PDF está protegido. Usa una copia sin contraseña" }
                require(document.numberOfPages in 1..20) { "Elige un CV de hasta 20 páginas" }
                val output = StringBuilder()
                val writer = object : Writer() {
                    override fun write(chars: CharArray, offset: Int, length: Int) {
                        coroutine.ensureActive()
                        require(output.length + length <= 60_000) { "El CV contiene demasiado texto. Elige una versión más breve" }
                        output.append(chars, offset, length)
                    }
                    override fun flush() = Unit
                    override fun close() = Unit
                }
                PDFTextStripper().apply { sortByPosition = true }.writeText(document, writer)
                val (minimized, removed) = ResumePrivacy.minimize(output.toString(), knownIdentity)
                val hash = MessageDigest.getInstance("SHA-256").digest(minimized.toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                ResumeSource(minimized, document.numberOfPages, removed, hash)
            }
        }
    }
}
