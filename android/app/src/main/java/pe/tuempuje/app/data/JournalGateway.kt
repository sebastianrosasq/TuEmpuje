package pe.tuempuje.app.data

fun interface JournalSubscription { fun remove() }

interface JournalGateway {
    fun newId(): String
    fun observe(callback: (Result<List<JournalEntry>>) -> Unit): JournalSubscription
    suspend fun delete(id: String)
    suspend fun save(entry: JournalEntry, isNew: Boolean)
}
