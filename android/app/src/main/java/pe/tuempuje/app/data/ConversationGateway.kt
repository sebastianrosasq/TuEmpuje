package pe.tuempuje.app.data

/** Firebase listener lifetime without exposing Firestore to the ViewModel. */
fun interface ConversationSubscription { fun remove() }

interface ConversationGateway {
    fun observeSecurity(jobId: String, applicantId: String, uid: String, otherUid: String,
        callback: (Boolean?, Boolean?, Throwable?) -> Unit): List<ConversationSubscription>
    fun observeApplication(jobId: String, applicantId: String,
        callback: (String?, Throwable?) -> Unit): ConversationSubscription
    fun observeMessages(jobId: String, applicantId: String,
        callback: (List<ConversationMessage>?, Throwable?) -> Unit): ConversationSubscription
    fun newMessageId(jobId: String, applicantId: String): String
    suspend fun send(jobId: String, applicantId: String, uid: String, text: String, messageId: String)
    suspend fun setBlocked(jobId: String, applicantId: String, uid: String, blocked: Boolean)
    suspend fun report(reportId: String, uid: String, jobId: String, applicantId: String, reason: String, details: String)
}

fun interface ConversationReadStore { fun markRead(messageId: String) }
