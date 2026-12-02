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
    WorkTemplate("Campaña", "Apoyo en campaña", "Apoyar en la preparación y atención durante una campaña, según las tareas que coordinemos", "Comunicación y puntualidad", "Eventos"),
    WorkTemplate("Contenido digital", "Edición de contenido", "Preparar y editar piezas de contenido con los materiales y pautas que proporcionaremos", "Conocimientos básicos de edición", "Diseño y edición"),
    WorkTemplate("Ayudantía", "Asistente para proyecto", "Apoyar al responsable del proyecto con la organización de materiales y las tareas acordadas", "Organización y disposición para aprender", "Ayudantía"),
    WorkTemplate("Apoyo en negocio", "Apoyo en atención", "Apoyar con la atención y organización de productos durante el horario acordado", "Trato cordial y responsabilidad", "Ventas y atención"),
)
