# Master Martini - Aplicacion Movil (DSY1105)

## 1. Nombre del proyecto
**Master Martini** (Aplicacion Android desarrollada en Kotlin y Jetpack Compose para la Evaluacion Parcial 4 de *Desarrollo de Aplicaciones Moviles* - DSY1105).

## 2. Integrantes
* [Nombre y Apellido Integrante 1]
* [Nombre y Apellido Integrante 2]

## 3. Funcionalidades
* Autenticacion y gestion de sesion de usuario con control de acceso por rol.
* Exploracion de talleres, catalogo y contenido audiovisual/multimedia.
* Envio de fotografias de talleres desde la aplicacion movil hacia almacenamiento y backend.
* Flujo de moderacion de fotografias para administradores (PENDING, APPROVED, REJECTED).
* Consumo de API externa integrada en la interfaz mediante Retrofit sin interferir con los microservicios.
* Pruebas unitarias en logica de aplicacion (ViewModel, repositorios y utilidades).

## 4. Endpoints utilizados
* **Microservicios propios (Spring Boot):**
  * `POST /api/...` - Autenticacion / sesion de usuario.
  * `GET /api/...` y `POST /api/...` - Consulta y gestion de talleres / envios de fotografias.
  * `GET /api/moderation/pending` - Listado de fotografias pendientes para moderacion.
  * `PATCH / POST /api/moderation/{id}/approve` y `.../reject` - Aprobacion o rechazo de fotografias.
* **API externa:**
  * `[URL base y endpoint de la API externa consumida via Retrofit]` - `[Que muestra en la app]`.

## 5. Pasos para ejecutar
1. Clonar el repositorio:
   `git clone https://github.com/dbueno-alt/app_MasterMartini-_db.git`
2. Verificar que los microservicios en Spring Boot y su base de datos esten activos.
3. Abrir el proyecto en **Android Studio**, sincronizar Gradle y ejecutar en emulador o dispositivo fisico.
4. Ejecutar pruebas unitarias con `./gradlew test`.

## 6. Captura del APK firmado y `.jks`
APK de release firmado con `mastermartini.jks` y configurado en `app/build.gradle.kts`.

![APK firmado y archivo .jks](docs/signed-apk.png)
