package pe.tuempuje.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

const val PACKAGE = "pe.tuempuje.app"
private val tabs = listOf("Actividad", "Mensajes", "Perfil", "Explorar")

/**
 * Recorrido crítico: abrir la app y pasar por las pestañas principales. Si la sesión no está
 * iniciada o el sistema bloquea los toques, se mide solo el arranque sin fallar.
 */
fun MacrobenchmarkScope.visitMainTabs() {
    device.wait(Until.hasObject(By.text("Explorar")), 5_000)
    tabs.forEach { label ->
        val tab = device.findObject(By.text(label)) ?: return
        runCatching { tab.click() }.onFailure { return }
        device.waitForIdle(1_000)
    }
}
