package pe.tuempuje.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import java.text.DateFormat
import java.util.Date

/** Versión vigente de términos y tratamiento de datos. Cambiarla vuelve a pedir la aceptación. */
const val TERMS_VERSION = "2026-11-29"

data class ConsentRecord(val version: String, val acceptedAtMillis: Long)

/** Hace falta pedir la aceptación si nunca se aceptó o se aceptó una versión anterior. */
fun needsConsent(record: ConsentRecord?, current: String = TERMS_VERSION): Boolean = record?.version != current

/** Registro local por cuenta: qué versión se aceptó y cuándo (Fase 9, consentimiento auditable). */
class ConsentStore(context: Context) {
    private val storage = context.applicationContext.getSharedPreferences("consentimientos", Context.MODE_PRIVATE)

    fun load(uid: String): ConsentRecord? {
        val version = storage.getString("version_$uid", null) ?: return null
        return ConsentRecord(version, storage.getLong("fecha_$uid", 0L))
    }

    fun accept(uid: String, version: String = TERMS_VERSION, now: Long = System.currentTimeMillis()): ConsentRecord {
        storage.edit().putString("version_$uid", version).putLong("fecha_$uid", now).apply()
        return ConsentRecord(version, now)
    }

    fun clear(uid: String) { storage.edit().remove("version_$uid").remove("fecha_$uid").apply() }
}

/**
 * Pide aceptar la versión vigente al iniciar sesión. No se puede cerrar sin decidir: aceptar o
 * salir de la cuenta. Permite leer los términos completos antes de aceptar.
 */
@Composable
fun ConsentGate(uid: String?, onDecline: () -> Unit) {
    if (uid == null) return
    val context = LocalContext.current
    val store = remember(context) { ConsentStore(context) }
    var revision by remember(uid) { mutableIntStateOf(0) }
    val record = remember(uid, revision) { store.load(uid) }
    var reading by rememberSaveable(uid) { mutableStateOf(false) }
    if (!needsConsent(record)) return
    if (reading) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { TermsScreen { reading = false } }
        return
    }
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(if (record == null) "Antes de continuar" else "Actualizamos los términos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Para usar TuEmpuje necesitas aceptar los términos y el tratamiento de datos, versión $TERMS_VERSION.")
                Text("Resumen: tus datos de cuenta, postulaciones y CV se usan solo para las funciones que pides; el CV solo lo ve quien recibe tu postulación; puedes pedir la eliminación de tu cuenta desde tu perfil.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                record?.let {
                    Text("Aceptaste la versión ${it.version} el ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it.acceptedAtMillis))}.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { reading = true }) { Text("Leer términos completos") }
            }
        },
        confirmButton = { TextButton(onClick = { store.accept(uid); revision++ }) { Text("Acepto") } },
        dismissButton = { TextButton(onClick = onDecline) { Text("Salir de mi cuenta") } },
    )
}
