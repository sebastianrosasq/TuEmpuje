package pe.tuempuje.app.profile

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import pe.tuempuje.app.auth.AccountUiState

/** Las vistas previas y el PDF utilizan los mismos dibujos y datos. */
object ReferenceResumeTemplates {
    val styles = listOf(ResumeStyle.ATS_ACADEMICO, ResumeStyle.CENTRADO, ResumeStyle.AZUL_CLASICO, ResumeStyle.ORGANICO,
        ResumeStyle.AZUL_GEOMETRICO, ResumeStyle.MARINO, ResumeStyle.GRAFITO_PRO, ResumeStyle.CARBON)
    fun supports(style: ResumeStyle) = style in styles || style in setOf(ResumeStyle.EDITORIAL, ResumeStyle.MONOCROMO, ResumeStyle.GRAFITO, ResumeStyle.TURQUESA)

    fun label(style: ResumeStyle) = when (style) {
        ResumeStyle.ATS_ACADEMICO -> "Harvard / ATS"
        ResumeStyle.CENTRADO -> "Clásico centrado"
        ResumeStyle.ORGANICO -> "Morado orgánico"
        ResumeStyle.EDITORIAL -> "Editorial arena"
        ResumeStyle.MONOCROMO -> "Elegante en negro"
        ResumeStyle.GRAFITO -> "Grafito"
        ResumeStyle.TURQUESA -> "Turquesa"
        ResumeStyle.AZUL_CLASICO -> "Azul clásico"
        ResumeStyle.AZUL_GEOMETRICO -> "Azul geométrico"
        ResumeStyle.MARINO -> "Azul marino"
        ResumeStyle.GRAFITO_PRO -> "Grafito profesional"
        ResumeStyle.CARBON -> "Carbón"
        else -> "Profesional"
    }

    private data class Line(val text: String, val size: Float, val bold: Boolean, val color: Int, val gap: Float = 0f, val rule: Boolean = false)
    private val ink = Color.rgb(35, 35, 37)
    private val white = Color.WHITE
    private fun color(hex: String) = Color.parseColor(hex)
    private fun accent(style: ResumeStyle) = when (style) {
        ResumeStyle.ATS_ACADEMICO -> color("#14213D")
        ResumeStyle.ORGANICO -> color("#663365")
        ResumeStyle.TURQUESA -> color("#258BA2")
        ResumeStyle.AZUL_CLASICO, ResumeStyle.MARINO -> color("#11325C")
        ResumeStyle.AZUL_GEOMETRICO -> color("#354FE9")
        else -> ink
    }

    fun photo(resolver: ContentResolver, uri: Uri?): Bitmap? {
        if (uri == null) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > 800 || bounds.outHeight / sample > 800) sample *= 2
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        }.getOrNull()
    }

    private fun lines(profile: AccountUiState, style: ResumeStyle, summary: String, languages: String, references: String): Pair<List<Line>, List<Line>> {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val left = mutableListOf<Line>()
        val right = mutableListOf<Line>()
        val single = style in setOf(ResumeStyle.CENTRADO, ResumeStyle.ATS_ACADEMICO)
        val leftWidth = when (style) { ResumeStyle.CENTRADO, ResumeStyle.ATS_ACADEMICO -> 515f; ResumeStyle.AZUL_CLASICO -> 205f; ResumeStyle.AZUL_GEOMETRICO -> 250f; else -> 164f }
        val rightWidth = when (style) { ResumeStyle.AZUL_CLASICO -> 295f; ResumeStyle.AZUL_GEOMETRICO -> 250f; else -> 330f }
        val darkLeft = style in setOf(ResumeStyle.MONOCROMO, ResumeStyle.AZUL_CLASICO, ResumeStyle.MARINO, ResumeStyle.CARBON)
        val leftText = if (darkLeft) white else ink
        fun paragraph(out: MutableList<Line>, value: String, width: Float, size: Float, bold: Boolean, textColor: Int, gap: Float = 0f, rule: Boolean = false) {
            if (value.isBlank()) return
            p.textSize = size
            p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            var first = true
            value.split('\n').forEach { part ->
                var remaining = part.trim()
                if (remaining.isEmpty()) { out.add(Line("", size, bold, textColor)); return@forEach }
                while (remaining.isNotEmpty()) {
                    var count = p.breakText(remaining, true, width, null).coerceAtLeast(1)
                    if (count < remaining.length) {
                        val space = remaining.lastIndexOf(' ', count - 1)
                        if (space > 0) count = space
                        if (Character.isHighSurrogate(remaining[count - 1])) count--
                        if (count == 0) count = Character.charCount(remaining.codePointAt(0))
                    }
                    out.add(Line(remaining.substring(0, count), size, bold, textColor, if (first) gap else 0f, first && rule))
                    first = false
                    remaining = remaining.substring(count).trimStart()
                }
            }
        }
        fun section(out: MutableList<Line>, title: String, value: String, width: Float, textColor: Int) {
            if (value.isBlank()) return
            val heading = if (darkLeft && out === left) white else if (single) ink else accent(style)
            paragraph(out, title.uppercase(), width, 10f, true, heading, 12f, true)
            paragraph(out, value, width, 9.5f, false, textColor, 5f)
        }
        val contact = listOf(profile.phone, profile.email, profile.district, profile.portfolio).filter { it.isNotBlank() }.joinToString("\n")
        if (single) {
            section(left, "Datos de contacto", contact, leftWidth, ink)
            section(left, "Perfil profesional", summary, leftWidth, ink)
            section(left, "Experiencia laboral y proyectos", profile.experience, leftWidth, ink)
            section(left, "Formación académica", profile.education, leftWidth, ink)
            section(left, "Habilidades", profile.skills, leftWidth, ink)
            section(left, "Idiomas", languages, leftWidth, ink)
            section(left, "Referencias", references, leftWidth, ink)
        } else if (style == ResumeStyle.AZUL_GEOMETRICO) {
            section(left, "Contacto", contact, leftWidth, ink)
            section(left, "Experiencia y proyectos", profile.experience, leftWidth, ink)
            section(left, "Formación académica", profile.education, leftWidth, ink)
            section(right, "Sobre mí", summary, rightWidth, ink)
            section(right, "Habilidades", profile.skills, rightWidth, ink)
            section(right, "Idiomas", languages, rightWidth, ink)
            section(right, "Referencias", references, rightWidth, ink)
        } else if (style == ResumeStyle.MARINO) {
            section(left, "Habilidades", profile.skills, leftWidth, white)
            section(left, "Idiomas", languages, leftWidth, white)
            section(right, "Contacto", contact, rightWidth, ink)
            section(right, "Sobre mí", summary, rightWidth, ink)
            section(right, "Experiencia y proyectos", profile.experience, rightWidth, ink)
            section(right, "Formación académica", profile.education, rightWidth, ink)
            section(right, "Referencias", references, rightWidth, ink)
        } else if (style == ResumeStyle.CARBON) {
            section(left, "Contacto", contact, leftWidth, white)
            section(left, "Educación", profile.education, leftWidth, white)
            section(left, "Referencias", references, leftWidth, white)
            section(right, "Sobre mí", summary, rightWidth, ink)
            section(right, "Experiencia y proyectos", profile.experience, rightWidth, ink)
            section(right, "Habilidades", profile.skills, rightWidth, ink)
            section(right, "Idiomas", languages, rightWidth, ink)
        } else if (style == ResumeStyle.AZUL_CLASICO) {
            section(left, "Contacto", contact, leftWidth, white)
            section(left, "Perfil", summary, leftWidth, white)
            section(left, "Habilidades", profile.skills, leftWidth, white)
            section(left, "Idiomas", languages, leftWidth, white)
            section(right, "Experiencia y proyectos", profile.experience, rightWidth, ink)
            section(right, "Formación académica", profile.education, rightWidth, ink)
            section(right, "Referencias", references, rightWidth, ink)
        } else if (style == ResumeStyle.GRAFITO_PRO) {
            section(left, "Contacto", contact, leftWidth, ink)
            section(left, "Idiomas", languages, leftWidth, ink)
            section(left, "Habilidades", profile.skills, leftWidth, ink)
            section(right, "Resumen profesional", summary, rightWidth, ink)
            section(right, "Experiencia laboral y proyectos", profile.experience, rightWidth, ink)
            section(right, "Formación académica", profile.education, rightWidth, ink)
            section(right, "Referencias", references, rightWidth, ink)
        } else {
            if (style == ResumeStyle.MONOCROMO || style == ResumeStyle.TURQUESA) section(left, "Perfil", summary, leftWidth, leftText)
            section(left, "Contacto", contact, leftWidth, leftText)
            if (style == ResumeStyle.EDITORIAL || style == ResumeStyle.GRAFITO) section(left, "Educación", profile.education, leftWidth, leftText)
            section(left, "Idiomas", languages, leftWidth, leftText)
            section(left, "Habilidades", profile.skills, leftWidth, leftText)
            if (style != ResumeStyle.MONOCROMO && style != ResumeStyle.TURQUESA) section(right, "Sobre mí", summary, rightWidth, ink)
            if (style != ResumeStyle.EDITORIAL && style != ResumeStyle.GRAFITO) section(right, "Formación académica", profile.education, rightWidth, ink)
            section(right, "Experiencia y proyectos", profile.experience, rightWidth, ink)
            section(right, "Referencias", references, rightWidth, ink)
        }
        return left to right
    }

    private fun background(c: Canvas, style: ResumeStyle, first: Boolean, photo: Bitmap?, name: String, target: String) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun rect(color: Int, x: Float, y: Float, w: Float, h: Float) { p.color = color; c.drawRect(x, y, x + w, y + h, p) }
        rect(white, 0f, 0f, 595f, 842f)
        if (style == ResumeStyle.ATS_ACADEMICO) {
            if (first) {
                p.color = accent(style)
                c.drawRect(40f, 28f, 555f, 33f, p)
                p.typeface = Typeface.DEFAULT_BOLD
                p.textSize = 23f
                val safeName = name.ifBlank { "Tu nombre" }
                c.drawText(safeName, 40f, 65f, p)
                p.typeface = Typeface.DEFAULT
                p.textSize = 10f
                c.drawText(target.ifBlank { "Perfil profesional" }, 40f, 84f, p)
            }
            return
        }
        when (style) {
            ResumeStyle.ORGANICO -> {
                rect(color("#E0CEE0"), 0f, 0f, 205f, 842f)
                p.color = color("#663365"); val shape = Path().apply { moveTo(0f,0f); lineTo(135f,0f); cubicTo(90f,80f,235f,75f,205f,200f); cubicTo(185f,280f,85f,270f,0f,320f); close() }; c.drawPath(shape,p)
                p.color = color("#E0CEE0"); c.drawOval(RectF(180f,-100f,640f,70f),p)
                p.color = color("#663365"); c.drawPath(Path().apply { moveTo(470f,842f); cubicTo(480f,800f,560f,820f,595f,785f); lineTo(595f,842f); close() }, p)
                p.color = color("#A77DA5"); p.style = Paint.Style.STROKE; p.strokeWidth = 4f
                c.drawPath(Path().apply { moveTo(42f,842f); cubicTo(8f,775f,105f,800f,78f,842f) }, p)
                c.drawPath(Path().apply { moveTo(595f,120f); cubicTo(550f,130f,580f,195f,595f,200f) }, p)
                p.style = Paint.Style.FILL
            }
            ResumeStyle.EDITORIAL -> rect(color("#DED0BE"), 0f, 80f, 205f, 762f)
            ResumeStyle.MONOCROMO -> { rect(Color.BLACK, 0f, 0f, 205f, 842f); if (first) rect(color("#D9D5D5"), 205f, 38f, 390f, 185f) }
            ResumeStyle.GRAFITO -> { rect(color("#EDE8E4"), 0f, 120f, 205f, 722f); if (first) { rect(color("#303035"), 0f, 0f, 595f, 120f); val triangle=Path().apply { moveTo(0f,120f); lineTo(105f,150f); lineTo(205f,120f); close() }; p.color=color("#303035"); c.drawPath(triangle,p) } }
            ResumeStyle.TURQUESA -> { if (first) rect(color("#258BA2"), 0f, 0f, 595f, 100f); rect(color("#D3E8EC"), 200f, 115f, 2f, 710f) }
            ResumeStyle.AZUL_CLASICO -> rect(color("#12345B"), 0f, 0f, 250f, 842f)
            ResumeStyle.AZUL_GEOMETRICO -> if (first) {
                p.color=color("#354FE9")
                c.drawPath(Path().apply { moveTo(110f,0f); lineTo(485f,0f); lineTo(325f,145f); quadTo(297f,165f,270f,145f); close() },p)
            }
            ResumeStyle.MARINO -> {
                rect(color("#0C1038"), 20f, if(first) 185f else 0f, 185f, if(first) 657f else 842f)
            }
            ResumeStyle.GRAFITO_PRO -> if(first) rect(color("#343434"), 0f, 0f, 595f, 125f)
            ResumeStyle.CARBON -> {
                rect(color("#323232"), 25f, 0f, 180f, 842f)
                p.color=color("#242424"); c.drawRoundRect(25f, if(first) 330f else 80f, 205f, 842f, 80f, 80f, p)
            }
            else -> Unit
        }
        if (!first) return
        val cx = when(style) { ResumeStyle.CENTRADO, ResumeStyle.AZUL_GEOMETRICO -> 297f; ResumeStyle.AZUL_CLASICO -> 125f; ResumeStyle.GRAFITO -> 90f; else -> 102f }
        val cy = when (style) { ResumeStyle.CENTRADO -> 83f; ResumeStyle.GRAFITO, ResumeStyle.TURQUESA, ResumeStyle.GRAFITO_PRO -> 58f; ResumeStyle.AZUL_GEOMETRICO -> 76f; ResumeStyle.MARINO -> 106f; ResumeStyle.CARBON -> 150f; else -> 89f }
        val radius = when (style) { ResumeStyle.GRAFITO, ResumeStyle.GRAFITO_PRO -> 40f; ResumeStyle.TURQUESA -> 43f; ResumeStyle.AZUL_GEOMETRICO -> 53f; ResumeStyle.MARINO -> 75f; ResumeStyle.CARBON -> 50f; else -> 68f }
        p.color = if (style == ResumeStyle.MONOCROMO) color("#D9D5D5") else color("#E9E9E9")
        val clip = Path()
        if (style == ResumeStyle.TURQUESA) { clip.moveTo(cx,cy-radius); clip.lineTo(cx+radius,cy); clip.lineTo(cx,cy+radius); clip.lineTo(cx-radius,cy); clip.close() }
        else if (style == ResumeStyle.MARINO) clip.addRect(cx-radius,cy-radius,cx+radius,cy+radius,Path.Direction.CW)
        else clip.addCircle(cx,cy,radius,Path.Direction.CW)
        c.save(); c.clipPath(clip); c.drawColor(p.color)
        if (photo != null) {
            val size = minOf(photo.width,photo.height); val sx=(photo.width-size)/2; val sy=(photo.height-size)/2
            c.drawBitmap(photo, android.graphics.Rect(sx,sy,sx+size,sy+size), RectF(cx-radius,cy-radius,cx+radius,cy+radius), p)
        } else {
            p.color=color("#B5B5B5"); c.drawCircle(cx,cy-radius*.2f,radius*.24f,p); c.drawOval(RectF(cx-radius*.5f,cy+radius*.1f,cx+radius*.5f,cy+radius*.9f),p)
        }
        c.restore()
        val x = when(style) { ResumeStyle.CENTRADO, ResumeStyle.AZUL_GEOMETRICO -> 297f; ResumeStyle.AZUL_CLASICO -> 275f; ResumeStyle.MARINO, ResumeStyle.CARBON -> 28f; ResumeStyle.GRAFITO_PRO -> 180f; ResumeStyle.GRAFITO, ResumeStyle.TURQUESA -> 220f; else -> 235f }
        val y = when(style) { ResumeStyle.CENTRADO -> 177f; ResumeStyle.AZUL_GEOMETRICO -> 210f; ResumeStyle.MARINO -> 215f; ResumeStyle.CARBON -> 45f; ResumeStyle.GRAFITO_PRO, ResumeStyle.GRAFITO, ResumeStyle.TURQUESA -> 52f; ResumeStyle.MONOCROMO -> 105f; else -> 72f }
        p.color = if (style in setOf(ResumeStyle.GRAFITO, ResumeStyle.TURQUESA, ResumeStyle.GRAFITO_PRO, ResumeStyle.MARINO, ResumeStyle.CARBON)) white else accent(style)
        p.typeface = if (style == ResumeStyle.MONOCROMO) Typeface.create("serif",Typeface.NORMAL) else Typeface.DEFAULT_BOLD
        p.textSize=if(style == ResumeStyle.MARINO || style == ResumeStyle.CARBON) 16f else 26f
        val maxWidth=when(style) { ResumeStyle.CENTRADO, ResumeStyle.AZUL_GEOMETRICO -> 540f; ResumeStyle.MARINO, ResumeStyle.CARBON -> 170f; ResumeStyle.AZUL_CLASICO -> 295f; else -> 350f }
        while (p.measureText(name) > maxWidth && p.textSize > 9f) p.textSize -= 1f
        val centered=style==ResumeStyle.CENTRADO || style==ResumeStyle.AZUL_GEOMETRICO
        val drawX=if(centered) x-p.measureText(name)/2 else x
        c.drawText(name,drawX,y,p)
        p.typeface=Typeface.DEFAULT; p.textSize=10f
        while (p.measureText(target)>maxWidth && p.textSize>7f) p.textSize-=.5f
        c.drawText(target,if(centered) x-p.measureText(target)/2 else x,y+21f,p)
    }

    private fun renderPage(canvas: Canvas, style: ResumeStyle, profile: AccountUiState, target: String, photo: Bitmap?, all: Pair<List<Line>, List<Line>>, first: Boolean, starts: Pair<Int,Int>): Pair<Int,Int> {
        background(canvas,style,first,photo,profile.displayName.ifBlank { "Tu nombre" },target.ifBlank { "Perfil laboral" })
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        fun draw(lines: List<Line>, start: Int, x: Float, initialY: Float, width: Float): Int {
            var index=start; var y=initialY
            while(index<lines.size) {
                val line=lines[index]; val height=line.size*1.5f
                if(y+line.gap+height>815f) break
                y+=line.gap; p.color=line.color; p.textSize=line.size; p.typeface=if(line.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                if (line.rule && style == ResumeStyle.AZUL_CLASICO && x > 250f) {
                    p.color = color("#12345B"); canvas.drawRect(x - 8f, y - line.size, x + width, y + 4f, p); p.color = white
                } else if (line.rule && style == ResumeStyle.GRAFITO_PRO && x < 100f) {
                    p.color = color("#343434")
                    canvas.drawPath(Path().apply { moveTo(x - 8f, y - line.size); lineTo(x + width - 10f, y - line.size); lineTo(x + width, y - 3f); lineTo(x + width - 10f, y + 4f); lineTo(x - 8f, y + 4f); close() }, p)
                    p.color = white
                }
                canvas.drawText(line.text,x,y,p)
                if(line.rule && style != ResumeStyle.ORGANICO && !(style == ResumeStyle.AZUL_CLASICO && x > 250f) && !(style == ResumeStyle.GRAFITO_PRO && x < 100f)) { val end=x+width; val begin=(x+p.measureText(line.text)+8f).coerceAtMost(end); p.strokeWidth=.6f; canvas.drawLine(begin,y-3f,end,y-3f,p) }
                y+=height; index++
            }
            return index
        }
        val single=style in setOf(ResumeStyle.CENTRADO, ResumeStyle.ATS_ACADEMICO)
        val leftY=if(!first) 45f else when(style) { ResumeStyle.ATS_ACADEMICO -> 122f; ResumeStyle.CENTRADO -> 225f; ResumeStyle.AZUL_CLASICO -> 205f; ResumeStyle.AZUL_GEOMETRICO -> 285f; ResumeStyle.MARINO -> 270f; ResumeStyle.GRAFITO_PRO -> 160f; ResumeStyle.CARBON -> 255f; ResumeStyle.GRAFITO -> 170f; ResumeStyle.TURQUESA -> 130f; else -> 180f }
        val rightY=if(!first) 45f else when(style) { ResumeStyle.AZUL_GEOMETRICO -> 285f; ResumeStyle.AZUL_CLASICO -> 160f; ResumeStyle.MARINO, ResumeStyle.CARBON -> 45f; ResumeStyle.GRAFITO_PRO -> 160f; ResumeStyle.MONOCROMO -> 245f; ResumeStyle.GRAFITO, ResumeStyle.TURQUESA -> 142f; else -> 145f }
        val leftX=if(single) 40f else if(style==ResumeStyle.MARINO || style==ResumeStyle.CARBON) 34f else 22f
        val leftWidth=when(style) { ResumeStyle.CENTRADO, ResumeStyle.ATS_ACADEMICO -> 515f; ResumeStyle.AZUL_CLASICO -> 205f; ResumeStyle.AZUL_GEOMETRICO -> 250f; else -> 164f }
        val rightX=when(style) { ResumeStyle.AZUL_CLASICO -> 275f; ResumeStyle.AZUL_GEOMETRICO -> 320f; else -> 235f }
        val rightWidth=when(style) { ResumeStyle.AZUL_CLASICO -> 295f; ResumeStyle.AZUL_GEOMETRICO -> 250f; else -> 330f }
        return draw(all.first,starts.first,leftX,leftY,leftWidth) to draw(all.second,starts.second,rightX,rightY,rightWidth)
    }

    fun preview(profile: AccountUiState, style: ResumeStyle, target: String, summary: String, photo: Bitmap? = null, languages: String = "", references: String = ""): Bitmap {
        val bitmap=Bitmap.createBitmap(595,842,Bitmap.Config.ARGB_8888)
        renderPage(Canvas(bitmap),style,profile,target,photo,lines(profile,style,summary,languages,references),true,0 to 0)
        return bitmap
    }

    fun write(resolver: ContentResolver, destination: Uri, profile: AccountUiState, style: ResumeStyle, target: String, summary: String, photoUri: Uri?, languages: String, references: String) {
        val doc=PdfDocument(); val photo=photo(resolver,photoUri); val all=lines(profile,style,summary,languages,references)
        try {
            var positions=0 to 0; var pageNumber=0
            do {
                val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,++pageNumber).create())
                positions=renderPage(page.canvas,style,profile,target,photo,all,pageNumber==1,positions)
                doc.finishPage(page)
            } while(positions.first<all.first.size || positions.second<all.second.size)
            (resolver.openOutputStream(destination,"w") ?: error("No se pudo abrir el archivo")).use { doc.writeTo(it) }
        } finally { doc.close(); photo?.recycle() }
    }
}
