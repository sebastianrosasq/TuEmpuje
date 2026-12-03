package pe.tuempuje.app.ui

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import pe.tuempuje.app.data.*

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val session = ConversationSession("job", "applicant", "applicant", "company", "published")
    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun model(repo: FakeConversation = FakeConversation(), saved: SavedStateHandle = SavedStateHandle(), read: (String) -> Unit = {}): ConversationViewModel =
        ConversationViewModel(session, repo, saved, ConversationReadStore(read))

    private fun ready(vm: ConversationViewModel, repo: FakeConversation) {
        vm.onEvent(ConversationEvent.Start)
        repo.security(false, false, null)
        repo.application("pending", null)
        repo.messages(emptyList(), null)
        assertTrue(vm.uiState.value.canSend)
    }

    @Test fun `waits for both independent block documents before enabling send`() {
        val repo = FakeConversation(); val vm = model(repo)
        vm.onEvent(ConversationEvent.Start)
        repo.application("pending", null)
        repo.security(false, null, null)
        assertFalse(vm.uiState.value.canSend)
        repo.security(false, true, null)
        assertFalse(vm.uiState.value.canSend)
        repo.security(false, false, null)
        assertTrue(vm.uiState.value.canSend)
    }

    @Test fun `security error and withdrawn application prevent sending`() {
        val repo = FakeConversation(); val vm = model(repo); ready(vm, repo)
        repo.security(null, false, IllegalStateException("network"))
        vm.onEvent(ConversationEvent.Draft("Hola")); vm.onEvent(ConversationEvent.Send)
        assertEquals("Hola", vm.uiState.value.draft)
        assertTrue(repo.sent.isEmpty())
        repo.security(false, false, null)
        repo.application("withdrawn", null)
        assertFalse(vm.uiState.value.canSend)
        repo.application("pending", IllegalStateException("status unavailable"))
        assertFalse(vm.uiState.value.canSend)
    }

    @Test fun `failed send retries with same id and has one outbox row`() = runTest(dispatcher) {
        val repo = FakeConversation(); var attempts = 0
        repo.deliver = { if (attempts++ == 0) throw IllegalStateException("offline") }
        val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.Draft(" Hola ")); vm.onEvent(ConversationEvent.Send)
        val failed = vm.uiState.value.outbox.single()
        assertEquals(OutgoingState.FAILED, failed.state)
        assertEquals("Hola", failed.text)
        assertEquals("", vm.uiState.value.draft)
        vm.onEvent(ConversationEvent.Retry(failed.id))
        assertEquals(1, repo.idsCreated)
        assertEquals(listOf(failed.id, failed.id), repo.sent.map { it.first })
        assertEquals(OutgoingState.SENT, vm.uiState.value.outbox.single().state)
    }

    @Test fun `pending attempt cannot be retried concurrently`() = runTest(dispatcher) {
        val repo = FakeConversation(); val response = CompletableDeferred<Unit>()
        repo.deliver = { response.await() }
        val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.Draft("Hola")); vm.onEvent(ConversationEvent.Send)
        vm.onEvent(ConversationEvent.Retry(vm.uiState.value.outbox.single().id))
        assertEquals(1, repo.sent.size)
        response.complete(Unit)
        assertEquals(OutgoingState.SENT, vm.uiState.value.outbox.single().state)
    }

    @Test fun `timeout keeps stable id for retry`() = runTest(dispatcher) {
        val repo = FakeConversation(); val response = CompletableDeferred<Unit>()
        repo.deliver = { response.await() }
        val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.Draft("Hola")); vm.onEvent(ConversationEvent.Send)
        val id = vm.uiState.value.outbox.single().id
        advanceTimeBy(15_001); runCurrent()
        assertEquals(OutgoingState.FAILED, vm.uiState.value.outbox.single().state)
        repo.deliver = {}
        vm.onEvent(ConversationEvent.Retry(id))
        assertEquals(listOf(id, id), repo.sent.map { it.first })
    }

    @Test fun `server acknowledgement removes pending duplicate and updates read receipt`() = runTest(dispatcher) {
        val repo = FakeConversation(); val read = mutableListOf<String>()
        val vm = model(repo, read = read::add); ready(vm, repo)
        vm.onEvent(ConversationEvent.Draft("Hola")); vm.onEvent(ConversationEvent.Send)
        val id = vm.uiState.value.outbox.single().id
        repo.messages(listOf(ConversationMessage(id, "applicant", "Hola", null)), null)
        assertTrue(vm.uiState.value.outbox.isEmpty())
        assertEquals(id, vm.uiState.value.messages.single().id)
        assertEquals(listOf(id), read)
    }

    @Test fun `stop removes listeners and ignores stale callbacks after refresh`() {
        val repo = FakeConversation(); val vm = model(repo); ready(vm, repo)
        val staleMessages = repo.messages
        vm.onEvent(ConversationEvent.Start)
        assertEquals(1, repo.subscriptions)
        vm.onEvent(ConversationEvent.Stop)
        assertEquals(4, repo.removals)
        assertFalse(vm.uiState.value.canSend)
        vm.onEvent(ConversationEvent.Start)
        staleMessages(listOf(ConversationMessage("stale", "company", "old", null)), null)
        assertTrue(vm.uiState.value.messages.isEmpty())
        repo.security(false, false, null); repo.application("selected", null)
        assertTrue(vm.uiState.value.canSend)
        vm.onEvent(ConversationEvent.Stop)
    }

    @Test fun `draft and failed message survive saved state recreation`() = runTest(dispatcher) {
        val repo = FakeConversation(); repo.deliver = { throw IllegalStateException("offline") }
        val saved = SavedStateHandle(); val vm = model(repo, saved); ready(vm, repo)
        vm.onEvent(ConversationEvent.Draft("No enviado")); vm.onEvent(ConversationEvent.Send)
        vm.onEvent(ConversationEvent.Draft("Siguiente borrador"))
        val restored = model(FakeConversation(), SavedStateHandle(mapOf(
            "draft" to saved.get<String>("draft"), "outbox" to saved.get<ArrayList<String>>("outbox"),
        )))
        assertEquals("Siguiente borrador", restored.uiState.value.draft)
        assertEquals(vm.uiState.value.outbox, restored.uiState.value.outbox)
        assertFalse(restored.uiState.value.canSend)
    }

    @Test fun `editing failed message preserves a newer draft`() = runTest(dispatcher) {
        val repo = FakeConversation(); repo.deliver = { throw IllegalStateException("offline") }
        val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.Draft("Anterior")); vm.onEvent(ConversationEvent.Send)
        val id = vm.uiState.value.outbox.single().id
        vm.onEvent(ConversationEvent.Draft("Texto nuevo")); vm.onEvent(ConversationEvent.Edit(id))
        assertEquals("Texto nuevo", vm.uiState.value.draft)
        assertTrue(vm.uiState.value.outbox.isEmpty())
    }

    @Test fun `block and unblock follow acknowledged state`() = runTest(dispatcher) {
        val repo = FakeConversation(); val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.ShowBlock); vm.onEvent(ConversationEvent.Block)
        assertEquals(listOf(true), repo.blocks)
        assertFalse(vm.uiState.value.canSend)
        assertFalse(vm.uiState.value.confirmBlock)
        vm.onEvent(ConversationEvent.Block)
        assertEquals(listOf(true, false), repo.blocks)
        assertTrue(vm.uiState.value.canSend)
        repo.security(false, true, null)
        assertFalse(vm.uiState.value.canSend)
    }

    @Test fun `block failure does not pretend success`() = runTest(dispatcher) {
        val repo = FakeConversation(); repo.blockFailure = true
        val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.ShowBlock); vm.onEvent(ConversationEvent.Block)
        assertTrue(vm.uiState.value.confirmBlock)
        assertEquals(false, vm.uiState.value.blockedByMe)
        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.blockBusy)
    }

    @Test fun `report retries use one report id and require details`() = runTest(dispatcher) {
        val repo = FakeConversation(); val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.Report)
        assertTrue(repo.reports.isEmpty())
        vm.onEvent(ConversationEvent.ReportDetails("Descripción válida del incidente"))
        repo.reportFailure = true
        vm.onEvent(ConversationEvent.Report)
        assertNotNull(vm.uiState.value.reportError)
        repo.reportFailure = false
        vm.onEvent(ConversationEvent.Report); vm.onEvent(ConversationEvent.Report)
        assertEquals(2, repo.reports.size)
        assertEquals(1, repo.reports.distinct().size)
        assertTrue(vm.uiState.value.reportSent)
    }

    @Test fun `invalid participant never opens subscriptions`() {
        val repo = FakeConversation()
        val vm = ConversationViewModel(session.copy(uid = "third-account"), repo, SavedStateHandle(), ConversationReadStore {})
        vm.onEvent(ConversationEvent.Start)
        assertEquals(0, repo.subscriptions)
        assertFalse(vm.uiState.value.canSend)
        assertNotNull(vm.uiState.value.error)
    }

    @Test fun `opportunity status changes preserve draft and enforce conversation availability`() {
        val repo = FakeConversation(); val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.Draft("Borrador conservado"))
        vm.onEvent(ConversationEvent.OpportunityStatus("cancelled"))
        assertFalse(vm.uiState.value.canSend)
        vm.onEvent(ConversationEvent.OpportunityStatus("closed"))
        assertTrue(vm.uiState.value.canSend)
        assertEquals("Borrador conservado", vm.uiState.value.draft)
        assertEquals(1, repo.subscriptions)
    }

    @Test fun `concurrent messages retain individual states when replies finish out of order`() = runTest(dispatcher) {
        val repo = FakeConversation(); val first = CompletableDeferred<Unit>(); val second = CompletableDeferred<Unit>()
        var attempt = 0
        repo.deliver = { if (attempt++ == 0) first.await() else second.await() }
        val vm = model(repo); ready(vm, repo)
        vm.onEvent(ConversationEvent.Draft("Primero")); vm.onEvent(ConversationEvent.Send)
        vm.onEvent(ConversationEvent.Draft("Segundo")); vm.onEvent(ConversationEvent.Send)
        second.complete(Unit)
        assertEquals(listOf(OutgoingState.SENDING, OutgoingState.SENT), vm.uiState.value.outbox.map { it.state })
        first.complete(Unit)
        assertEquals(listOf(OutgoingState.SENT, OutgoingState.SENT), vm.uiState.value.outbox.map { it.state })
        assertEquals(listOf("Primero", "Segundo"), vm.uiState.value.outbox.map { it.text })
    }

    private class FakeConversation : ConversationGateway {
        var security: (Boolean?, Boolean?, Throwable?) -> Unit = { _, _, _ -> }
        var application: (String?, Throwable?) -> Unit = { _, _ -> }
        var messages: (List<ConversationMessage>?, Throwable?) -> Unit = { _, _ -> }
        var subscriptions = 0; var removals = 0; var idsCreated = 0
        val sent = mutableListOf<Pair<String, String>>()
        val blocks = mutableListOf<Boolean>(); val reports = mutableListOf<String>()
        var deliver: suspend () -> Unit = {}; var blockFailure = false; var reportFailure = false
        override fun observeSecurity(jobId: String, applicantId: String, uid: String, otherUid: String, callback: (Boolean?, Boolean?, Throwable?) -> Unit): List<ConversationSubscription> {
            subscriptions++; security = callback
            return listOf(ConversationSubscription { removals++ }, ConversationSubscription { removals++ })
        }
        override fun observeApplication(jobId: String, applicantId: String, callback: (String?, Throwable?) -> Unit): ConversationSubscription {
            application = callback; return ConversationSubscription { removals++ }
        }
        override fun observeMessages(jobId: String, applicantId: String, callback: (List<ConversationMessage>?, Throwable?) -> Unit): ConversationSubscription {
            messages = callback; return ConversationSubscription { removals++ }
        }
        override fun newMessageId(jobId: String, applicantId: String): String = "message-${++idsCreated}"
        override suspend fun send(jobId: String, applicantId: String, uid: String, text: String, messageId: String) { sent += messageId to text; deliver() }
        override suspend fun setBlocked(jobId: String, applicantId: String, uid: String, blocked: Boolean) {
            if (blockFailure) throw IllegalStateException("offline")
            blocks += blocked
        }
        override suspend fun report(reportId: String, uid: String, jobId: String, applicantId: String, reason: String, details: String) {
            reports += reportId
            if (reportFailure) throw IllegalStateException("offline")
        }
    }
}
