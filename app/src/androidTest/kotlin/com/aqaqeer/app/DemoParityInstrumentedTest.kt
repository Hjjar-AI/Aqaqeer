package com.aqaqeer.app

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import com.aqaqeer.app.admin.*
import com.aqaqeer.app.data.*
import com.aqaqeer.app.fixtures.SuiteProfile
import com.aqaqeer.app.reports.*
import com.aqaqeer.app.security.files.V1BackupEnvelope
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.*
import org.junit.Assert.*
import java.io.File
import java.util.UUID

/** Authored Android provider/font/Keystore checks; workflow 03 compiles but does not execute them. */
class DemoParityInstrumentedTest {
    private lateinit var profile: SuiteProfile
    private val documents = mutableListOf<Uri>()
    @Before fun setup() {
        Assume.assumeTrue(BuildConfig.IS_DEMO)
        profile = SuiteProfile(); DemoSession.reset(); DemoSession.setAdmin(true)
    }
    @After fun cleanup() {
        if (::profile.isInitialized) {
            documents.forEach { profile.context.contentResolver.delete(it, null, null) }
            profile.close(); DemoSession.reset(); DemoSession.setAdmin(false)
        }
    }
    private fun document(): Uri {
        val authority = InstrumentationRegistry.getInstrumentation().context.packageName + ".suite-documents"
        return Uri.parse("content://$authority/suite-demo-parity-${UUID.randomUUID()}").also { documents += it }
    }
    @Test fun demoExcelExportsEveryCapturedMedicationAndSummaryThroughRealProvider(): Unit = runBlocking {
        val reports = ReportRepository(profile.admin, DocumentOutput(profile.context), PdfReports(profile.context))
        val snapshot = reports.capture(ReportRequest(options = ReportOptions(names = ReportNames.ENGLISH)))
        val target = document(); reports.excel(target, snapshot)
        val book = profile.context.contentResolver.openInputStream(target)!!.use { ReportWorkbook.read(it) }
        book.assertStructure()
        val rows = book.rows("Medications").drop(1)
        assertEquals(40, rows.size)
        assertEquals(snapshot.medications.map { it.genericEn ?: it.genericAr.orEmpty() }, rows.map { it[1] })
        assertEquals(snapshot.medications.map { MedicationPresentation.statusLabel(snapshot.overall(it.id)) }, rows.map { it[4] })
        assertTrue(book.rows("Summary").contains(listOf(uiText(R.string.report_summary_pharmacy), snapshot.pharmacyName)))
        assertTrue(book.rows("Summary").contains(listOf(uiText(R.string.report_summary_source), uiText(R.string.report_source_published))))
        assertTrue(book.rows("Summary").contains(listOf(uiText(R.string.report_summary_count), "40")))
        assertTrue(book.rows("Summary").contains(listOf(uiText(R.string.home_publication_time_label),
            MedicationPresentation.timestamp(requireNotNull(snapshot.publishedAt), snapshot.timezone))))
        val text = (book.rows("Summary") + rows).flatten().joinToString("\n")
        for (excluded in listOf("botToken", "snapshotKey", "UNKNOWN")) assertFalse(excluded, text.contains(excluded))
    }
    @Test fun demoPdfExportsAllPresetsThroughRealProviderWithRenderableA5Pages(): Unit = runBlocking {
        val reports = ReportRepository(profile.admin, DocumentOutput(profile.context), PdfReports(profile.context))
        for (preset in ReportPreset.entries) {
            val snapshot = reports.capture(ReportRequest(preset, DemoSession.authorized().catalog.sections.first().id))
            val target = document(); reports.pdf(target, snapshot)
            val file = File(profile.root, "${preset.name}.pdf")
            profile.context.contentResolver.openInputStream(target)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
                assertTrue(renderer.pageCount >= 1)
                for (index in 0 until renderer.pageCount) renderer.openPage(index).use { page ->
                    assertEquals(420, page.width); assertEquals(595, page.height)
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    try {
                        bitmap.eraseColor(Color.WHITE); page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val pixels = IntArray(bitmap.width * bitmap.height)
                        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                        assertTrue("Every exported page contains content", pixels.count { it != Color.WHITE } > 100)
                    } finally { bitmap.recycle() }
                }
            }
        }
    }
    @Test fun demoBackupRestoreDoesNotAuthorizeOrMutateInstalledCatalog(): Unit = runBlocking {
        profile.ready()
        val installed = profile.admin.transaction { Triple(it.catalog(), it.deviceIdentity(), it.pending()) }
        DemoSession.edit { c, _, _, _ -> c.copy(medications = c.medications.mapIndexed { i, med -> if (i == 0) med.copy(note = "demo archive") else med }) }
        val saved = DemoSession.authorized(); val target = document(); val files = DemoFiles(profile.context)
        files.exportBackup(target, "demo backup pass".toCharArray(), "demo backup pass".toCharArray())
        val input = requireNotNull(profile.context.contentResolver.openInputStream(target))
        // Independently inspect the small synthetic file without applying the Standard app's reserve.
        V1BackupEnvelope { 8L * 1024 * 1024 }.read(input, profile.root, "demo backup pass".toCharArray()).use { archive ->
            val payload = archive.input().bufferedReader(Charsets.UTF_8).use { it.readText() }
            assertTrue(Json.parseToJsonElement(payload).jsonObject.getValue("history").jsonArray.isEmpty())
        }
        DemoSession.publish()
        val localHistory = DemoSession.initialize().history
        assertTrue(localHistory.isNotEmpty())
        files.restoreBackup(target, "demo backup pass".toCharArray(), saved.catalog.pharmacy!!.name, true)
        assertEquals(saved.catalog, DemoSession.initialize().catalog)
        assertEquals(localHistory, DemoSession.initialize().history)
        assertFalse(DemoSession.initialize().admin); assertTrue(DemoSession.initialize().restorePaused)
        assertEquals(installed, profile.admin.transaction { Triple(it.catalog(), it.deviceIdentity(), it.pending()) })
    }
    @Test fun leavingDemoInvalidatesCsvResultsForTheNextWorkspace(): Unit = runBlocking {
        val output = DocumentOutput(profile.context)
        val resolver = profile.context.contentResolver
        val source = document()
        requireNotNull(resolver.openOutputStream(source, "wt")).use {
            it.write("genericEn,strength\nBefore reset,10 mg\nNeeds correction,".toByteArray())
        }
        val importer = CsvImportRepository(profile.admin, output, profile.context)
        val session = importer.selectValid(importer.load(source))
        val results = mutableListOf<CsvRowResult>()
        importer.commit(session) { results += it }
        assertEquals(listOf(CsvOutcome.CREATED, CsvOutcome.FAILED), results.map { it.outcome })
        val finished = CsvImportState(session, results.associateBy { it.number }, true)
        val target = document()
        importer.exportResults(target, finished, retry = true)
        val preserved = requireNotNull(resolver.openInputStream(target)).use { it.readBytes() }
        assertEquals("Needs correction", CsvCodec.read(preserved.inputStream()) {}.records.single().cells.first())

        val previous = DemoSession.authorized()
        profile.admin.leave(requireNotNull(previous.catalog.pharmacy).name, true)
        assertFalse(DemoSession.initialize().admin)
        profile.admin.promote("1234".toCharArray())
        val next = DemoSession.authorized()
        assertEquals(previous.catalog.pharmacy?.pharmacyId, next.catalog.pharmacy?.pharmacyId)
        assertNotEquals(previous.workspaceId, next.workspaceId)
        assertFalse(next.catalog.medications.any { it.genericEn == "Before reset" })
        for (retry in listOf(false, true)) {
            assertThrows(IllegalStateException::class.java) {
                runBlocking { importer.exportResults(target, finished, retry) }
            }
            assertArrayEquals(preserved, requireNotNull(resolver.openInputStream(target)).use { it.readBytes() })
        }
    }
}
