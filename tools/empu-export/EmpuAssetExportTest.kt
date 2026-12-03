package pe.tuempuje.app.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Export-only local tooling. Never included in any application source set. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmpuAssetExportTest {
    @Test fun exportCurrentCharacter() {
        val render = Class.forName("pe.tuempuje.app.ui.components.EmpuKt")
            .declaredMethods.single { it.name == "drawEmpuCharacter" }
        render.isAccessible = true
        val destination = File("../../docs/assets/empu").canonicalFile.apply { mkdirs() }
        val poses = listOf(
            Triple("empu-saluda", EmpuMood.HAPPY, .45f),
            Triple("empu-piensa", EmpuMood.THINKING, -1f),
            Triple("empu-cv", EmpuMood.REVIEWING_CV, -1f),
            Triple("empu-celebra", EmpuMood.CELEBRATING, -1f),
        )
        poses.forEach { (name, mood, wave) ->
            val bitmap = Bitmap.createBitmap(1536, 1536, Bitmap.Config.ARGB_8888)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr,
                Canvas(bitmap.asImageBitmap()), Size(1536f, 1536f)) {
                render.invoke(null, this, mood, EmpuAccessory.NONE, false,
                    0f, 0f, if (mood == EmpuMood.THINKING) 3.6f else 0f,
                    0f, wave, false)
            }
            File(destination, "$name.png").outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            bitmap.recycle()
        }
    }
}
