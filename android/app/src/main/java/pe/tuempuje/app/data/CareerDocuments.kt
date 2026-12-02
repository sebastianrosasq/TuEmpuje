package pe.tuempuje.app.data

import com.google.firebase.firestore.DocumentSnapshot
import pe.tuempuje.app.domain.model.*

internal fun Experience.fields(): Map<String, Any> = mapOf("role" to role, "organization" to organization, "start" to start, "end" to end,
    "current" to current, "tasks" to tasks, "achievements" to achievements, "skillIds" to skillIds, "evidenceIds" to evidenceIds,
    "origin" to origin.name, "sourceId" to sourceId)
internal fun Education.fields(): Map<String, Any> = mapOf("institution" to institution, "program" to program, "status" to status,
    "start" to start, "end" to end, "description" to description, "evidenceIds" to evidenceIds, "origin" to origin.name)
internal fun Skill.fields(): Map<String, Any> = mapOf("name" to name, "level" to level, "evidenceIds" to evidenceIds, "origin" to origin.name)
internal fun Evidence.fields(): Map<String, Any> = mapOf("sourceType" to sourceType.name, "sourceId" to sourceId, "quote" to quote, "sourceHash" to sourceHash)
internal fun Requirement.fields(): Map<String, Any> = mapOf("text" to text, "kind" to kind.name, "category" to category.name,
    "evidenceExpected" to evidenceExpected, "sourceQuote" to sourceQuote, "confirmedByPublisher" to confirmedByPublisher)
private fun DocumentSnapshot.text(key: String) = getString(key).orEmpty()
private fun DocumentSnapshot.strings(key: String) = (get(key) as? List<*>)?.filterIsInstance<String>().orEmpty()
private inline fun <reified T : Enum<T>> DocumentSnapshot.enum(key: String): T = enumValueOf(text(key))

// A malformed/unknown schema fails the observation instead of silently changing its provenance.
internal fun DocumentSnapshot.experience() = Experience(id, text("role"), text("organization"), text("start"), text("end"), getBoolean("current") == true,
    strings("tasks"), strings("achievements"), strings("skillIds"), strings("evidenceIds"), enum("origin"), text("sourceId"))
internal fun DocumentSnapshot.education() = Education(id, text("institution"), text("program"), text("status"), text("start"), text("end"), text("description"), strings("evidenceIds"), enum("origin"))
internal fun DocumentSnapshot.skill() = Skill(id, text("name"), text("level"), strings("evidenceIds"), enum("origin"))
internal fun DocumentSnapshot.evidence() = Evidence(id, enum("sourceType"), text("sourceId"), text("quote"), text("sourceHash"))
internal fun DocumentSnapshot.requirement() = Requirement(id, text("text"), enum("kind"), enum("category"), text("evidenceExpected"), text("sourceQuote"), getBoolean("confirmedByPublisher") == true)
