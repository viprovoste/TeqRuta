# TeqRuta – Control y Auditoría de Traslados en Terreno (TEQMED SpA)

**Asignatura:** Desarrollo de Aplicaciones Móviles (`DSY1105`)  
**Institución:** Duoc UC – Escuela de Informática y Telecomunicaciones (Sede Concepción)  
**Integrantes:**
* Vicente Provoste (`@viprovoste` / `@Mr-Mangozx`)
* Agustín Vásquez (`@NoPueo1`)

---

## Entregables Examen Transversal (Hito 3 – EFT)

* **Presentación Oficial en PDF (en este repositorio):** [`docs/Presentacion_ET_TeqRuta.pdf`](docs/Presentacion_ET_TeqRuta.pdf)
* **Presentación Editable PPTX (plantilla oficial Duoc UC):** [`docs/Presentacion_ET_TeqRuta.pptx`](docs/Presentacion_ET_TeqRuta.pptx)
* **Video Demostrativo de la Aplicación (Google Drive):** [Ver carpeta de Video Demostrativo en Google Drive](https://drive.google.com/drive/folders/1ienmAULa99RCQMl-skBzA0Fip-7IPXCJ)
* **Llave de Firma Digital (`.jks`):** [`app/keystore/teqruta-release.jks`](app/keystore/teqruta-release.jks) (configurada en `signingConfigs` de [`app/build.gradle.kts`](app/build.gradle.kts))

---

## 1. Descripción del Proyecto

**TeqRuta** es una aplicación móvil nativa para **Android** desarrollada en **Kotlin y Jetpack Compose** bajo arquitectura **MVVM + Repositorio**, integrada en tiempo real con un backend propio en **Spring Boot (Java 21 + JPA + H2)** y soporte **Offline-First** con **Jetpack DataStore**.

El sistema resuelve el registro y auditoría de gastos de movilización en terreno para **TEQMED SpA** (servicio técnico de equipamiento médico en Concepción, Talcahuano, Chillán, Los Ángeles y Temuco):
* Registro de apertura y cierre de traslados con **Cámara Fotográfica** y **Geolocalización GPS** (2 recursos nativos).
* Cálculo centralizado y polimórfico (POO) diferenciando **Flota Empresa** (combustible + peajes) y **Vehículo Particular** (combustible + reembolso por desgaste por km + peajes).
* Detección automática de desviaciones cuando los kilómetros declarados superan en más de un **15%** la distancia oficial del tramo, exigiendo justificación obligatoria.
* Operación autónoma sin señal en terreno y sincronización contra el servidor vía emulador (`10.0.2.2:8080`), red local o túnel **ngrok**.
* Consumo de API externa pública (**`mindicador.cl`**) vía **Retrofit** para consultar Dólar Observado y UF vigentes como referencia del precio por litro de combustible.

---

## 2. Perfiles de Usuario y Autorización por Rol (4 Roles)

Cada cuenta se autentica mediante contraseña encriptada con **BCrypt** y recibe un **token firmado con HMAC-SHA256** (`Bearer` + cabecera de firma `X-TeqRuta-Signature`). Tanto la app como el backend validan los permisos de cada rol y el aislamiento de datos por usuario:

| Rol | Correo de Prueba | Contraseña | Permisos en el Sistema |
| :--- | :--- | :--- | :--- |
| **Técnico de Servicio** | `juan.perez@teqmed.cl` / `diego.munoz@teqmed.cl` | `123456` | Inicia y finaliza únicamente sus propios traslados, captura foto y GPS, consulta su historial personal. |
| **Jefe de Servicio Técnico** | `jefe@teqmed.cl` | `123456` | Supervisa evidencias y desvíos (>15%), aprueba o rechaza traslados cerrados con comentario obligatorio. |
| **Gerencia y Finanzas** | `gerencia@teqmed.cl` | `123456` | Consulta consolidada (solo lectura) de costos imputables vs. rechazados filtrando por cliente, técnico y vehículo. |
| **Administrador del Sistema** | `admin@teqmed.cl` | `123456` | CRUD completo de vehículos y destinos (clínicas), consulta referencia pública en `mindicador.cl` y actualiza tarifas. |

Incluye además **registro de usuarios**, **recuperación de contraseña** desde la pantalla de ingreso y **modificación de perfil / cambio de clave** desde el menú de configuración.

---

## 3. Estructura del Repositorio

* `app/` — Aplicación móvil Android (Kotlin + Jetpack Compose + Retrofit + DataStore):
  * `model/`: Entidades de dominio, jerarquía POO (`CalculadoraCostoMovilizacion`, `CalculadoraFlotaEmpresa`, `CalculadoraVehiculoParticular`), `ValidadorTeqRuta` y estados `UiState`.
  * `data/remote/`: `TeqRutaApiService`, `IndicadoresApiService`, `FirmaApiInterceptor` (firma HMAC-SHA256 + soporte `ngrok`) y `ProveedorRetrofit`.
  * `data/`: `TeqRutaDataStore` (`AlmacenamientoLocal` Offline-First).
  * `repository/`: `TeqRutaRepository` (coordinación remota Spring Boot, API externa y respaldo local).
  * `viewmodel/`: `TeqRutaViewModel` (gestión reactiva con `StateFlow`).
  * `ui/` y `navigation/`: Pantallas Compose con validación visual por campo y guardias de navegación por rol.
  * `app/keystore/teqruta-release.jks`: Llave de firma digital configurada en `app/build.gradle.kts`.
  * `app/src/test/`: Pruebas unitarias con **Kotest**, **JUnit 5**, **MockK** y **Coroutines Test**.
* `backend/` — Microservicio API REST en **Spring Boot 3.4** (Java 21 + Maven + H2 persistente en `./data/teqruta_db`):
  * `controller/`, `service/`, `repository/`, `model/`, `security/` (`TokenService`, `AuthInterceptor`).
* `docs/` — Presentación del Examen Transversal en formato PDF (`Presentacion_ET_TeqRuta.pdf`) y PowerPoint editable (`Presentacion_ET_TeqRuta.pptx`).

---

## 4. Endpoints Utilizados

### 4.1 Microservicio Propio (Spring Boot – Puerto `8080`)
* `GET /api/health` — Estado del servidor para verificar conexión desde la app o ngrok.
* `POST /api/auth/login` — Autenticación de usuario y emisión de token firmado HS256.
* `POST /api/auth/registro` — Registro de nueva cuenta con hash BCrypt.
* `POST /api/auth/recuperar-clave` — Restablecimiento validado de contraseña.
* `GET /api/usuarios` | `GET /api/usuarios/me` | `PUT /api/usuarios/perfil` — Gestión de cuentas y edición de perfil.
* `GET / POST / PUT / DELETE /api/vehiculos` — CRUD de flota de vehículos y carga en tiempo real de ComboBox de patentes.
* `GET / POST / PUT / DELETE /api/destinos` — CRUD de catastro de clínicas/hospitales y carga en tiempo real de ComboBox de destinos.
* `GET /api/destinos/ciudades` — Catálogo dinámico de ciudades operativas para poblar selectores desde la API.
* `GET / PUT /api/tarifas` — Consulta y actualización centralizada de tarifas de combustible y desgaste.
* `GET /api/traslados` — Listado filtrado según rol (el técnico solo recibe sus propios traslados).
* `POST /api/traslados/iniciar` — Apertura de traslado validando disponibilidad y odómetro del vehículo.
* `PUT /api/traslados/{id}/finalizar` — Cierre auditable con cálculo de costos y control de desvío (>15%).
* `PUT /api/traslados/{id}/auditar` — Aprobación o rechazo de traslado cerrado (exclusivo `JEFE_SERVICIO`).
* `POST /api/traslados/sincronizar` — Sincronización de traslados registrados en modo Offline.
* `GET /api/reportes/resumen` — Indicadores consolidados para `FINANZAS` y `JEFE_SERVICIO`.

### 4.2 API Externa Pública (vía Retrofit)
* `GET https://mindicador.cl/api` — Obtiene el valor actual del Dólar Observado y la UF (Banco Central de Chile) para calcular en el panel del Administrador el valor referencial del litro de combustible sin interferir con la base de datos propia.

---

## 5. Pasos para Ejecutar el Proyecto (Emulador o Celular con Ngrok)

### Paso 1: Levantar el Backend Spring Boot
Desde la carpeta `backend/` ejecutar:
```bash
cd backend
mvn spring-boot:run
```
* El servidor quedará escuchando en `http://localhost:8080`.
* Consola H2 disponible en `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/teqruta_db`, usuario: `sa`, sin clave).

### Paso 2: Exponer con Ngrok (para usar en celular físico o distintos equipos)
En otra terminal, con el backend corriendo en el puerto `8080`, ejecutar:
```bash
ngrok http 8080
```
1. Copiar la dirección HTTPS que entrega ngrok (ejemplo: `https://xxxx-xx-xx.ngrok-free.app`).
2. Abrir la app **TeqRuta** -> en la pantalla de Login tocar **"Cambiar URL"** (o desde adentro en el botón de configuración) -> pegar el enlace de ngrok y presionar **"Guardar y Verificar Conexión"**.
*(Si pruebas en el Emulador de Android Studio en el mismo PC, la URL por defecto `http://10.0.2.2:8080/` funciona directo sin necesidad de ngrok).*

### Paso 3: Ejecutar la App en Android Studio
1. Abrir la carpeta raíz `TeqRuta` en **Android Studio**.
2. Esperar que termine `Sync Project with Gradle Files`.
3. Ejecutar **Run 'app'** en un dispositivo o emulador con **Android 8.0 (API 26)** o superior.

---

## 6. Ejecución de Pruebas Unitarias

* **Pruebas de la App Móvil (`ValidadorYCalculoTest`, `TeqRutaRepositoryTest`, `TeqRutaViewModelTest`):**
  En Android Studio hacer clic derecho sobre `app/src/test/java/com/teqmed/teqruta` -> **Run 'Tests in com.teqmed.teqruta'**, o por terminal:
  ```bash
  ./gradlew testDebugUnitTest
  ```
* **Pruebas del Backend Spring Boot (`TeqRutaBackendTests`):**
  ```bash
  cd backend
  mvn test
  ```

---

## 7. APK Firmada y Archivo Keystore (`.jks`)

* **Ubicación de la llave `.jks`:** `app/keystore/teqruta-release.jks`
* **Configuración Gradle:** Definida en `signingConfigs` dentro de `app/build.gradle.kts` (`keyAlias = "teqruta_key"`).
* **Generar APK Firmado:** En Android Studio ir a **Build -> Generate Signed App Bundle or APK -> APK**, seleccionar `app/keystore/teqruta-release.jks` (o ejecutar `./gradlew assembleRelease`). El instalador firmado se genera en `app/build/outputs/apk/release/app-release.apk`.

---

## 8. Evidencia de Trabajo Colaborativo

El desarrollo del proyecto se estructuró mediante control de versiones en Git y ramas por funcionalidad (`feature/backend-springboot`, `feature/integracion-api-retro`, `feature/pruebas-unitarias-apk`, `feature/examen-transversal`, integradas en `main`):
* **Vicente Provoste (`@viprovoste` / `@Mr-Mangozx`):** Diseño de interfaz en Jetpack Compose (Material 3), navegación entre pantallas, integración de recursos nativos en Android (Cámara con `FileProvider` y Geolocalización GPS) y grabación del video demostrativo.
* **Agustín Vásquez (`@NoPueo1`):** Desarrollo del microservicio REST en Spring Boot + H2 (autenticación BCrypt, JWT HS256, firma HMAC y autorización por rol), integración end-to-end con Retrofit/ngrok + API `mindicador.cl`, jerarquía POO de cálculo de costos y suite de pruebas unitarias (Kotest, MockK y JUnit 5).

