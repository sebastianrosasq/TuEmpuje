package pe.tuempuje.app.domain.model

enum class CandidateBucket(val label: String) {
    ALL("Todas"), NEW("Nuevas"), REVIEW("En revisión"), SHORTLISTED("Preseleccionadas"), INTERVIEW("Entrevista"), SELECTED("Seleccionadas"), COMPLETED("Finalizadas"), CLOSED("Cerradas")
}

fun Candidate.inBucket(bucket: CandidateBucket): Boolean = when (bucket) {
    CandidateBucket.ALL -> true; CandidateBucket.NEW -> status == "pending"; CandidateBucket.REVIEW -> status == "reviewing"
    CandidateBucket.SHORTLISTED -> status == "shortlisted"; CandidateBucket.INTERVIEW -> status == "interview"
    CandidateBucket.SELECTED -> status == "selected"; CandidateBucket.COMPLETED -> status == "completed"
    CandidateBucket.CLOSED -> status in setOf("rejected", "withdrawn", "cancelled")
}

fun canMoveCandidate(from: String, to: String) = from in setOf("pending", "reviewing", "shortlisted", "interview") &&
    to in setOf("reviewing", "shortlisted", "interview", "rejected") && from != to
