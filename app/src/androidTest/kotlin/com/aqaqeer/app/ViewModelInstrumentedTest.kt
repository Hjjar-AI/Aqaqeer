package com.aqaqeer.app

import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.UiAutomation
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.ParcelFileDescriptor
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import com.aqaqeer.app.admin.*
import com.aqaqeer.app.data.*
import com.aqaqeer.app.fixtures.*
import com.aqaqeer.app.maintenance.*
import com.aqaqeer.app.reports.*
import com.aqaqeer.app.security.files.EnvelopeReader
import com.aqaqeer.app.sync.SnapshotReadClient
import com.aqaqeer.app.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipInputStream

class ViewModelInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var p: SuiteProfile
    private lateinit var vm: CatalogViewModel
    private lateinit var remote: SuiteRemote
    private val models = ViewModelStore()
    private val saved = SavedStateHandle()
    private fun main(action: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(action)
    @Before fun setup(): Unit = runBlocking {
        Assume.assumeFalse(BuildConfig.IS_DEMO); p = SuiteProfile(); p.create(); remote = SuiteRemote()
        val reads = SnapshotReadClient(remote, EnvelopeReader(p.root))
        val prefs = DisplayPreferences(p.context); val output = DocumentOutput(p.context)
        val imports = CsvImportRepository(p.admin,output,p.context)
        val reports = ReportRepository(p.admin,output,PdfReports(p.context))
        val maintenance = MaintenanceCoordinator(MaintenanceStore(p.secure),MaintenanceStage(p.context),p.admin,reads,remote,remote,remote,p.requirements,p.backups,p.context)
        main {
            val owner = object : ViewModelStoreOwner { override val viewModelStore = models }
            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    CatalogViewModel(p.repository,prefs,saved,ConnectionImportRepository(p.context,p.repository,p.secure,reads,p.requirements),
                        SnapshotRefreshRepository(p.factory,p.secure,reads,p.requirements,p.context),HistoryRepository(p.factory),imports,reports,
                        p.admin,p.sharing(remote),p.backups,maintenance,PinChanges(p.admin,MaintenanceStore(p.secure)),p.context) as T
            }
            vm = ViewModelProvider(owner,factory)[CatalogViewModel::class.java]
        }
        withTimeout(15000) { vm.state.first { it.catalog is CatalogState.Ready } }
    }
    @After fun cleanup() { if (::vm.isInitialized) main { models.clear() }; if (::p.isInitialized) p.close() }

    @Test fun sameScientificNameDetailRespectsReaderStockAndBackNavigation(): Unit = runBlocking {
        p.admin.saveTaxonomy("section", null, "الفرع الثاني", null)
        p.admin.saveTaxonomy("section", null, "الفرع المغلق", null)
        val original = p.medication("Same scientific name")
        val initialCatalog = p.ready().catalog
        val primary = initialCatalog.sections.single { it.nameAr == "الرئيسي" }
        val secondary = initialCatalog.sections.single { it.nameAr == "الفرع الثاني" }
        val closed = initialCatalog.sections.single { it.nameAr == "الفرع المغلق" }
        val otherForm = initialCatalog.forms.first { it.id != original.formId }
        val limited = original.copy(id = UUID.randomUUID().toString(), strength = "20 mg")
        val available = original.copy(id = UUID.randomUUID().toString(), formId = otherForm.id)
        val unavailable = original.copy(id = UUID.randomUUID().toString(), strength = "30 mg")
        val formatted = original.copy(id = UUID.randomUUID().toString(), strength = "١٠MG", brand = "Other brand")
        val unrelated = original.copy(id = UUID.randomUUID().toString(), genericEn = "Unrelated scientific name", strength = "40 mg")
        p.admin.saveMedication(limited, initialAvailability = mapOf(primary.id to AvailabilityStatus.OUT,
            secondary.id to AvailabilityStatus.LOW))
        p.admin.saveMedication(available)
        p.admin.saveMedication(unavailable, initialAvailability = mapOf(primary.id to AvailabilityStatus.OUT,
            secondary.id to AvailabilityStatus.OUT))
        p.admin.saveMedication(formatted)
        p.admin.saveMedication(unrelated)
        p.admin.saveTaxonomy("section", closed.id, closed.nameAr, null, active = false)
        p.publish(remote)
        val published = p.ready().catalog
        assertEquals(AvailabilityStatus.AVAILABLE, published.status(unavailable.id, closed.id))
        assertFalse(published.sections.single { it.id == closed.id }.isActive)
        p.admin.transaction { dao ->
            val identity = requireNotNull(dao.deviceIdentity())
            dao.updateDeviceIdentity(identity.copy(adminMode = false))
        }
        withTimeout(15_000) {
            vm.state.first { state ->
                val ready = state.catalog as? CatalogState.Ready
                ready != null && !ready.admin && ready.catalog.status(limited.id, secondary.id) == AvailabilityStatus.LOW
            }
        }
        main { vm.navigate(Route.Medication(original.id)) }
        compose.setContent { Box(Modifier.width(360.dp)) { AqaqeerApp(vm) } }
        val detail = compose.onNodeWithTag("medication_detail")
        val limitedStrength = hasText("20 mg", substring = true)
        detail.performScrollToNode(limitedStrength)
        compose.onNode(hasClickAction() and limitedStrength)
            .assertIsDisplayed().assertTextContains(uiText(R.string.status_low))
            .assertTextContains(secondary.nameAr).assert(hasText(primary.nameAr).not())
            .assert(hasText(closed.nameAr).not()).performClick()
        compose.waitUntil(5_000) { vm.state.value.destination == Route.Medication(limited.id) }
        compose.onNodeWithTag("back").performClick()
        compose.waitUntil(5_000) { vm.state.value.destination == Route.Medication(original.id) }
        val alternateForm = hasText(otherForm.nameAr, substring = true) and hasClickAction()
        detail.performScrollToNode(alternateForm)
        compose.onNode(alternateForm).assertIsDisplayed().assertTextContains(uiText(R.string.status_available))
        for (excluded in listOf("30 mg", "10MG", "40 mg")) {
            assertThrows(AssertionError::class.java) {
                detail.performScrollToNode(hasClickAction() and hasText(excluded, substring = true))
            }
        }

        p.admin.promote("123456".toCharArray())
        withTimeout(15_000) { vm.state.first { (it.catalog as? CatalogState.Ready)?.admin == true } }
        val unavailableStrength = hasText("30 mg", substring = true)
        detail.performScrollToNode(unavailableStrength)
        compose.onNode(hasClickAction() and unavailableStrength)
            .assertIsDisplayed().assertTextContains(uiText(R.string.status_out))
            .assertTextContains(primary.nameAr).assertTextContains(secondary.nameAr).assert(hasText(closed.nameAr).not())
    }

    @Test fun readerCooldownPluralUsesArabicQuantityForms() {
        // displayDigits is the identity for Latin digits, matching the production argument.
        fun cooldown(quantity: Int) = uiPlural(R.plurals.logic_reader_refresh_cooldown, quantity, quantity.toString())
        assertEquals("يمكنك التحديث مجدداً بعد 1 دقيقة", cooldown(1))
        assertEquals("يمكنك التحديث مجدداً بعد دقيقتين", cooldown(2))
        assertEquals("يمكنك التحديث مجدداً بعد 5 دقائق", cooldown(5))
        assertEquals("يمكنك التحديث مجدداً بعد 11 دقيقةً", cooldown(11))
        assertEquals("يمكنك التحديث مجدداً بعد 100 دقيقة", cooldown(100))
    }

    @Test fun completedPullDoesNotLeakAcrossHomeVisitsAndButtonRefreshUsesSnackbar(): Unit = runBlocking {
        val connectivity = requireNotNull(p.context.getSystemService(ConnectivityManager::class.java))
        assertNotNull("Manual refresh needs the hosted emulator's active network",
            connectivity.activeNetwork)
        p.medication()
        p.publish(remote)
        val published = withTimeout(15_000) {
            vm.state.first { (it.catalog as? CatalogState.Ready)?.lifecycle == "SHARED" }.catalog as CatalogState.Ready
        }
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val pinnedReads = AtomicInteger()
        val writesBefore = remote.writes
        remote.beforePinnedRead = {
            pinnedReads.incrementAndGet()
            started.complete(Unit)
            release.await()
        }
        try {
            main { vm.pullToRefresh() }
            withTimeout(15_000) { started.await() }
            withTimeout(5_000) { vm.state.first { it.refresh.busy } }
            main {
                vm.pullToRefresh()
                vm.navigate(Route.Settings)
                vm.back()
            }
            withTimeout(5_000) { vm.state.first { it.destination == Route.Home && it.refresh.busy } }
            assertEquals(1, pinnedReads.get())
            release.complete(Unit)
            withTimeout(15_000) {
                vm.state.first { !it.refresh.busy && (it.catalog as? CatalogState.Ready)
                    ?.lastSuccessfulRefreshAt?.let { time -> time != published.lastSuccessfulRefreshAt } == true }
            }
            assertEquals(2, pinnedReads.get())
            assertNull(vm.pullRefreshResult.value)
            assertNull(vm.feedback.value)

            main { vm.pullToRefresh() }
            val result = withTimeout(15_000) { vm.pullRefreshResult.first { it != null } }
            assertEquals(RefreshOutcome.UNCHANGED, result?.outcome)
            assertEquals(published.catalog.pharmacy?.pharmacyId, result?.pharmacyId)
            assertNull(vm.feedback.value)
            withTimeout(15_000) { vm.state.first { !it.refresh.busy } }
            main {
                vm.dismissPullResult(requireNotNull(result))
                vm.refreshCatalog()
            }
            val message = withTimeout(15_000) { vm.feedback.first { it != null } }
            assertEquals(uiText(R.string.logic_refresh_current), message?.message)
            assertEquals(Route.Home, message?.destination)
            assertNull(vm.pullRefreshResult.value)
            assertEquals(writesBefore, remote.writes)
        } finally {
            release.complete(Unit)
        }
    }

    @Test fun immediateStockSaveKeepsStrengthDraftUntilFooterSave(): Unit = runBlocking {
        val original = p.medication()
        val section = p.ready().catalog.sections.single()
        withTimeout(15_000) {
            vm.state.first { (it.catalog as? CatalogState.Ready)?.catalog?.medications?.any { row -> row.id == original.id } == true }
        }
        main { vm.navigate(Route.EditMedication(original.id)) }
        compose.setContent { Box(Modifier.width(360.dp)) { AqaqeerApp(vm) } }
        val strength = compose.onNodeWithTag(uiText(R.string.catalog_strength_label_with_guidance))
        strength.performScrollTo().performTextReplacement("35 mg")
        val limited = compose.onNodeWithContentDescription(section.nameAr + " · " + uiText(R.string.status_low))
        limited.performScrollTo().performClick()
        withTimeout(15_000) {
            vm.state.first {
                (it.catalog as? CatalogState.Ready)?.catalog?.status(original.id, section.id) == AvailabilityStatus.LOW
            }
        }
        assertEquals(original.strength, p.ready().catalog.medications.single { it.id == original.id }.strength)
        limited.assertIsSelected()
        strength.performScrollTo().assertTextContains("35 mg")
        assertEquals(Route.EditMedication(original.id), vm.state.value.destination)
        compose.onNodeWithText(uiText(R.string.catalog_save_local_action)).assertIsEnabled().performClick()
        val saved = withTimeout(15_000) {
            vm.state.first { state ->
                (state.catalog as? CatalogState.Ready)?.catalog?.medications?.any {
                    it.id == original.id && it.strength == "35 mg"
                } == true && state.destination == Route.Home
            }.catalog as CatalogState.Ready
        }
        assertEquals(AvailabilityStatus.LOW, saved.catalog.status(original.id, section.id))
    }

    @Test fun editAvailabilityHintWrapsAboveImmediateChoicesAtLargeArabicText(): Unit = runBlocking {
        val medication = p.medication()
        val catalog = p.ready().catalog
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.6f)) {
                AqaqeerTheme(ThemeChoice.LIGHT) {
                    Box(Modifier.width(320.dp)) { MedicationEditor(catalog, medication, vm, busy = false) }
                }
            }
        }
        val hint = compose.onNodeWithText(uiText(R.string.edit_availability_immediate_hint), useUnmergedTree = true)
        hint.performScrollTo().assertIsDisplayed()
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        hint.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        assertTrue("The hint should wrap on a narrow screen", layout.lineCount > 1)
        assertFalse("The wrapped hint should remain readable", layout.hasVisualOverflow)
        compose.onNodeWithText(uiText(R.string.catalog_save_local_action)).assertIsDisplayed()
    }

    @Test fun android6ViewModelFollowsValidatedDefaultNetwork(): Unit = runBlocking { assertDefaultNetworkTransitions(23) }

    @Test
    @Suppress("DEPRECATION") // API 24 still pools accessibility nodes.
    fun android7ViewModelUsesDefaultNetworkCallback(): Unit = runBlocking {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("ownedAndroid6NetworkFixture") == "true")
        assertEquals(24, Build.VERSION.SDK_INT)
        check(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val connectivity = requireNotNull(p.context.getSystemService(ConnectivityManager::class.java))
        fun validated() = connectivity.activeNetwork?.let {
            connectivity.getNetworkCapabilities(it)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } == true
        fun shell(command: String) = ParcelFileDescriptor.AutoCloseInputStream(
            automation.executeShellCommand(command)).bufferedReader().use { it.readText().trim() }

        suspend fun awaitSetting(key: String, expected: String) {
            var observed = ""
            val matched = withTimeoutOrNull(10_000) {
                do {
                    observed = shell("settings get global $key")
                    if (observed != expected) delay(100)
                } while (observed != expected)
                true
            }
            assertTrue("$key: expected $expected, observed $observed", matched == true)
        }

        suspend fun awaitNetwork(phase: String, expected: Boolean) {
            var systemTransitionObserved = false
            val matched = withTimeoutOrNull(30_000) {
                while (validated() != expected) delay(100)
                systemTransitionObserved = true
                while (validated() != expected || vm.state.value.online != expected) delay(100)
                true
            }
            assertTrue("$phase: expected online=$expected, system transition observed=$systemTransitionObserved, " +
                "system online=${validated()}, app online=${vm.state.value.online}", matched == true)
        }

        val wifi = shell("settings get global wifi_on")
        val data = shell("settings get global mobile_data")
        check(wifi in setOf("0", "1") && data in setOf("0", "1"))
        awaitNetwork("Initial network", true)

        val info = automation.serviceInfo
        val originalFlags = info.flags
        info.flags = originalFlags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        automation.serviceInfo = info
        try {
            val launch = shell("am start -W -a android.settings.WIFI_SETTINGS -p com.android.settings")
            assertTrue("Could not open Android Wi-Fi Settings: $launch",
                launch.lineSequence().any { it.trim() == "Status: ok" })
            try {
                setAndroid7Wifi(automation, enabled = false)
                awaitSetting("wifi_on", "0")
                shell("svc data disable")
                awaitSetting("mobile_data", "0")
                awaitNetwork("Wi-Fi and mobile data disabled", false)
            } finally {
                try {
                    setAndroid7Wifi(automation, enabled = wifi == "1")
                    awaitSetting("wifi_on", wifi)
                } finally {
                    shell("svc data ${if (data == "1") "enable" else "disable"}")
                    awaitSetting("mobile_data", data)
                }
            }
            awaitNetwork("Original radios restored", true)
        } finally {
            try {
                val root = automation.rootInActiveWindow
                try {
                    if (root?.packageName?.toString() == "com.android.settings") {
                        assertTrue("Could not leave Wi-Fi Settings", automation.performGlobalAction(GLOBAL_ACTION_BACK))
                    }
                } finally { root?.recycle() }
            } finally {
                info.flags = originalFlags
                automation.serviceInfo = info
            }
        }
    }

    @Suppress("DEPRECATION") // This fixture uses the API 24 Settings switch bar.
    private suspend fun setAndroid7Wifi(automation: UiAutomation, enabled: Boolean) {
        val toggled = withTimeoutOrNull(10_000) {
            var handled = false
            while (!handled) {
                val root = automation.rootInActiveWindow
                try {
                    if (root?.packageName?.toString() == "com.android.settings") {
                        val switches = root.findAccessibilityNodeInfosByViewId("com.android.settings:id/switch_bar")
                        try {
                            val control = switches.singleOrNull { it.isVisibleToUser && it.isEnabled && it.isCheckable && it.isClickable }
                            if (control != null) {
                                assertTrue("Android Settings did not accept the Wi-Fi toggle",
                                    control.isChecked == enabled || control.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                                handled = true
                            }
                        } finally { switches.forEach { it.recycle() } }
                    }
                } finally { root?.recycle() }
                if (!handled) delay(100)
            }
            true
        }
        assertTrue("Could not set Wi-Fi enabled=$enabled using Android Settings", toggled == true)
    }

    private suspend fun assertDefaultNetworkTransitions(api: Int) {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("ownedAndroid6NetworkFixture") == "true")
        assertEquals(api, Build.VERSION.SDK_INT)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val connectivity = p.context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        fun validated(): Boolean = connectivity.activeNetwork?.let {
            connectivity.getNetworkCapabilities(it)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } == true
        fun shell(command: String): String = ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command)).bufferedReader().use { it.readText().trim() }
        suspend fun awaitNetwork(available: Boolean) = withTimeout(30_000) {
            while (validated() != available || vm.state.value.online != available) delay(100)
        }

        val wifi = shell("settings get global wifi_on")
        val data = shell("settings get global mobile_data")
        check(wifi in setOf("0", "1") && data in setOf("0", "1"))
        awaitNetwork(true)
        try {
            shell("svc wifi disable")
            shell("svc data disable")
            awaitNetwork(false)
        } finally {
            shell("svc wifi ${if (wifi == "1") "enable" else "disable"}")
            shell("svc data ${if (data == "1") "enable" else "disable"}")
            awaitNetwork(true)
        }
    }

    @Test fun android6ReconnectWaitsForValidationOnAnActiveDefaultNetwork(): Unit = runBlocking {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("ownedAndroid6NetworkFixture") == "true")
        assertEquals(23, Build.VERSION.SDK_INT)
        check(Build.HARDWARE in setOf("ranchu", "goldfish"))
        val connectivity = requireNotNull(p.context.getSystemService(ConnectivityManager::class.java))
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        fun shell(command: String) = ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command)).bufferedReader().use { it.readText().trim() }
        fun capabilities() = connectivity.activeNetwork?.let { connectivity.getNetworkCapabilities(it) }
        fun connectedAndValidated() = capabilities()?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        suspend fun awaitState(predicate: () -> Boolean) = withTimeout(30_000) { while (!predicate()) delay(100) }
        val wifi = shell("settings get global wifi_on")
        val data = shell("settings get global mobile_data")
        val server = shell("settings get global captive_portal_server")
        val detection = shell("settings get global captive_portal_detection_enabled")
        check(wifi in setOf("0", "1") && data in setOf("0", "1"))
        check(server.matches(Regex("[a-zA-Z0-9.-]+")) && detection in setOf("0", "1", "null"))
        fun switchNetwork(enabled: Boolean) {
            shell("svc wifi ${if (enabled && wifi == "1") "enable" else "disable"}")
            shell("svc data ${if (enabled && data == "1") "enable" else "disable"}")
        }
        fun setGlobalSetting(key: String, value: String) {
            shell(if (value == "null") "settings delete global $key" else "settings put global $key $value")
            assertEquals(value, shell("settings get global $key"))
        }
        val uploadStarts = AtomicInteger()
        p.medication("Published connectivity baseline")
        p.publish(remote)
        awaitState { (vm.state.value.catalog as? CatalogState.Ready)?.lifecycle == "SHARED" && connectedAndValidated() }
        remote.beforeUpload = { uploadStarts.incrementAndGet() }
        try {
            switchNetwork(false)
            awaitState { connectivity.activeNetwork == null && !vm.state.value.online }
            p.medication("Reconnect validation fixture")
            main { vm.onForeground(true) }
            withTimeout(10_000) { while (!p.admin.shouldReconnect()) delay(100) }

            try {
                // A fresh network monitor reads the loopback probe instead of its public endpoint.
                setGlobalSetting("captive_portal_server", "127.0.0.1")
                setGlobalSetting("captive_portal_detection_enabled", "1")
                switchNetwork(true)
                awaitState {
                    capabilities()?.let { it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        !it.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) } == true && !vm.state.value.online
                }
                repeat(5) {
                    assertNotNull("The default network must remain present", connectivity.activeNetwork)
                    assertFalse(connectedAndValidated())
                    assertFalse(vm.state.value.online)
                    assertTrue(p.admin.shouldReconnect())
                    assertEquals(0, uploadStarts.get())
                    delay(200)
                }
            } finally {
                switchNetwork(false)
                try { awaitState { connectivity.activeNetwork == null } } finally {
                    setGlobalSetting("captive_portal_server", server)
                    setGlobalSetting("captive_portal_detection_enabled", detection)
                }
            }

            switchNetwork(true)
            awaitState { connectedAndValidated() && vm.state.value.online }
            withTimeout(30_000) { while (p.admin.shouldReconnect()) delay(100) }
            assertEquals(1, uploadStarts.get())
            assertTrue(p.admin.pending().isEmpty())
        } finally {
            main { vm.onForeground(false) }
            switchNetwork(true)
            awaitState { connectedAndValidated() }
        }
    }

    @Test fun generatedConnectionPasswordCopiesAndWarnsOnLegacyAndroid() {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("ownedClipboardFixture") == "true")
        check(Build.HARDWARE in setOf("ranchu", "goldfish"))
        compose.setContent {
            AqaqeerTheme(ThemeChoice.LIGHT) {
                Column(Modifier.verticalScroll(rememberScrollState())) { ConnectionExport(vm, shared = true, busy = false) }
            }
        }
        val (clipboard, previous) = compose.runOnIdle {
            val manager = p.context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            manager to manager.primaryClip
        }
        try {
            val copy = compose.onNodeWithText(uiText(R.string.logic_copy_password))
            val warning = compose.onNodeWithText(uiText(R.string.connection_export_legacy_clipboard_warning))
            copy.assertDoesNotExist()
            warning.assertDoesNotExist()
            compose.onNodeWithText(uiText(R.string.logic_generate_password)).performScrollTo().performClick()
            if (Build.VERSION.SDK_INT < 29) warning.performScrollTo().assertIsDisplayed() else warning.assertDoesNotExist()
            val label = uiText(R.string.connection_file_password_label)
            compose.onNodeWithContentDescription(uiText(R.string.shared_secret_show_description, label))
                .performScrollTo().performClick()
            val field = compose.onNodeWithTag(uiText(R.string.connection_file_password_label_with_guidance))
            val generated = field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text
            assertTrue("Generated password must contain sixteen digits", generated.matches(Regex("[0-9]{16}")))
            compose.onNodeWithContentDescription(uiText(R.string.shared_secret_hide_description, label)).performClick()
            copy.performScrollTo().assertIsEnabled().performClick()
            compose.runOnIdle {
                val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                assertTrue("Copy must place the displayed password on the clipboard", copied == generated)
            }
        } finally {
            compose.runOnIdle {
                if (previous != null) clipboard.setPrimaryClip(previous)
                else if (Build.VERSION.SDK_INT >= 28) clipboard.clearPrimaryClip()
                else clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    @Test fun reportAccordionRevealsOnlyTheCurrentStepActions(): Unit = runBlocking {
        val medication = p.medication("Report accordion fixture")
        p.publish(remote)
        val ready = withTimeout(15_000) {
            vm.state.first { state -> (state.catalog as? CatalogState.Ready)?.let { it.admin && it.publishedAt != null } == true }
                .catalog as CatalogState.Ready
        }
        main { vm.navigate(Route.Reports) }
        val exports = mutableListOf<ReportFormat>()
        compose.setContent {
            AqaqeerTheme(ThemeChoice.LIGHT) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.width(320.dp)) { ReportsScreen(ready, vm) { exports.add(it) } }
                }
            }
        }
        val list = compose.onNode(hasScrollToIndexAction())
        fun button(id: Int): SemanticsNodeInteraction {
            val matcher = hasText(uiText(id)) and hasClickAction()
            list.performScrollToNode(matcher)
            return compose.onNode(matcher).assertIsDisplayed()
        }
        fun step(title: Int, status: Int) {
            val text = hasText(uiText(title))
            list.performScrollToNode(text)
            compose.onNode(text).assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, uiText(status)))
        }
        val next = R.string.report_next_step_action
        val previous = R.string.report_previous_step_action
        val prepare = R.string.exchange_report_prepare_preview_action
        val pdf = R.string.exchange_report_save_pdf_action
        val excel = R.string.report_save_excel

        compose.waitUntil(15_000) {
            vm.reportSource.value != null && vm.reportOptions.value != null && !vm.adminBusy.value
        }
        step(R.string.report_source_step, R.string.shared_step_current)
        step(R.string.report_scope_step, R.string.shared_step_pending)
        compose.onNodeWithText(uiText(previous)).assertDoesNotExist()
        button(next).assertIsEnabled().performClick()

        step(R.string.report_source_step, R.string.shared_step_completed)
        compose.onNodeWithText(uiText(R.string.report_summary_source)).assertDoesNotExist()
        step(R.string.report_scope_step, R.string.shared_step_current)
        button(next).assertIsEnabled().performClick()
        step(R.string.report_scope_step, R.string.shared_step_completed)
        compose.onNodeWithText(uiText(R.string.report_sections)).assertDoesNotExist()
        step(R.string.report_options_step, R.string.shared_step_current)
        compose.onNodeWithText(uiText(excel)).assertDoesNotExist()
        compose.onNodeWithText(uiText(pdf)).assertDoesNotExist()

        button(previous).performClick()
        step(R.string.report_scope_step, R.string.shared_step_current)
        button(next).performClick()
        button(prepare).assertIsEnabled().performClick()
        compose.waitUntil(15_000) { vm.reportStep.value == ReportStep.PREVIEW && !vm.adminBusy.value }
        assertEquals(listOf(medication.id), vm.reportSnapshot.value?.medications?.map { it.id })
        step(R.string.exchange_report_preview_title, R.string.shared_step_current)
        button(excel).assertIsEnabled().performClick()
        button(pdf).assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(listOf(ReportFormat.XLSX, ReportFormat.PDF), exports) }

        button(previous).performClick()
        step(R.string.report_options_step, R.string.shared_step_current)
        step(R.string.exchange_report_preview_title, R.string.shared_step_pending)
        compose.onNodeWithText(uiText(pdf)).assertDoesNotExist()
        compose.onNodeWithText(uiText(excel)).assertDoesNotExist()
    }

    @Test fun adminHubKeepsOneLeaveActionAndShowsOnlyToolsPermittedByState(): Unit = runBlocking {
        val shared = p.ready().copy(admin = true, lifecycle = "SHARED")
        var ready by mutableStateOf(shared.copy(admin = false))
        compose.setContent {
            AqaqeerTheme(ThemeChoice.DARK) {
                Box(Modifier.width(320.dp)) { FormPage { AdminHubContent(ready, vm) } }
            }
        }
        val leave = compose.onNodeWithText(uiText(R.string.navigation_leave_pharmacy_title))
        val add = compose.onNodeWithText(uiText(R.string.navigation_add_medication_title))
        val reports = compose.onNodeWithText(uiText(R.string.exchange_reports_navigation_label))
        val export = compose.onNodeWithText(uiText(R.string.navigation_connection_export_title))
        val backup = compose.onNodeWithText(uiText(R.string.navigation_backup_title))
        compose.onNodeWithText(uiText(R.string.navigation_promote_admin_title)).assertIsDisplayed()
        add.assertDoesNotExist()
        backup.assertDoesNotExist()
        leave.performScrollTo().assertIsDisplayed()

        compose.runOnIdle { ready = shared.copy(maintenancePaused = true) }
        compose.onNodeWithText(uiText(R.string.maintenance_review_first_action)).performScrollTo().assertIsEnabled()
        add.assertDoesNotExist()
        reports.assertDoesNotExist()
        export.assertDoesNotExist()
        backup.performScrollTo().assertIsEnabled()
        // This scroll/assertion also requires a unique leave node.
        leave.performScrollTo().assertIsDisplayed()

        compose.runOnIdle { ready = shared.copy(requiresUpdate = true) }
        compose.onNodeWithText(uiText(R.string.publication_review_retained_work_action)).performScrollTo().assertIsEnabled()
        add.assertDoesNotExist()
        export.assertDoesNotExist()
        leave.performScrollTo().assertIsDisplayed()

        compose.runOnIdle { ready = shared.copy(restorePaused = true) }
        compose.onNodeWithText(uiText(R.string.backup_complete_restore_review_action)).performScrollTo().assertIsEnabled()
        add.performScrollTo().assertIsEnabled()
        export.performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText(uiText(R.string.admin_hub_connection_after_restore)).assertIsDisplayed()
        compose.runOnIdle { ready = shared }
        export.performScrollTo().assertIsEnabled()
    }

    @Test fun reportPickerRejectsLateResultAndBothFormatsExportTheCurrentSelection(): Unit = runBlocking {
        val labels = listOf("ALPHAMED", "BETAMED", "GAMMAMED")
        suspend fun medicine(name: String): Medication {
            val medication = p.medication(name).copy(genericAr = null)
            p.admin.saveMedication(medication)
            return medication
        }
        val published = labels.take(2).map { medicine(it) }
        p.publish(remote)
        val currentIds = setOf(published.last().id, medicine(labels.last()).id)
        withTimeout(15_000) { vm.state.first { (it.catalog as? CatalogState.Ready)?.publishedAt != null } }
        main { vm.navigate(Route.Reports); vm.loadReportSource() }
        withTimeout(15_000) {
            vm.reportSource.first { it != null }
            vm.reportOptions.first { it != null }
            vm.adminBusy.first { !it }
        }

        var launchedRequestCode = -1
        var requestedMime: String? = null
        val registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>,
                input: I, options: ActivityOptionsCompat?) {
                val intent = contract.createIntent(p.context, input)
                assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent.action)
                requestedMime = intent.type
                launchedRequestCode = requestCode
            }
        }
        val owner = object : ActivityResultRegistryOwner { override val activityResultRegistry = registry }
        lateinit var launchReport: (ReportFormat) -> Unit
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                val launcher = rememberReportDocumentPicker(vm)
                SideEffect { launchReport = launcher }
            }
        }
        val resolver = p.context.contentResolver
        val documents = mutableListOf<Uri>()
        val authority = InstrumentationRegistry.getInstrumentation().context.packageName + ".suite-documents"
        fun destination(): Uri = Uri.parse("content://$authority/suite-${UUID.randomUUID()}").also { uri ->
            documents += uri
            resolver.openOutputStream(uri, "wt")!!.close()
        }
        fun dispatch(uri: Uri) {
            compose.runOnIdle {
                assertTrue(launchedRequestCode >= 0)
                assertTrue(registry.dispatchResult(launchedRequestCode, Activity.RESULT_OK, Intent().setData(uri)))
                launchedRequestCode = -1
            }
        }
        suspend fun prepare(ids: Set<String>) {
            main {
                vm.reviseReport(vm.reportDraft.value.copy(medicationIds = ids))
                if (vm.reportStep.value == ReportStep.SOURCE) vm.moveReportStep(true)
                if (vm.reportStep.value == ReportStep.SCOPE) vm.moveReportStep(true)
                vm.prepareReport(vm.reportDraft.value.copy(options = requireNotNull(vm.reportOptions.value)))
            }
            withTimeout(15_000) {
                val preview = vm.reportSnapshot.first { it != null }!!
                assertEquals(ids, preview.medications.map { it.id }.toSet())
                vm.adminBusy.first { !it }
            }
        }
        fun raster(descriptor: ParcelFileDescriptor): List<IntArray> = PdfRenderer(descriptor).use { renderer ->
            assertTrue(renderer.pageCount > 0)
            (0 until renderer.pageCount).map { index ->
                renderer.openPage(index).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    try {
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        IntArray(page.width * page.height).also {
                            bitmap.getPixels(it, 0, page.width, 0, 0, page.width, page.height)
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
        }
        suspend fun renderSnapshot(snapshot: ReportSnapshot): List<IntArray> {
            val file = File.createTempFile("picker-reference-", ".pdf", p.root)
            try {
                val document = PdfReports(p.context).render(snapshot)
                try { file.outputStream().use { document.writeTo(it) } } finally { document.close() }
                return raster(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
            } finally {
                file.delete()
            }
        }
        try {
            prepare(setOf(published.first().id))
            val stale = destination()
            compose.runOnIdle {
                launchReport(ReportFormat.PDF)
                assertEquals("application/pdf", requestedMime)
                vm.reviseReport(vm.reportDraft.value.copy(includeUnpublished = true, medicationIds = currentIds))
            }
            dispatch(stale)
            assertEquals(-1, resolver.openInputStream(stale)!!.use { it.read() })

            main { vm.loadReportSource() }
            withTimeout(15_000) {
                vm.reportSource.first { it?.includeUnpublished == true }
                vm.adminBusy.first { !it }
            }
            prepare(currentIds)
            val pdf = destination()
            compose.runOnIdle {
                launchReport(ReportFormat.PDF)
                assertEquals("application/pdf", requestedMime)
            }
            dispatch(pdf)
            withTimeout(15_000) { vm.adminBusy.first { !it } }
            val exported = raster(requireNotNull(resolver.openFileDescriptor(pdf, "r")))
            val preview = requireNotNull(vm.reportSnapshot.value)
            val expected = renderSnapshot(preview)
            assertEquals(expected.size, exported.size)
            expected.indices.forEach { index -> assertArrayEquals(expected[index], exported[index]) }
            // A PDF that omitted either scientific label could otherwise match a reference using the same renderer.
            preview.medications.forEach { medication ->
                val changed = renderSnapshot(preview.copy(medications = preview.medications.map {
                    if (it.id == medication.id) it.copy(genericEn = "ZZZZZZZ") else it
                }))
                assertTrue("The PDF must visibly include the label for ${medication.genericEn}",
                    changed.size != exported.size || changed.indices.any { !changed[it].contentEquals(exported[it]) })
            }
            val workbook = destination()
            compose.runOnIdle {
                launchReport(ReportFormat.XLSX)
                assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", requestedMime)
            }
            dispatch(workbook)
            withTimeout(15_000) { vm.adminBusy.first { !it } }
            val sheet = ZipInputStream(resolver.openInputStream(workbook)!!).use { zip ->
                generateSequence { zip.nextEntry }.first { it.name == "xl/worksheets/sheet2.xml" }
                zip.readBytes().decodeToString()
            }
            assertFalse("The old selection leaked into XLSX", labels.first() in sheet)
            labels.drop(1).forEach { label ->
                assertTrue("The XLSX is missing $label", label in sheet)
            }
            assertEquals(-1, resolver.openInputStream(stale)!!.use { it.read() })
        } finally {
            documents.forEach { resolver.delete(it, null, null) }
        }
    }

    @Test fun adminChecklistOpensSetupGuideAndBackReturnsToTools(): Unit = runBlocking {
        val ready = p.ready()
        assertTrue(ready.admin)
        assertEquals("LOCAL_DRAFT", ready.lifecycle)
        assertTrue(ready.catalog.medications.isEmpty())
        assertFalse(ready.hasPublicationConnection || ready.hasBackup)
        assertNull(ready.publishedAt)
        main { vm.navigate(Route.Admin) }
        val route = saved.getStateFlow("route", "home")
        compose.setContent {
            AqaqeerTheme(ThemeChoice.LIGHT) {
                Box(Modifier.width(320.dp)) {
                    val destination by route.collectAsState()
                    key(destination) {
                        when (RouteStorage.decode(destination)) {
                            Route.Admin -> FormPage { AdminHubContent(ready, vm) }
                            Route.Setup -> FormPage { TelegramSetup(vm, busy = false, empty = true) }
                            else -> Unit
                        }
                    }
                }
            }
        }
        val progress = compose.onNodeWithText(uiText(R.string.admin_hub_checklist_progress,
            uiText(R.string.review_setup_checklist), 0, 4))
        val connect = compose.onNodeWithText(uiText(R.string.review_check_connection))
        progress.assertIsDisplayed()
        connect.assertDoesNotExist()
        progress.performClick()
        connect.performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, uiText(R.string.shared_step_pending)))
            .performClick()
        val guide = compose.onNodeWithText(uiText(R.string.admin_setup_instructions_heading))
        val instructions = compose.onNodeWithText(uiText(R.string.connection_create_bot_step_help))
        compose.runOnIdle { assertEquals("setup", route.value) }
        instructions.assertDoesNotExist()
        guide.performScrollTo().performClick()
        instructions.performScrollTo().assertIsDisplayed()
        val discoverLabel = hasText(uiText(R.string.connection_discover_group_action))
        val stepDescription = listOf(uiText(R.string.shared_step_current), uiText(R.string.shared_step_position, 1, 3),
            uiText(R.string.shared_collapsed_state_label)).joinToString(" · ")
        compose.onNode(discoverLabel and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, stepDescription))
            .performScrollTo().assertIsDisplayed()
        val discover = compose.onNode(discoverLabel and SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
        discover.performScrollTo().assertIsNotEnabled()
        main { vm.back() }
        compose.runOnIdle { assertEquals("admin", route.value) }
        progress.assertIsDisplayed()
    }

    @Test fun backupReaderHasNoExportOrReplacementControls(): Unit = runBlocking {
        val ready = p.ready().copy(admin = false)
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) { BackupScreen(AppUiState(catalog = ready), vm) } }
        compose.onNodeWithText(uiText(R.string.backup_restore_admin_only_message)).assertIsDisplayed()
        compose.onNodeWithTag(uiText(R.string.backup_passphrase_label)).assertDoesNotExist()
        compose.onNodeWithText(uiText(R.string.backup_choose_restore_file_action)).assertDoesNotExist()
    }

    @Test fun backupPassphraseUsesUnicodeCodePointsAndScreenDisposalClearsSecrets(): Unit = runBlocking {
        val ready = p.ready(); var visible by mutableStateOf(true)
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            if (visible) BackupScreen(AppUiState(catalog = ready), vm)
        } }
        val password = uiText(R.string.backup_passphrase_label)
        val confirmation = uiText(R.string.backup_passphrase_confirmation_label)
        val action = uiText(R.string.backup_choose_export_destination_action)
        compose.onNodeWithTag(password).performScrollTo()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)).performTextInput("😀".repeat(7))
        compose.onNodeWithTag(confirmation).performScrollTo().performTextInput("😀".repeat(7))
        compose.onNodeWithText(action).performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag(password).performScrollTo().performTextInput("😀")
        compose.onNodeWithTag(confirmation).performScrollTo().performTextInput("😀")
        compose.onNodeWithText(action).performScrollTo().assertIsEnabled()
        compose.runOnIdle { visible = false }
        compose.onNodeWithTag("backup_screen").assertDoesNotExist()
        compose.runOnIdle { visible = true }
        compose.onNodeWithTag(password).performScrollTo().assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
        compose.onNodeWithTag(confirmation).performScrollTo().assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
        compose.onNodeWithText(action).performScrollTo().assertIsNotEnabled()
    }

    @Test fun backupExportRemainsDisabledWhileAnotherAdminCommandOwnsTheBusyGate(): Unit = runBlocking {
        val ready = p.ready(); val entered = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) { BackupScreen(AppUiState(catalog = ready), vm) } }
        compose.onNodeWithTag(uiText(R.string.backup_passphrase_label)).performScrollTo().performTextInput("public fixture")
        compose.onNodeWithTag(uiText(R.string.backup_passphrase_confirmation_label)).performScrollTo().performTextInput("public fixture")
        compose.onNodeWithText(uiText(R.string.backup_choose_export_destination_action)).performScrollTo().assertIsEnabled()
        main { vm.command(queueOffline = false) { entered.complete(Unit); release.await() } }
        try {
            withTimeout(10_000) { entered.await() }
            compose.onNodeWithText(uiText(R.string.backup_choose_export_destination_action)).performScrollTo().assertIsNotEnabled()
        } finally { release.complete(Unit) }
        withTimeout(10_000) { vm.adminBusy.first { !it } }
        compose.onNodeWithText(uiText(R.string.backup_choose_export_destination_action)).performScrollTo().assertIsEnabled()
    }

    @Test fun restorePickerRequiresExactPharmacyAndAcknowledgmentAtLargeRtlText(): Unit = runBlocking {
        p.medication()
        val ready = p.ready()
        assertTrue(ready.pendingCount > 0)
        val name = requireNotNull(ready.catalog.pharmacy).name
        var launchedRequestCode = -1
        var intent: Intent? = null
        val registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>,
                input: I, options: ActivityOptionsCompat?) {
                intent = contract.createIntent(p.context, input)
                launchedRequestCode = requestCode
            }
        }
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = registry
        }
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, 2f),
                LocalActivityResultRegistryOwner provides owner) {
                AqaqeerTheme(ThemeChoice.LIGHT) {
                    Box(Modifier.width(320.dp)) { BackupScreen(AppUiState(catalog = ready), vm) }
                }
            }
        }
        val select = compose.onNodeWithText(uiText(R.string.backup_choose_restore_file_action))
        select.performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent?.action)
            assertTrue(launchedRequestCode >= 0)
            assertTrue(registry.dispatchResult(launchedRequestCode, Activity.RESULT_OK,
                Intent().setData(Uri.parse("content://com.aqaqeer.fixture/selected.aqbak"))))
        }
        val validate = compose.onNodeWithText(uiText(R.string.backup_validate_restore_action))
        val typedName = compose.onNodeWithTag(uiText(R.string.backup_current_pharmacy_confirmation_label))
        val warning = uiText(R.string.backup_replace_local_data_warning_format,
            MedicationPresentation.displayDigits(ready.pendingCount.toString()))
        compose.onNodeWithText(warning).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(uiText(R.string.backup_restore_passphrase_label))
            .performScrollTo().performTextInput("fixture passphrase")
        typedName.performScrollTo().performTextInput(name)
        validate.performScrollTo().assertIsNotEnabled()
        typedName.performScrollTo().performTextInput(" مختلفة")
        compose.onNodeWithText(uiText(R.string.backup_replace_local_data_acknowledgement_label))
            .performScrollTo().performClick()
        validate.performScrollTo().assertIsNotEnabled()
        typedName.performScrollTo().performTextClearance()
        typedName.performTextInput(name)
        validate.performScrollTo().assertIsEnabled()

        compose.onNodeWithText(uiText(R.string.backup_change_restore_file_action)).performScrollTo().performClick()
        compose.runOnIdle { assertTrue(registry.dispatchResult(launchedRequestCode, Activity.RESULT_CANCELED, null)) }
        validate.assertDoesNotExist()
        select.performScrollTo().assertIsDisplayed()
        assertEquals(ready.pendingCount, p.admin.transaction { it.pendingCount() })
    }

    @Test fun searchDebouncesAndNavigationFiltersPersistInSavedState(): Unit = runBlocking {
        main { vm.setQuery("new query"); vm.toggleStatus(AvailabilityStatus.OUT); vm.navigate("settings") }
        val state = withTimeout(10000) { vm.state.first { it.appliedQuery == "new query" && it.route == "settings" } }
        assertEquals(setOf(AvailabilityStatus.OUT),state.filters.statuses)
        assertEquals("new query",saved.get<String>("query"))
        main { vm.setQuery(""); vm.clearFilters(); vm.back() }
        withTimeout(10000) { vm.state.first { it.appliedQuery.isEmpty() && it.route == "home" && it.filters.statuses.isEmpty() } }
    }
    @Test fun busyCommandRejectsDuplicateAndImmediatelyErasesTransferredSecrets(): Unit = runBlocking {
        val entered = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>(); var duplicate = false
        main { vm.command(queueOffline = false) { entered.complete(Unit); release.await() } }
        withTimeout(10000) { entered.await() }; val secret = "passphrase".toCharArray()
        main { vm.secretCommand(null,secret,queueOffline = false) { duplicate = true } }
        assertTrue(secret.all { it == '\u0000' }); assertFalse(duplicate)
        release.complete(Unit)
        withTimeout(10000) { vm.adminBusy.first { !it } }
    }
    @Test fun failingOrCancelledSecretCommandsEraseInputsAndReleaseBusyState(): Unit = runBlocking {
        val secret = "passphrase".toCharArray()
        main { vm.secretCommand(null,secret,queueOffline = false) { throw IllegalStateException("private diagnostic") } }
        withTimeout(10000) { vm.adminBusy.first { !it } }
        assertTrue(secret.all { it == '\u0000' }); assertNotNull(vm.adminMessage.value)
        assertFalse(vm.adminMessage.value!!.contains("private diagnostic"))
        val entered = CompletableDeferred<Unit>(); val cancelled = "other secret".toCharArray()
        main { vm.secretCommand(null,cancelled,queueOffline = false) { entered.complete(Unit); awaitCancellation() } }
        withTimeout(10000) { entered.await() }; main { vm.cancelAdminOperation() }
        withTimeout(10000) { vm.adminBusy.first { !it } }
        assertTrue(cancelled.all { it == '\u0000' })
    }
    @Test fun bottomPlacementPreferencesPersistIndependentlyWithoutCatalogOrPendingChanges(): Unit = runBlocking {
        val preferences = DisplayPreferences(p.context); val original = preferences.home.first()
        val before = p.admin.transaction { Triple(it.catalog(), it.pending(), it.history()) }
        try {
            for ((sections, search) in listOf(true to true, true to false, false to true, false to false)) {
                main { vm.setSectionsAtBottom(sections); vm.setSearchAtBottom(search) }
                val changed = withTimeout(10000) { preferences.home.first { it.sectionsAtBottom == sections && it.searchAtBottom == search } }
                assertEquals(original.copy(sectionsAtBottom = sections, searchAtBottom = search), changed)
                assertEquals(changed, DisplayPreferences(p.context).home.first())
                withTimeout(10000) { vm.state.first { it.homePreferences == changed } }
            }
            assertEquals(before, p.admin.transaction { Triple(it.catalog(), it.pending(), it.history()) })
        } finally {
            preferences.setSectionsAtBottom(original.sectionsAtBottom); preferences.setSearchAtBottom(original.searchAtBottom)
        }
    }

    private fun taxonomy() {
        main { vm.navigate("taxonomy") }
        runBlocking { withTimeout(10000) { vm.state.first { it.route == "taxonomy" } } }
        compose.setContent {
            val state by vm.state.collectAsState()
            AqaqeerTheme(ThemeChoice.LIGHT) { PharmacyAdminScreen(state, vm) }
        }
    }
    private var taxonomyType = R.string.catalog_entity_section_label
    private fun chooseType(label: Int) {
        // Type selection is inline segmented tabs now (no dialog picker): click the tab directly.
        compose.onNodeWithText(uiText(label)).performScrollTo().performClick()
        taxonomyType = label
    }
    private fun row(name: String): SemanticsNodeInteraction {
        if (taxonomyType != R.string.catalog_entity_section_label) {
            compose.onNode(hasText(uiText(R.string.catalog_taxonomy_items_heading)) and hasClickAction())
                .performScrollTo().performClick()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(name, substring = true))
            return compose.onNodeWithText(name, substring = true)
        }
        return compose.onNodeWithText(name, substring = true).performScrollTo()
    }
    private fun confirmDeletion() = compose.onNodeWithText(uiText(R.string.catalog_taxonomy_delete_confirmation_label)).performScrollTo()
    private fun deleteButton() = compose.onNodeWithText(uiText(R.string.catalog_confirm_delete_action)).performScrollTo()

    @Test fun taxonomyDeleteConfirmationDoesNotCarryAcrossRowsTypesOrNew(): Unit = runBlocking {
        p.admin.saveTaxonomy("category", null, "تصنيف ألف", null)
        p.admin.saveTaxonomy("category", null, "تصنيف باء", null)
        p.admin.saveTaxonomy("form", null, "شكل خاص", null)
        withTimeout(10000) { vm.state.first { (it.catalog as? CatalogState.Ready)?.catalog?.categories?.size == 3 } }
        val before = p.admin.transaction { Triple(it.catalog(), it.pending(), it.history()) }
        taxonomy(); chooseType(R.string.catalog_entity_category_label)
        row("تصنيف ألف").performClick(); confirmDeletion().performClick(); deleteButton().assertIsEnabled()
        row("تصنيف باء").performClick(); confirmDeletion().assertIsOff(); deleteButton().assertIsNotEnabled()
        confirmDeletion().performClick()
        compose.onNodeWithText(uiText(R.string.catalog_add_taxonomy_action)).performScrollTo().performClick()
        compose.onNodeWithText(uiText(R.string.catalog_taxonomy_delete_confirmation_label)).assertDoesNotExist()
        row("تصنيف ألف").performClick(); deleteButton().assertIsNotEnabled(); confirmDeletion().performClick()
        chooseType(R.string.catalog_entity_dosage_form_label)
        row("شكل خاص").performClick(); confirmDeletion().assertIsOff(); deleteButton().assertIsNotEnabled()
        assertEquals(before, p.admin.transaction { Triple(it.catalog(), it.pending(), it.history()) })
    }

    @Test fun blankSectionsDefaultActiveAfterTypeChangeNewAndSuccessfulSave(): Unit = runBlocking {
        p.admin.saveTaxonomy("section", null, "قسم متوقف", null, active = false)
        withTimeout(10000) { vm.state.first { (it.catalog as? CatalogState.Ready)?.catalog?.sections?.size == 2 } }
        taxonomy(); row("قسم متوقف").performClick()
        compose.onNodeWithText(uiText(R.string.catalog_active_section_label)).performScrollTo().assertIsOff()
        chooseType(R.string.catalog_entity_category_label); chooseType(R.string.catalog_entity_section_label)
        compose.onNodeWithText(uiText(R.string.catalog_active_section_label)).performScrollTo().assertIsOn()
        row("قسم متوقف").performClick()
        compose.onNodeWithText(uiText(R.string.catalog_add_taxonomy_action)).performScrollTo().performClick()
        compose.onNodeWithText(uiText(R.string.catalog_active_section_label)).performScrollTo().assertIsOn()
        compose.onAllNodes(hasSetTextAction())[0].performScrollTo().performTextInput("قسم جديد")
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        compose.onNodeWithText(uiText(R.string.catalog_save_taxonomy_action)).performScrollTo().performClick()
        val saved = withTimeout(10000) { vm.state.first { (it.catalog as? CatalogState.Ready)?.catalog?.sections?.any { section -> section.nameAr == "قسم جديد" } == true } }
        assertTrue((saved.catalog as CatalogState.Ready).catalog.sections.single { it.nameAr == "قسم جديد" }.isActive)
        compose.onNodeWithText(uiText(R.string.catalog_active_section_label)).performScrollTo().assertIsOn()
        compose.onNodeWithText(uiText(R.string.catalog_taxonomy_delete_confirmation_label)).assertDoesNotExist()
    }

    @Test fun sectionTypedNameClearsOnSelectionAndSuccessfulDeleteResetsForm(): Unit = runBlocking {
        p.admin.saveTaxonomy("section", null, "قسم متوقف", null, active = false)
        withTimeout(10000) { vm.state.first { (it.catalog as? CatalogState.Ready)?.catalog?.sections?.size == 2 } }
        val original = p.ready().catalog.sections.first { it.isActive }.nameAr
        taxonomy(); row("قسم متوقف").performClick()
        compose.onAllNodes(hasSetTextAction())[2].performScrollTo().performTextInput("قسم متوقف")
        androidx.test.espresso.Espresso.closeSoftKeyboard(); confirmDeletion().performClick()
        row(original).performClick(); confirmDeletion().assertIsOff()
        assertEquals("", compose.onAllNodes(hasSetTextAction())[2].fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        row("قسم متوقف").performClick()
        compose.onAllNodes(hasSetTextAction())[2].performScrollTo().performTextInput("قسم متوقف")
        androidx.test.espresso.Espresso.closeSoftKeyboard(); confirmDeletion().performClick(); deleteButton().performClick()
        withTimeout(10000) { vm.state.first { (it.catalog as? CatalogState.Ready)?.catalog?.sections?.none { section -> section.nameAr == "قسم متوقف" } == true } }
        compose.onNodeWithText(uiText(R.string.catalog_active_section_label)).performScrollTo().assertIsOn()
        compose.onNodeWithText(uiText(R.string.catalog_taxonomy_delete_confirmation_label)).assertDoesNotExist()
    }
    @Test fun presentationPreferenceEmitsAndPersistsWithoutChangingCatalog(): Unit = runBlocking {
        val preferences = DisplayPreferences(p.context); val before = preferences.home.first(); val catalog = p.ready().catalog
        try {
            preferences.home.test {
                awaitItem(); main { vm.setSecondaryHijri(!before.secondaryHijri) }
                val changed = withTimeout(10000) { preferences.home.first { it.secondaryHijri != before.secondaryHijri } }
                assertEquals(!before.secondaryHijri,changed.secondaryHijri)
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(!before.secondaryHijri,DisplayPreferences(p.context).home.first().secondaryHijri)
            assertEquals(catalog,p.ready().catalog)
        } finally { preferences.setSecondaryHijri(before.secondaryHijri) }
    }
    @Test fun publicationActionsPrecedeChangesAndRetainPauseAndBusyGuards(): Unit = runBlocking {
        p.medication("Pending review medicine")
        val baseline = p.ready()
        val pending = p.admin.transaction { it.pending() }
        assertTrue(pending.isNotEmpty())
        var current by mutableStateOf(baseline)
        var busy by mutableStateOf(false)
        var sharing by mutableStateOf(SharingStatus())
        compose.setContent { AqaqeerTheme(ThemeChoice.LIGHT) {
            PublicationReviewScreen(current, vm, busy, null, sharing, pending)
        } }
        val publish = compose.onNodeWithText(uiText(R.string.publication_publish_verify_action))
        publish.assertIsDisplayed().assertIsEnabled()
        val summary = compose.onNodeWithText(uiText(R.string.publication_pending_count_format,
            MedicationPresentation.displayDigits(baseline.pendingCount.toString())))
        assertTrue(publish.fetchSemanticsNode().boundsInRoot.bottom <= summary.fetchSemanticsNode().boundsInRoot.top)
        for (blocked in listOf(baseline.copy(requiresUpdate = true), baseline.copy(restorePaused = true),
            baseline.copy(maintenancePaused = true))) {
            compose.runOnIdle { current = blocked }
            publish.assertIsNotEnabled()
        }
        compose.runOnIdle { current = baseline; busy = true }
        publish.assertIsNotEnabled()
        compose.runOnIdle { busy = false; sharing = SharingStatus(busy = true) }
        publish.assertIsNotEnabled()
        compose.runOnIdle { sharing = SharingStatus() }
        publish.assertIsEnabled()
    }

}
