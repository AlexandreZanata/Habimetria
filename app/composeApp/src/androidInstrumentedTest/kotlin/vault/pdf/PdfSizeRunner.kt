package vault.pdf

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import android.os.Debug
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toPath
import java.io.File
import vault.api.AppContext
import vault.local.*

// Measures a Report made of camera-like photos in an isolated folder.
// Argument: photos (default 30).
class PdfSizeRunner : Instrumentation() {
    private var photos = 30

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        photos = arguments?.getString("photos")?.toIntOrNull() ?: photos
        start()
    }

    override fun onStart() {
        val result = Bundle()
        try {
            runBlocking {
                AppContext.app = targetContext.applicationContext
                val dir = File(targetContext.filesDir, "pdf-size-probe").absolutePath
                val fs = FileSystem.SYSTEM
                fs.deleteRecursively(dir.toPath()); fs.createDirectories("$dir/vault".toPath())
                val session = openLocalSession(dir)
                val signer = platformSigner(dir)
                val generator = ReportGenerator(session.db, dir, session.originals, session.derivatives, signer)
                val inspection = seedDeviceInspection(session, technical = false, photoCount = photos, textured = true)
                LocalSealer(session.db, session.originals, signer).seal(inspection)
                var peakPss = Debug.getPss()
                val started = System.nanoTime()
                val report = generator.generate(inspection, AndroidPlanRenderer(),
                    onProgress = { _, _ -> peakPss = maxOf(peakPss, Debug.getPss()) })
                val pdf = File(generator.pdfPath(report.id))
                check(generator.verify(report.id).allOk())
                pdf.copyTo(File(dir, "report.pdf"), overwrite = true)
                result.putString("size", "photos=$photos pdfBytes=${pdf.length()} " +
                    "elapsedMs=${(System.nanoTime() - started) / 1_000_000} peakPssKb=$peakPss")
                session.close()
            }
            finish(Activity.RESULT_OK, result)
        } catch (e: Throwable) {
            result.putString("failure", e.stackTraceToString())
            finish(Activity.RESULT_CANCELED, result)
        }
    }
}
