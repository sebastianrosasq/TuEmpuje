# Reglas R8 de TuEmpuje.
# Las librerías (Firebase, Room, Retrofit, WorkManager, Compose, Credentials) ya traen sus
# propias reglas de consumidor; aquí solo se conserva lo que la app usa por reflexión.

# DTO de la API REST de oportunidades: Gson los lee y escribe por reflexión usando el nombre
# de cada campo, así que R8 no debe renombrarlos ni eliminarlos.
-keep class pe.tuempuje.app.data.OpportunityRequest { *; }
-keep class pe.tuempuje.app.data.RemoteOpportunity { *; }

# Conserva números de línea para que los errores reportados sigan siendo legibles.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# PDFBox detecta JP2Decoder solo al procesar imágenes JPEG 2000 incrustadas.
# La app no incluye ese códec; evita que R8 bloquee el paquete por la referencia opcional.
-dontwarn com.gemalto.jp2.JP2Decoder
