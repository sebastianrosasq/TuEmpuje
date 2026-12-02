package pe.tuempuje.app.ui.publish

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

internal data class WorkTemplate(val label: String, val title: String, val description: String, val requirements: String, val category: String)

internal val workTemplates = listOf(
    WorkTemplate("Administración", "Apoyo administrativo", "Organizar documentos y apoyar en el registro de información con las pautas que proporcionaremos", "Orden y atención al detalle", "Administración"),
    WorkTemplate("Logística", "Apoyo en preparación de pedidos", "Organizar productos y preparar pedidos siguiendo la lista y las indicaciones del responsable", "Organización y cuidado de los materiales", "Logística"),
    WorkTemplate("Educación", "Apoyo para actividad educativa", "Preparar materiales y acompañar las actividades indicadas por la persona responsable", "Comunicación y disposición para aprender", "Educación"),
    WorkTemplate("Programación", "Apoyo en proyecto de software", "Colaborar en tareas delimitadas de un proyecto con el acompañamiento del responsable técnico", "Indica las herramientas necesarias para el proyecto", "Programación"),
    WorkTemplate("Creativo", "Apoyo para proyecto creativo", "Preparar propuestas y materiales a partir de las referencias que proporcionaremos", "Indica el tipo de proyecto y las habilidades necesarias", "Creativo"),
    WorkTemplate("Servicios", "Apoyo en servicio coordinado", "Realizar las tareas del servicio que acordaremos con indicaciones y materiales definidos", "Responsabilidad y cumplimiento de las tareas acordadas", "Servicios"),
    WorkTemplate("Otro", "Apoyo para una actividad", "Colaborar en una actividad con tareas y entregables que definiremos antes de comenzar", "Describe los conocimientos necesarios para la actividad", "Otro"),
    WorkTemplate("Campaña", "Apoyo en campaña", "Apoyar en la preparación y atención durante una campaña, según las tareas que coordinemos", "Comunicación y puntualidad", "Eventos"),
    WorkTemplate("Contenido digital", "Edición de contenido", "Preparar y editar piezas de contenido con los materiales y pautas que proporcionaremos", "Conocimientos básicos de edición", "Diseño y edición"),
    WorkTemplate("Ayudantía", "Asistente para proyecto", "Apoyar al responsable del proyecto con la organización de materiales y las tareas acordadas", "Organización y disposición para aprender", "Ayudantía"),
    WorkTemplate("Apoyo en negocio", "Apoyo en atención", "Apoyar con la atención y organización de productos durante el horario acordado", "Trato cordial y responsabilidad", "Ventas y atención"),
)

/** Solo copia una compensación con cantidad y unidad inequívocas; lo ambiguo se vuelve a declarar. */
internal fun duplicatePayment(source: String): Pair<String, String>? {
    val match = Regex("""^S/\s*([0-9]+(?:[.,][0-9]{1,2})?)\s*·\s*(Por hora|Por día|Por tarea|Por mes)$""").matchEntire(source.trim()) ?: return null
    return (match.groupValues[1] to match.groupValues[2]).takeIf { pe.tuempuje.app.ui.compensationText(it.first, it.second) != null }
}
