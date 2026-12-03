package pe.tuempuje.app.domain.model

object EmploymentConditions {
    val contracts = listOf("Por coordinar", "Indeterminado", "Plazo fijo", "Prácticas preprofesionales", "Prácticas profesionales", "Servicios independientes", "Trabajo por tarea")
    val schedules = listOf("Por coordinar", "Tiempo completo", "Tiempo parcial", "Por horas", "Por tarea")
    val education = listOf("Por coordinar", "Sin requisito", "Secundaria", "Técnica en curso", "Técnica completa", "Universitaria en curso", "Universitaria completa")
    fun valid(contract: String, schedule: String, education: String, months: Int?) =
        (contract.isEmpty() || contract in contracts) && (schedule.isEmpty() || schedule in schedules) &&
            (education.isEmpty() || education in this.education) && (months == null || months in 0..600)
}
