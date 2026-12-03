package pe.tuempuje.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pe.tuempuje.app.profile.*

class ResumeLibraryRepository(context: Context) {
    private val drafts = ResumeDraftStore(context.applicationContext)
    suspend fun list(uid: String) = withContext(Dispatchers.IO) { drafts.summaries(uid) }
    suspend fun create(uid: String, name: String, seed: ResumeDraft) = withContext(Dispatchers.IO) { drafts.createVersion(uid, name, seed) }
    suspend fun rename(uid: String, id: String, name: String) = withContext(Dispatchers.IO) { drafts.renameVersion(uid, id, name) }
    suspend fun delete(uid: String, id: String) = withContext(Dispatchers.IO) { drafts.deleteVersion(uid, id) }
    suspend fun base(uid: String) = withContext(Dispatchers.IO) { drafts.load(uid, null) }
}
