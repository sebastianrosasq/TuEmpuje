# Skills del proyecto

Instaladas el 30 de noviembre de 2026 desde sus repositorios oficiales y revisadas antes de usarlas.

| Skill | Origen | Commit | Licencia | Uso en TuEmpuje |
|---|---|---|---|---|
| `emil-design-eng` | github.com/emilkowalski/skill | `cdc447a` | MIT | Animación y pulido: Empu y microinteracciones |
| `impeccable` | github.com/pbakaus/impeccable | `e133001` | Apache 2.0 | Auditar y pulir pantallas; incluye guía para Android |
| `design-everyday-things` | github.com/wondelai/skills | `436074a` | MIT | Claridad: señales, retroalimentación y prevención de errores |

Notas de seguridad:
- `emil-design-eng` y `design-everyday-things` son solo texto.
- `impeccable` incluye scripts de su modo «live» para navegador web, que solo se conectan a `localhost`. No se usan en esta app Android. Sus ganchos (`npx impeccable ...`) no se instalan salvo que se pidan.
- `ui-ux-pro-max` (github.com/nextlevelbuilder/ui-ux-pro-max-skill, commit `8dcc92c`, MIT): paletas, fuentes, reglas UX y guía de Jetpack Compose. Sus scripts de Python (`scripts/search.py`) solo leen sus CSV locales, sin red ni comandos del sistema. Ejecutarlos requiere tu permiso.
- Para actualizar, volver a clonar el repositorio oficial y revisar el diff antes de reemplazar.
