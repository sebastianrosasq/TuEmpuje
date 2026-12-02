package pe.tuempuje.app.ui

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import pe.tuempuje.app.data.*
import pe.tuempuje.app.ui.auth.*

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }
    private fun entry(id: String = "entry") = JournalEntry(id, "Edición", "Edité dos videos para una actividad", "Edición", "Proyecto", "Instituto", "Organizar entregas", "2026")
    private fun ready(vm: JournalViewModel, repo: FakeJournal, entries: List<JournalEntry> = emptyList()) {
        vm.onEvent(JournalEvent.Start); repo.callbacks.last()(Result.success(entries))
    }
    private fun fill(vm: JournalViewModel) {
        vm.onEvent(JournalEvent.Change(JournalField.TITLE, " Proyecto "))
        vm.onEvent(JournalEvent.Change(JournalField.DESCRIPTION, " Organicé materiales para una actividad "))
    }

    @Test fun `creation waits for loaded journal and validates required text`() = runTest(dispatcher) {
        val repo = FakeJournal(); val vm = JournalViewModel(repo, SavedStateHandle())
        vm.onEvent(JournalEvent.Edit(null)); assertNull(vm.uiState.value.editor)
        ready(vm, repo); vm.onEvent(JournalEvent.Edit(null)); vm.onEvent(JournalEvent.Save)
        assertTrue(repo.saved.isEmpty())
        fill(vm); vm.onEvent(JournalEvent.Save)
        assertEquals("Proyecto", repo.saved.single().first.title)
        assertEquals(true, repo.saved.single().second)
        assertNull(vm.uiState.value.editor)
    }

    @Test fun `existing entry updates instead of creating another id`() = runTest(dispatcher) {
        val repo = FakeJournal(); val vm = JournalViewModel(repo, SavedStateHandle()); val original = entry()
        ready(vm, repo, listOf(original)); vm.onEvent(JournalEvent.Edit(original))
        vm.onEvent(JournalEvent.Change(JournalField.LEARNING, "Nueva reflexión")); vm.onEvent(JournalEvent.Save)
        assertEquals(0, repo.ids)
        assertEquals(original.id, repo.saved.single().first.id)
        assertEquals(false, repo.saved.single().second)
    }

    @Test fun `failed save retains draft and stable id for retry`() = runTest(dispatcher) {
        val repo = FakeJournal(); repo.saveFailure = true
        val vm = JournalViewModel(repo, SavedStateHandle()); ready(vm, repo)
        vm.onEvent(JournalEvent.Edit(null)); fill(vm)
        val id = vm.uiState.value.editor!!.entry.id
        vm.onEvent(JournalEvent.Save)
        assertNotNull(vm.uiState.value.error); assertFalse(vm.uiState.value.saving)
        assertEquals(id, vm.uiState.value.editor!!.entry.id)
        repo.saveFailure = false; vm.onEvent(JournalEvent.Save)
        assertEquals(listOf(id, id), repo.saved.map { it.first.id }); assertEquals(1, repo.ids)
    }

    @Test fun `timeout leaves recoverable form and prevents parallel save`() = runTest(dispatcher) {
        val repo = FakeJournal(); repo.saveResponse = CompletableDeferred()
        val vm = JournalViewModel(repo, SavedStateHandle()); ready(vm, repo)
        vm.onEvent(JournalEvent.Edit(null)); fill(vm); vm.onEvent(JournalEvent.Save)
        vm.onEvent(JournalEvent.Save); vm.onEvent(JournalEvent.Leave)
        assertEquals(1, repo.saved.size); assertTrue(vm.uiState.value.saving)
        assertFalse(vm.uiState.value.exitRequested)
        advanceTimeBy(15_001); runCurrent()
        assertFalse(vm.uiState.value.saving); assertNotNull(vm.uiState.value.editor)
        assertTrue(vm.uiState.value.error!!.contains("No se confirmó"))
    }

    @Test fun `dirty form asks to discard and unchanged form simply closes`() {
        val repo = FakeJournal(); val vm = JournalViewModel(repo, SavedStateHandle()); ready(vm, repo)
        vm.onEvent(JournalEvent.Edit(null)); vm.onEvent(JournalEvent.Leave)
        assertNull(vm.uiState.value.editor); assertFalse(vm.uiState.value.confirmDiscard)
        vm.onEvent(JournalEvent.Edit(null)); fill(vm); vm.onEvent(JournalEvent.Leave)
        assertTrue(vm.uiState.value.confirmDiscard); assertNotNull(vm.uiState.value.editor)
        vm.onEvent(JournalEvent.KeepEditing); assertFalse(vm.uiState.value.confirmDiscard)
        vm.onEvent(JournalEvent.Leave); vm.onEvent(JournalEvent.Discard)
        assertNull(vm.uiState.value.editor)
        vm.onEvent(JournalEvent.Leave); assertTrue(vm.uiState.value.exitRequested)
        vm.onEvent(JournalEvent.ExitHandled); assertFalse(vm.uiState.value.exitRequested)
    }

    @Test fun `form and original snapshot survive recreation`() {
        val repo = FakeJournal(); val saved = SavedStateHandle()
        val vm = JournalViewModel(repo, saved); ready(vm, repo, listOf(entry()))
        vm.onEvent(JournalEvent.Edit(entry())); vm.onEvent(JournalEvent.Change(JournalField.TITLE, "Modificado"))
        val copy = SavedStateHandle(mapOf(
            "editing" to saved.get<Boolean>("editing"), "existing" to saved.get<Boolean>("existing"),
            "entry" to saved.get<ArrayList<String>>("entry"), "original" to saved.get<ArrayList<String>>("original"),
        ))
        val restored = JournalViewModel(FakeJournal(), copy)
        assertEquals(vm.uiState.value.editor, restored.uiState.value.editor)
        restored.onEvent(JournalEvent.Leave)
        assertTrue(restored.uiState.value.confirmDiscard)
    }

    @Test fun `delete requires confirmation and failure retains selected entry`() = runTest(dispatcher) {
        val repo = FakeJournal(); val vm = JournalViewModel(repo, SavedStateHandle()); ready(vm, repo, listOf(entry()))
        vm.onEvent(JournalEvent.Delete); assertTrue(repo.deleted.isEmpty())
        vm.onEvent(JournalEvent.RequestDelete(entry())); repo.deleteFailure = true; vm.onEvent(JournalEvent.Delete)
        assertEquals(entry(), vm.uiState.value.deleteEntry); assertNotNull(vm.uiState.value.error)
        repo.deleteFailure = false; vm.onEvent(JournalEvent.Delete)
        assertNull(vm.uiState.value.deleteEntry); assertEquals(listOf("entry", "entry"), repo.deleted)
    }

    @Test fun `refresh removes old listener and ignores late results while keeping form`() {
        val repo = FakeJournal(); val vm = JournalViewModel(repo, SavedStateHandle()); ready(vm, repo)
        vm.onEvent(JournalEvent.Edit(null)); fill(vm)
        val old = repo.callbacks.last()
        vm.onEvent(JournalEvent.Refresh)
        assertEquals(1, repo.removed)
        old(Result.success(listOf(entry("stale"))))
        assertTrue(vm.uiState.value.entries.isEmpty())
        repo.callbacks.last()(Result.success(listOf(entry("new"))))
        assertEquals("new", vm.uiState.value.entries.single().id)
        assertEquals(" Proyecto ", vm.uiState.value.editor!!.entry.title)
        vm.onEvent(JournalEvent.Stop); assertEquals(2, repo.removed)
    }

    @Test fun `field limits and skill toggles preserve real selections`() {
        val repo = FakeJournal(); val vm = JournalViewModel(repo, SavedStateHandle()); ready(vm, repo)
        vm.onEvent(JournalEvent.Edit(null)); vm.onEvent(JournalEvent.Change(JournalField.TITLE, "x".repeat(200)))
        assertEquals(100, vm.uiState.value.editor!!.entry.title.length)
        vm.onEvent(JournalEvent.ToggleSkill("Edición")); vm.onEvent(JournalEvent.ToggleSkill("Trabajo en equipo"))
        assertEquals("Edición, Trabajo en equipo", vm.uiState.value.editor!!.entry.skills)
        vm.onEvent(JournalEvent.ToggleSkill("edición"))
        assertEquals("Trabajo en equipo", vm.uiState.value.editor!!.entry.skills)
        vm.onEvent(JournalEvent.Change(JournalField.KIND, "unknown"))
        assertEquals("Proyecto", vm.uiState.value.editor!!.entry.kind)
    }

    @Test fun `fifty entries prevent creating another and cv status refreshes on start`() {
        val repo = FakeJournal(); var cv = false
        val vm = JournalViewModel(repo, SavedStateHandle()) { cv }
        ready(vm, repo, (1..50).map { entry("$it") })
        vm.onEvent(JournalEvent.Edit(null)); assertEquals(0, repo.ids)
        assertNull(vm.uiState.value.editor); assertFalse(vm.uiState.value.hasCv)
        vm.onEvent(JournalEvent.Stop); cv = true; vm.onEvent(JournalEvent.Start)
        assertTrue(vm.uiState.value.hasCv)
    }

    private class FakeJournal : JournalGateway {
        var ids = 0; var removed = 0; var saveFailure = false; var deleteFailure = false
        var saveResponse: CompletableDeferred<Unit>? = null
        val callbacks = mutableListOf<(Result<List<JournalEntry>>) -> Unit>()
        val saved = mutableListOf<Pair<JournalEntry, Boolean>>(); val deleted = mutableListOf<String>()
        override fun newId() = "journal-${++ids}"
        override fun observe(callback: (Result<List<JournalEntry>>) -> Unit): JournalSubscription {
            callbacks += callback; return JournalSubscription { removed++ }
        }
        override suspend fun save(entry: JournalEntry, isNew: Boolean) {
            saved += entry to isNew; saveResponse?.await()
            if (saveFailure) throw IllegalStateException("offline")
        }
        override suspend fun delete(id: String) { deleted += id; if (deleteFailure) throw IllegalStateException("offline") }
    }
}
