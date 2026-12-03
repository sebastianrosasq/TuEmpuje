package pe.tuempuje.app.ui

import org.junit.Assert.*
import org.junit.Test
import pe.tuempuje.app.data.*
import pe.tuempuje.app.domain.model.Opportunity

class InboxViewModelTest {
    private fun job(id: String, own: Boolean = false, status: String = "published") = Opportunity(
        id, if (own) "me" else "company", "Oferta $id", "Empresa", "Creativo", "Arequipa", "S/ 90", "Un día", "Apoyo", "", 1, 0, own, status,
    )
    private fun start(vm: InboxViewModel, jobs: List<Opportunity>, applications: Map<String, String> = emptyMap()) {
        vm.onEvent(InboxEvent.Sources(InboxSources(jobs, applications)))
        vm.onEvent(InboxEvent.Start)
    }

    @Test fun `combines employer and applicant threads with read only states`() {
        val repo = FakeInbox(); val vm = InboxViewModel("me", repo, FakeReads())
        start(vm, listOf(job("own", true), job("applied"), job("other")), mapOf("applied" to "withdrawn"))
        assertTrue(vm.uiState.value.loading)
        repo.apps.getValue("own").last()(listOf(InboxApplication("candidate", "Ana", "pending")), null)
        assertFalse(vm.uiState.value.loading)
        assertEquals(setOf("own/candidate", "applied/me"), vm.uiState.value.entries.map { it.key }.toSet())
        assertTrue(vm.uiState.value.entries.first { it.jobId == "applied" }.readOnly)
        assertFalse(vm.uiState.value.entries.first { it.jobId == "own" }.readOnly)
    }

    @Test fun `previews subscribe only for visible rows and detach without duplicate listeners`() {
        val repo = FakeInbox(); val reads = FakeReads(); val vm = InboxViewModel("me", repo, reads)
        val jobs = (1..100).map { job("$it") }
        start(vm, jobs, jobs.associate { it.id to "pending" })
        assertEquals(0, repo.previewCalls)
        vm.onEvent(InboxEvent.ShowRow("1/me")); vm.onEvent(InboxEvent.ShowRow("1/me"))
        assertEquals(1, repo.previewCalls); assertEquals(1, reads.calls)
        vm.onEvent(InboxEvent.ShowRow("2/me"))
        assertEquals(2, repo.previewCalls)
        vm.onEvent(InboxEvent.HideRow("1/me"))
        assertEquals(1, repo.previewRemovals); assertEquals(1, reads.removals)
        vm.onEvent(InboxEvent.Stop)
        assertEquals(2, repo.previewRemovals); assertEquals(2, reads.removals)
    }

    @Test fun `read receipt updates unread badge and own messages never appear unread`() {
        val repo = FakeInbox(); val reads = FakeReads(); val vm = InboxViewModel("me", repo, reads)
        start(vm, listOf(job("1")), mapOf("1" to "pending"))
        vm.onEvent(InboxEvent.ShowRow("1/me"))
        repo.messages.getValue("1/me")(InboxLastMessage("m1", "company", "Hola"), null)
        assertTrue(vm.uiState.value.entries.single().unread("me"))
        reads.callbacks.getValue("1/me")("m1")
        assertFalse(vm.uiState.value.entries.single().unread("me"))
        repo.messages.getValue("1/me")(InboxLastMessage("m2", "me", "Respuesta"), null)
        assertFalse(vm.uiState.value.entries.single().unread("me"))
    }

    @Test fun `unchanged sources do not reopen employer subscriptions`() {
        val repo = FakeInbox(); val vm = InboxViewModel("me", repo, FakeReads())
        start(vm, listOf(job("1", true)))
        vm.onEvent(InboxEvent.Sources(InboxSources(listOf(job("1", true)))))
        vm.onEvent(InboxEvent.Start)
        assertEquals(1, repo.apps.getValue("1").size)
        vm.onEvent(InboxEvent.Sources(InboxSources(listOf(job("1", true, "cancelled")))))
        repo.apps.getValue("1").last()(listOf(InboxApplication("a", "Ana", "pending")), null)
        assertTrue(vm.uiState.value.entries.single().readOnly)
    }

    @Test fun `removed and readded job rejects stale subscription results`() {
        val repo = FakeInbox(); val vm = InboxViewModel("me", repo, FakeReads())
        start(vm, listOf(job("1", true)))
        val old = repo.apps.getValue("1").last()
        vm.onEvent(InboxEvent.Sources(InboxSources()))
        vm.onEvent(InboxEvent.Sources(InboxSources(listOf(job("1", true)))))
        old(listOf(InboxApplication("old", "Old", "pending")), null)
        assertTrue(vm.uiState.value.entries.isEmpty())
        repo.apps.getValue("1").last()(listOf(InboxApplication("new", "New", "pending")), null)
        assertEquals("new", vm.uiState.value.entries.single().applicantId)
    }

    @Test fun `failure ends loading and retry removes old listeners`() {
        val repo = FakeInbox(); val vm = InboxViewModel("me", repo, FakeReads())
        start(vm, listOf(job("1", true)))
        val old = repo.apps.getValue("1").last()
        old(null, IllegalStateException("offline"))
        assertFalse(vm.uiState.value.loading)
        assertNotNull(vm.uiState.value.error)
        vm.onEvent(InboxEvent.Retry)
        assertEquals(1, repo.appRemovals)
        old(listOf(InboxApplication("stale", "Stale", "pending")), null)
        assertTrue(vm.uiState.value.entries.isEmpty())
        repo.apps.getValue("1").last()(emptyList(), null)
        assertNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.loading)
    }

    @Test fun `hidden row ignores late preview updates`() {
        val repo = FakeInbox(); val vm = InboxViewModel("me", repo, FakeReads())
        start(vm, listOf(job("1")), mapOf("1" to "pending"))
        vm.onEvent(InboxEvent.ShowRow("1/me"))
        val old = repo.messages.getValue("1/me")
        vm.onEvent(InboxEvent.HideRow("1/me"))
        old(InboxLastMessage("late", "company", "old"), null)
        assertNull(vm.uiState.value.entries.single().lastMessage)
    }

    @Test fun `blank user never subscribes to account data`() {
        val repo = FakeInbox(); val vm = InboxViewModel("", repo, FakeReads())
        start(vm, listOf(job("1", true)))
        assertTrue(repo.apps.isEmpty()); assertTrue(vm.uiState.value.entries.isEmpty())
    }

    private class FakeInbox : InboxGateway {
        val apps = mutableMapOf<String, MutableList<(List<InboxApplication>?, Throwable?) -> Unit>>()
        val messages = mutableMapOf<String, (InboxLastMessage?, Throwable?) -> Unit>()
        var appRemovals = 0; var previewCalls = 0; var previewRemovals = 0
        override fun observeApplications(jobId: String, callback: (List<InboxApplication>?, Throwable?) -> Unit): InboxSubscription {
            apps.getOrPut(jobId) { mutableListOf() } += callback
            return InboxSubscription { appRemovals++ }
        }
        override fun observeLastMessage(jobId: String, applicantId: String, callback: (InboxLastMessage?, Throwable?) -> Unit): InboxSubscription {
            previewCalls++; messages["$jobId/$applicantId"] = callback
            return InboxSubscription { previewRemovals++ }
        }
    }
    private class FakeReads : InboxReadStore {
        val callbacks = mutableMapOf<String, (String?) -> Unit>()
        var calls = 0; var removals = 0
        override fun observe(jobId: String, applicantId: String, callback: (String?) -> Unit): InboxSubscription {
            calls++; callbacks["$jobId/$applicantId"] = callback; callback(null)
            return InboxSubscription { removals++ }
        }
    }
}
