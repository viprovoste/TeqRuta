# TeqRuta – Control y Auditoría de Traslados en Terreno (TEQMED SpA)

**Asignatura:** Desarrollo de Aplicaciones Móviles (`DSY1105`)  
**Evaluación:** Evaluación Parcial 4 – Encargo (Integración Backend API REST, Pruebas Unitarias y APK Firmada)  
**Institución:** Duoc UC – Escuela de Informática y Telecomunicaciones (Sede Concepción)  
**Integrantes:**
* Vicente Provoste
* Agustín Vásquez

---

## 1. Descripción del Proyecto

**TeqRuta** es una aplicación móvil nativa para **Android** desarrollada en **Kotlin y Jetpack Compose** bajo arquitectura **MVVM + Repositorio**, conectada en tiempo real a un microservicio propio en **Spring Boot (Java 21 + JPA + H2)** y con respaldo **Offline-First** en **Jetpack DataStore**.

Funcionalidades principales para **TEQMED SpA**:
* Registro de inicio y término de visitas en terreno con **Cámara Fotográfica** y **Geolocalización GPS** (2 recursos nativos).
* Cálculo centralizado y polimórfico diferenciando **Vehículo de Empresa** (combustible + peajes) y **Vehículo Particular** (combustible + reembolso por desgaste + peajes).
* Detección automática de desviaciones cuando el kilometraje supera en más de un **15%** la distancia oficial del tramo, exigiendo justificación obligatoria.
* Comunicación en tiempo real mediante **emulador (`10.0.2.2:8080`)** o túnel **`ngrok`** para pruebas desde dispositivos físicos, más sincronización automática al recuperar señal.
* Consumo de API externa pública (**`mindicador.cl`**) vía **Retrofit** para consultar Dólar Observado y UF vigentes como referencia del precio por litro de combustible.

---

## 2. Autenticación, Autorización por Usuario y API Firmada

Cada usuario se autentica con contraseña encriptada en **BCrypt** y recibe un **token firmado con HMAC-SHA256** (`Bearer` + firma de petición `X-TeqRuta-Signature`). Tanto la app como el backend validan los permisos de cada rol y el aislamiento de datos por usuario:

| Rol en el Sistema | Correo de Prueba | Contraseña | Autorización |
| :--- | :--- | :--- | :--- |
| **Técnico de Servicio** | `juan.perez@teqmed.cl` / `diego.munoz@teqmed.cl` | `123456` | Registra y cierra únicamente sus propios traslados; no puede ver ni alterar traslados de otros técnicos. |
| **Jefe de Servicio / Finanzas** | `jefe@teqmed.cl` | `123456` | Supervisa evidencias, filtra costos por cliente y vehículo, y aprueba o rechaza traslados cerrados. |
| **Administrador del Sistema** | `admin@teqmed.cl` | `123456` | CRUD completo de vehículos y destinos (clínicas), consulta referencia en `mindicador.cl` y actualiza tarifas. |

---

## 3. Endpoints Utilizados

### 3.1 Microservicio Propio (Spring Boot – Puerto `8080`)
* `GET /api/health` — Estado del servidor para verificar conexión desde la app o ngrok.
* `POST /api/auth/login` | `POST /api/auth/registro` — Autenticación BCrypt y emisión de token firmado HS256.
* `GET /api/usuarios` | `GET /api/usuarios/me` — Consulta autenticada de usuarios según rol.
* `GET / POST / PUT / DELETE /api/vehiculos` — CRUD completo de flota de vehículos (`ADMIN`).
* `GET / POST / PUT / DELETE /api/destinos` — CRUD completo de clínicas y hospitales (`ADMIN`).
* `GET / PUT /api/tarifas` — Consulta y actualización centralizada de tarifas de combustible (`ADMIN`).
* `GET /api/traslados` — Listado filtrado por autorización (cada técnico solo recibe sus propios viajes).
* `POST /api/traslados/iniciar` — Apertura de traslado validando disponibilidad y odómetro del vehículo.
* `PUT /api/traslados/{id}/finalizar` — Cierre auditable con cálculo de costos y control de desvío (>15%).
* `PUT /api/traslados/{id}/auditar` — Aprobación o rechazo con comentario obligatorio (`JEFE_SERVICIO`).
* `POST /api/traslados/sincronizar` — Sincronización de traslados registrados en modo Offline.

### 3.2 API Externa Pública (vía Retrofit)
* `GET https://mindicador.cl/api` — Consulta Dólar Observado y UF del Banco Central de Chile para calcular el valor referencial del litro en el panel del Administrador sin interferir con la BD propia.

---

## 4. Pasos para Ejecutar (Backend + Ngrok + App Móvil)

1. **Iniciar el Backend Spring Boot:**
   ```bash
   cd backend
   mvn spring-boot:run
   ```
   *(Corre en `http://localhost:8080` y consola H2 en `http://localhost:8080/h2-console` con URL `jdbc:h2:file:./data/teqruta_db`).*

2. **Conectar por Ngrok (para usar desde celulares físicos):**
   ```bash
   ngrok http 8080
   ```
   Copiar la URL HTTPS entregada por ngrok (ej. `https://xxxx.ngrok-free.app`), abrir la app TeqRuta -> tocar **"Cambiar URL"** en el Login (o en la tuerca de configuración) -> pegar el enlace y presionar **"Guardar y Verificar Conexión"**. *(En el emulador de Android Studio funciona directo con `http://10.0.2.2:8080/`).*

3. **Ejecutar App en Android Studio:** Abrir la carpeta raíz `TeqRuta`, esperar Gradle Sync y presionar **Run 'app'**.

---

## 5. Pruebas Unitarias y APK Firmada (`.jks`)

* **Pruebas Unitarias (`ValidadorYCalculoTest`, `TeqRutaRepositoryTest`, `TeqRutaViewModelTest`):**
  Implementadas con **Kotest**, **JUnit 5**, **MockK** y **Coroutines Test** en `app/src/test/java/com/teqmed/teqruta/` (`./gradlew testDebugUnitTest`), además de `TeqRutaBackendTests` en Spring Boot (`mvn test`).
* **APK Firmada y Llave `.jks`:**
  * Archivo Keystore: `app/keystore/teqruta-release.jks` (`keyAlias = "teqruta_key"`).
  * Configurado en `signingConfigs` dentro de `app/build.gradle.kts` (`./gradlew assembleRelease` o *Build -> Generate Signed APK*).
