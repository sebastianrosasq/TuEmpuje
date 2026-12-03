package pe.tuempuje.app.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.tuempuje.app.data.AssistantGateway
import pe.tuempuje.app.data.OpportunityDraft
import pe.tuempuje.app.data.ResumeSuggestion

@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opportunity event emits loading and success`() = runTest(dispatcher) {
        val expected = OpportunityDraft("Apoyo en tienda", "Ordenar productos", "Puntualidad", "", "Revisa los datos")
        val response = CompletableDeferred<OpportunityDraft>()
        val viewModel = AssistantViewModel(FakeAssistant(opportunity = { response.await() }))

        assertEquals(AssistantUiState.Idle, viewModel.uiState.value)
        viewModel.onEvent(AssistantEvent.DraftOpportunity("Necesito apoyo en mi tienda", true, "Ayudantía", "Ordenar productos"))
        assertEquals(AssistantUiState.Loading, viewModel.uiState.value)

        response.complete(expected)
        advanceUntilIdle()

        assertEquals(AssistantUiState.Success(AssistantResult.Opportunity(expected)), viewModel.uiState.value)
    }

    @Test
    fun `resume event preserves assistant result`() = runTest(dispatcher) {
        val expected = ResumeSuggestion("Perfil", "Edición", "Proyecto audiovisual", "Curso", "", "Sin datos inventados")
        val viewModel = AssistantViewModel(FakeAssistant(resume = { expected }))

        viewModel.onEvent(AssistantEvent.DraftResume("Editor", "Edición", "Proyecto audiovisual", "Curso", "", "", ""))
        advanceUntilIdle()

        assertEquals(AssistantUiState.Success(AssistantResult.Resume(expected)), viewModel.uiState.value)
    }

    @Test
    fun `network failure emits the existing user message`() = runTest(dispatcher) {
        val viewModel = AssistantViewModel(FakeAssistant(resume = { throw IllegalStateException("Unable to resolve host") }))

        viewModel.onEvent(AssistantEvent.DraftResume("", "Edición", "", "", "", "", ""))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is AssistantUiState.Error)
        assertEquals("No hay conexión con el servicio. Inténtalo más tarde o continúa manualmente", (state as AssistantUiState.Error).message)
    }

    @Test
    fun `clear cancels a pending request and returns to idle`() = runTest(dispatcher) {
        val pending = CompletableDeferred<ResumeSuggestion>()
        val viewModel = AssistantViewModel(FakeAssistant(pdf = { pending.await() }))

        viewModel.onEvent(AssistantEvent.ReviewResumePdf("%PDF-1".toByteArray(), ""))
        assertEquals(AssistantUiState.Loading, viewModel.uiState.value)
        viewModel.onEvent(AssistantEvent.Clear)

        assertEquals(AssistantUiState.Idle, viewModel.uiState.value)
        pending.complete(ResumeSuggestion("", "", "", "", ""))
        advanceUntilIdle()
        assertEquals(AssistantUiState.Idle, viewModel.uiState.value)
    }
}

private class FakeAssistant(
    private val opportunity: suspend () -> OpportunityDraft = { error("Unexpected opportunity request") },
    private val resume: suspend () -> ResumeSuggestion = { error("Unexpected resume request") },
    private val pdf: suspend () -> ResumeSuggestion = { error("Unexpected PDF request") },
) : AssistantGateway {
    override suspend fun reviewResumePdf(pdf: ByteArray, opportunityRequirements: String): ResumeSuggestion = this.pdf()

    override suspend fun draftResume(
        goal: String,
        skills: String,
        experience: String,
        education: String,
        instruction: String,
        opportunityRequirements: String,
        answers: String,
    ): ResumeSuggestion = resume()

    override suspend fun draftOpportunity(
        input: String,
        noExperienceRequired: Boolean?,
        category: String,
        taskDetails: String,
    ): OpportunityDraft = opportunity()
}
