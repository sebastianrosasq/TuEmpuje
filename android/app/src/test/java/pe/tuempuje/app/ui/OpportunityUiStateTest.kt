package pe.tuempuje.app.ui

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.domain.repository.*
import pe.tuempuje.app.presentation.OpportunityViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class OpportunityUiStateTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val stores = mutableListOf<ViewModelStore>()
    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { stores.forEach { it.clear() }; Dispatchers.resetMain() }
    private fun model(repo: FakeOpportunities, session: FakeSession = FakeSession()): OpportunityViewModel =
        OpportunityViewModel(repo, null, null, session).also { vm -> stores += ViewModelStore().apply { put("opportunities", vm) } }
    private fun job(id: String) = Opportunity(id, "company", "Edición", "Estudio", "Creativo", "Arequipa", "S/ 90", "Un día", "Editar", "", 1, 0, false)

    @Test fun `state flow exposes loading and feed without retaining mutable collection references`() = runTest(dispatcher) {
        val repo = FakeOpportunities(); val vm = model(repo)
        assertTrue(vm.uiState.value.loading)
        repo.feed(Result.success(OpportunityFeedSnapshot(listOf(job("first")), false)))
        Snapshot.sendApplyNotifications(); runCurrent()
        val first = vm.uiState.value
        assertEquals(listOf("first"), first.feed.map { it.id })
        assertFalse(first.loading); assertFalse(first.feedFromCache)
        repo.feed(Result.success(OpportunityFeedSnapshot(listOf(job("second")), true)))
        Snapshot.sendApplyNotifications(); runCurrent()
        assertEquals(listOf("second"), vm.uiState.value.feed.map { it.id })
        assertEquals(listOf("first"), first.feed.map { it.id })
        assertTrue(vm.uiState.value.feedFromCache)
    }

    @Test fun `applications and profile project to one state and clear on sign out`() = runTest(dispatcher) {
        val repo = FakeOpportunities(); val session = FakeSession(); val vm = model(repo, session)
        repo.profile(Result.success(OpportunityProfileSnapshot(true, ApplicationProfile(name = "Ana", skills = "Edición"),
            "worker", "person", setOf("Creativo"), "", "", "", true)))
        repo.applications(Result.success(ApplicationSnapshot(mapOf("job" to "completed"), mapOf("job" to true), mapOf("job" to 42L), mapOf("job" to true))))
        Snapshot.sendApplyNotifications(); runCurrent()
        val old = vm.uiState.value
        assertEquals("completed", old.applications["job"])
        assertEquals(true, old.confirmedWork["job"])
        assertEquals(42L, old.applicationSubmittedAt["job"])
        assertEquals(true, old.applicationHasCv["job"])
        assertTrue(old.profileReady); assertEquals("Ana", old.applicationProfile.name)
        session.emit(null)
        Snapshot.sendApplyNotifications(); runCurrent()
        val cleared = vm.uiState.value
        assertNull(cleared.userId); assertTrue(cleared.applications.isEmpty()); assertTrue(cleared.confirmedWork.isEmpty())
        assertFalse(cleared.profileReady); assertEquals("", cleared.applicationProfile.name)
        assertEquals("completed", old.applications["job"])
    }

    @Test fun `feed errors end loading and recovered feed clears the error`() = runTest(dispatcher) {
        val repo = FakeOpportunities(); val vm = model(repo)
        repo.feed(Result.failure(IllegalStateException("offline")))
        Snapshot.sendApplyNotifications(); runCurrent()
        assertFalse(vm.uiState.value.loading); assertNotNull(vm.uiState.value.feedError)
        repo.feed(Result.success(OpportunityFeedSnapshot(emptyList(), false)))
        Snapshot.sendApplyNotifications(); runCurrent()
        assertNull(vm.uiState.value.feedError); assertFalse(vm.uiState.value.loading)
        assertTrue(vm.uiState.value.feed.isEmpty())
    }

    @Test fun `missing session exposes connection error immediately`() = runTest(dispatcher) {
        val vm = OpportunityViewModel(null, null, null, null)
        stores += ViewModelStore().apply { put("missing-session", vm) }
        assertNotNull(vm.uiState.value.error)
        assertNull(vm.uiState.value.userId)
    }

    private class FakeSession : SessionRepository {
        private var uid: String? = "me"
        private var callback: (String?) -> Unit = {}
        override fun currentUserId() = uid
        override fun observeAuthState(callback: (String?) -> Unit): Subscription {
            this.callback = callback; callback(uid); return Subscription {}
        }
        fun emit(uid: String?) { this.uid = uid; callback(uid) }
    }

    private class FakeOpportunities : OpportunityRepository {
        var profile: (Result<OpportunityProfileSnapshot>) -> Unit = {}
        var feed: (Result<OpportunityFeedSnapshot>) -> Unit = {}
        var applications: (Result<ApplicationSnapshot>) -> Unit = {}
        override fun observeProfile(uid: String, callback: (Result<OpportunityProfileSnapshot>) -> Unit): Subscription { profile = callback; return Subscription {} }
        override fun observeOwn(uid: String, callback: (Result<List<Opportunity>>) -> Unit) = Subscription {}
        override fun observePublished(uid: String, callback: (Result<OpportunityFeedSnapshot>) -> Unit): Subscription { feed = callback; return Subscription {} }
        override suspend fun loadRemotePublished(uid: String): OpportunityFeedSnapshot? = null
        override fun observeApplications(uid: String, callback: (Result<ApplicationSnapshot>) -> Unit): Subscription { applications = callback; return Subscription {} }
        override fun observeOpportunity(uid: String, opportunityId: String, callback: (Result<Opportunity?>) -> Unit) = Subscription {}
        override fun observeCandidates(ownerId: String, opportunityId: String, callback: (Result<List<Candidate>>) -> Unit) = Subscription {}
        override suspend fun publish(command: PublishOpportunityCommand) = Unit
        override suspend fun apply(command: ApplyToOpportunityCommand) = Unit
        override suspend fun edit(command: EditOpportunityCommand) = Unit
        override suspend fun remove(ownerId: String, opportunityId: String) = Unit
        override suspend fun removePublicBusiness(ownerId: String, opportunityId: String) = Unit
        override suspend fun candidateCv(opportunityId: String, applicantId: String): ByteArray? = null
        override suspend fun selectCandidate(ownerId: String, opportunityId: String, applicantId: String) = Unit
        override suspend fun withdraw(applicantId: String, opportunityId: String) = Unit
        override suspend fun changeStatus(ownerId: String, opportunityId: String, close: Boolean) = Unit
        override suspend fun updateCandidateStatus(ownerId: String, opportunityId: String, applicantId: String, status: String) = Unit
        override suspend fun cancelSelection(ownerId: String, opportunityId: String, applicantId: String) = Unit
        override suspend fun completeCandidate(ownerId: String, opportunityId: String, applicantId: String) = Unit
        override suspend fun confirmCompletedWork(applicantId: String, opportunityId: String) = Unit
    }
}
