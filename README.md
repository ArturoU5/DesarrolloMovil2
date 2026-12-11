# RefreshPro Clean – App Android (Kotlin · MVVM · Room/SQLite · REST · Firebase)

Aplicación nativa Android para una **lavandería a domicilio**. Permite registrar y gestionar pedidos,
adjuntar una foto de evidencia, ubicar los puntos de recojo en Google Maps y **trabajar sin internet**:
los datos se guardan en SQLite y se sincronizan con Firebase cuando vuelve la conexión.

Curso: Desarrollo de Aplicaciones Móviles 2 – IDAT (Evaluación final)

## Integrantes
| Integrante | Aporte |
|---|---|
| Guillermo Arturo Ugaz Montesinos | Desarrollador Android (Kotlin) |
| Omar Alexander Córdova Pintado | Desarrollador Android (Kotlin) |
| Angello Andre Ramírez Del Aguila | Desarrollador Android (Kotlin) |
| Josmel Montoya Paiva | Desarrollador Android (Kotlin) |

## Funcionalidades
- **Autenticación** con Firebase Authentication (registro, inicio y cierre de sesión). Acceso restringido: sin sesión, toda pantalla redirige al Login.
- **CRUD de pedidos**: crear, consultar (lista, búsqueda, filtros e historial), editar y eliminar; observaciones del administrador.
- **Evidencia fotográfica**: tomar foto o elegir de la galería; se comprime, se guarda local y se sube a Firebase Storage.
- **Persistencia local** con SQLite: la información se recupera al reiniciar y la app funciona **offline**.
- **Consumo REST** (Retrofit): catálogo de servicios, con estados de carga, error, reintento y caché offline.
- **Sincronización automática** SQLite ⇄ Firestore al volver la conexión, sin duplicados, con indicador online/offline.
- **Roles**: administrador (ve todo, cambia estados, panel de estadísticas) y cliente (solo lo suyo).
- **Nosotros**: quiénes somos, horario y equipo de desarrollo (RecyclerView).
- **Contáctanos**: datos del local, mapa de ubicación, llamada, WhatsApp y formulario de consulta por correo.
- **Google Maps** con marcadores por estado, permisos de ubicación y ubicación actual o simulada.
- **Material Design 3**: Navigation Drawer, Toolbar, CardView, FAB, Chips, validaciones, loaders, alertas y mensajes.

## Arquitectura MVVM
```
View (Activity/Fragment + XML)  ──observa StateFlow──▶  ViewModel  ──usa──▶  Repository (interfaz)
                                                                              │
                                                  ┌───────────────────────────┴──────────────┐
                                             Local (SQLite)                         Remoto (REST · Firebase)
```
```
com.refreshpro.lavanderia
├── di/            AppContainer (inyección manual) y ViewModelFactory
├── domain/        model (Pedido, Servicio, Usuario…) y repository (interfaces)
├── data/
│   ├── local/     AppDatabase (SQLiteOpenHelper), PedidoLocalDataSource, ServicioLocalDataSource
│   ├── remote/    api (Retrofit) y firebase (Firestore, Storage)
│   ├── repository/ implementaciones: Auth, Pedido, Servicio
│   └── sync/      SyncManager, NetworkMonitor, SyncEstado
├── ui/            splash, login, home, pedidos, detalle, servicios, contacto, admin, mapa (+ ViewModels)
└── utils/         Validaciones, Errores, ImagenHelper, UbicacionHelper…
```
- La **View** no conoce los datos: solo observa el estado del ViewModel.
- El **ViewModel** no conoce Android UI: usa las interfaces del Repository.
- El **Repository** decide la fuente (SQLite primero, nube después). Se depende de **interfaces** (principio de inversión de dependencias) y cada clase tiene una sola responsabilidad.

## Modelo de datos
**Usuario** (Firestore `usuarios/{uid}`): `nombre`, `correo`, `rol`. Se guarda al registrarse (y se actualiza al iniciar sesión).

**Pedido** (SQLite tabla `pedidos` y Firestore colección `pedidos`, mismo `id`):
`id (UUID)`, `clienteNombre`, `telefono`, `servicio`, `fechaRecojo`, `cantidadPrendas`, `estadoPedido (PENDIENTE|CONFIRMADO|FINALIZADO)`, `puntoRecojo`, `latitud`, `longitud`, `clienteCorreo`, `ownerUid`, `observaciones`, `fotoLocal`, `fotoUrl`, `sincronizado`, `eliminado`, `actualizadoEn`.

**Servicio** (REST + caché SQLite `servicios`): `id`, `nombre`, `descripcion`, `precio`, `unidad`.

## Sincronización (offline/online)
1. Cada cambio se guarda **primero en SQLite** con `sincronizado = false` (funciona sin internet).
2. `NetworkMonitor` detecta la conexión. Al haber internet (o al guardar un cambio con internet) el `SyncManager`:
   - **Sube** los pendientes: altas/ediciones con `set()` sobre el documento `pedidos/{uuid}` (idempotente → **sin duplicados**), borrados y fotos a Storage.
   - **Baja** los cambios de Firestore: gana el más reciente (`actualizadoEn`); no pisa cambios locales pendientes; elimina localmente lo borrado en la nube.
3. Cada ítem de la lista muestra *Sincronizado* o *Pendiente de sincronizar*, y una barra superior indica *Sin conexión*, *Sincronizando* o el error.

## Requisitos y dependencias
- Android Studio (versión reciente con AGP 9), JDK 17, Android SDK 36.
- Emulador con **Google Play / Google APIs** o dispositivo físico.
- Dependencias (en `app/build.gradle.kts`): AndroidX + Material 1.12, Lifecycle/ViewModel 2.8.7, Coroutines 1.9.0, Retrofit 2.11 + Gson, Glide 4.16, Firebase BoM 35.1.0 (Auth, Firestore, Storage), Play Services Maps y Location.
- Plugin **google-services 4.5.0**.

## Configuración del entorno
### 1. Variables de entorno (`local.properties`, no se sube a GitHub)
```
MAPS_API_KEY=tu_clave_de_google_maps
# Opcional: otra URL base del servicio REST (debe terminar en "/")
# API_BASE_URL=https://raw.githubusercontent.com/ArturoU5/DesarrolloMovil2/main/api/
```

### 2. Servicio REST
El catálogo se consume con `GET {API_BASE_URL}servicios.json`. Por defecto apunta al archivo `api/servicios.json` de este repositorio (publicado con GitHub *raw*), por lo que el repositorio debe ser público y tener esa carpeta subida. Se puede usar cualquier otra API que devuelva el mismo JSON.

### 3. Firebase
1. En https://console.firebase.google.com crear un proyecto.
2. **Authentication → Método de acceso → Correo electrónico/contraseña → Habilitar.**
3. **Firestore Database → Crear base de datos** y pegar las reglas de `firestore.rules` (pestaña *Reglas*).
4. **Storage → Comenzar** y pegar las reglas de `storage.rules`.
   > Firebase exige el plan **Blaze** (pago por uso, con cuota gratuita) para usar Cloud Storage. Sin Blaze la app sigue funcionando: la foto se guarda en el dispositivo y queda pendiente de subir (se muestra el error en la barra de sincronización).
5. **Agregar app Android** con el nombre de paquete `com.refreshpro.lavanderia`, descargar **`google-services.json`** y colocarlo en la carpeta `app/`.
6. En `build.gradle.kts` **de la raíz** agregar, dentro de `plugins { }`:
   ```kotlin
   id("com.google.gms.google-services") version "4.5.0" apply false
   ```
7. **Crear la cuenta de administrador** (una sola vez) en *Authentication → Usuarios → Agregar usuario* con el correo `admin@refreshpro.com` (definido en `utils/Constantes.kt`). Hacerlo antes de que otra persona se registre con ese correo.

> Las reglas de seguridad impiden que un cliente lea pedidos ajenos o cambie el estado de un pedido, y limitan las fotos a imágenes de menos de 5 MB.

### 4. Google Maps
Crear una API Key (Maps SDK for Android) en Google Cloud Console y ponerla en `local.properties`. Si falta, la pantalla del mapa muestra un aviso.

## Logo
El logo circular está en `res/drawable/logo_app.xml` y se usa en Splash, Login, Registro y menú. Para usar el logo propio: borrar ese archivo y agregar `logo_app.png` en `res/drawable` (mismo nombre).

## Pasos para ejecutar
1. Abrir el proyecto en Android Studio y hacer **File → Sync Project with Gradle Files**.
2. Elegir un emulador (o un teléfono con depuración USB) y pulsar **Run ▶**.
3. Ver el ciclo de vida en Logcat filtrando por `CicloVida`, y la sincronización con `SyncManager`.

## Pasos para generar el APK
- **Rápido:** *Build → Build Bundle(s) / APK(s) → Build APK(s)*. Resultado: `app/build/outputs/apk/debug/app-debug.apk`.
- **Release:** *Build → Generate Signed App Bundle / APK → APK*, o por terminal: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk` (firmado con la clave debug, instalable en cualquier teléfono para el curso).
- Instalar en el teléfono: copiar el `.apk`, abrirlo y permitir “instalar apps desconocidas”, o `adb install app-debug.apk`.

## Flujo de prueba
1. **Registro/Login:** crear una cuenta de cliente → entra al menú lateral. Cerrar sesión y volver a entrar.
2. **Crear pedido:** *Mis pedidos → +* → completar (probar validaciones), usar *Usar mi ubicación*, agregar una foto → *Guardar*. Aparece “☁ Sincronizado”.
3. **Offline:** activar *modo avión* → crear otro pedido: aparece “⏳ Pendiente de sincronizar” y la barra naranja. Desactivar el modo avión: se sincroniza solo y la etiqueta cambia a “☁ Sincronizado”. En Firebase Console se ve un solo documento (sin duplicados).
4. **Persistencia:** cerrar la app por completo y abrirla: los datos siguen ahí (aun sin internet).
5. **Editar / eliminar:** abrir un pedido pendiente → *Editar pedido* o *Eliminar pedido* (con confirmación).
6. **REST:** menú *Servicios*: se ve el loader y la lista; con modo avión y sin caché aparece el error con *Reintentar*; con caché aparece el aviso “Mostrando datos guardados”.
7. **Roles:** entrar como `admin@refreshpro.com`: ve todos los pedidos, el **Panel de administración**, puede *Marcar como Confirmado/Finalizado* y escribir observaciones. Como cliente solo ve los suyos y no puede cambiar el estado.
8. **Mapa:** menú *Mapa de recojos* (permiso de ubicación, marcadores por estado) y, en un pedido, *Cómo llegar*.
9. **Historial:** menú *Historial* muestra los pedidos finalizados.

## Cobertura de la rúbrica
| Requisito | Dónde |
|---|---|
| MVVM (View, ViewModel, Repository) | `ui/*ViewModel`, `domain/repository`, `data/repository` |
| API REST | `data/remote/api` + `ServiciosViewModel` |
| SQLite | `data/local/AppDatabase` y data sources |
| Firebase Auth / Firestore / Storage | `AuthRepositoryImpl`, `PedidoRemoteDataSource`, `FotoRemoteDataSource` |
| Sincronización sin duplicados | `SyncManager` (UUID + `set()` idempotente) |
| Offline/online | `NetworkMonitor`, barra de estado, caché local |
| Loaders, mensajes y alertas | `LinearProgressIndicator`, `Snackbar`, `MaterialAlertDialog`, `Toast` |
| Reglas de seguridad | `firestore.rules`, `storage.rules` |
| APK | sección “Pasos para generar el APK” |

## Solución de problemas
- **“Firebase no está configurado”:** falta `app/google-services.json` o el plugin en el `build.gradle.kts` raíz.
- **Mapa en gris:** falta `MAPS_API_KEY` o no está habilitado *Maps SDK for Android*.
- **Servicios con error:** el repositorio debe ser público y contener `api/servicios.json` en la rama `main`.
- **Error “permission denied”:** publicar las reglas de `firestore.rules` y `storage.rules`.
