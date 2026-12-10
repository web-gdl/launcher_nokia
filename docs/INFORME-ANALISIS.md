# Informe de ingeniería inversa: `com.nokialauncher` 1.3.6 (versionCode 36)

Muestra: `Nokia-Launcher-Light-Phone_1.3.6_apkcube.apks` (bundle dividido de Play Store, 41,3 MB, 34 APKs: `base.apk` de 52 MB + splits de idioma, densidad y `arm64_v8a`).
Método: análisis **estático** solamente (jadx 1.5.1, apktool 2.11.1, lectura del bundle web y su *source map*). El código de la muestra nunca se ejecutó.

Etiquetas de certeza: **[leído]** = visto directamente en el manifiesto/código; **[inferido]** = deducción razonable no verificada en tiempo de ejecución.

---

## 1. Qué es realmente la app

No es un launcher nativo. Es una **app web React empaquetada con Capacitor** (`assets/public/index.html`, `static/js/main.efadd289.js`) dentro de un `WebView`, más una capa Java que expone puentes nativos. **[leído]**

El APK incluye el *source map* completo (`main.efadd289.js.map`, 1,9 MB), así que el código fuente original de la interfaz es legible: 113 módulos propios en `src/` (`features/ads/*`, `features/billing/*`, `features/retention/*`, `lib/playIntegrity.js`, etc.). **[leído]**

Peso del código: `classes.dex` 10 MB + `classes3.dex` 4,5 MB + `assets/audience_network/classes.dex` 5,4 MB (DEX de Facebook cargado dinámicamente). Del código Java decompilado, **la app propia ocupa ~420 KB; los SDK de anuncios ~49 MB de fuente** (mbridge 18 MB, facebook 20 MB, applovin 6,5 MB, vungle 3,6 MB). **[leído]**

## 2. SDKs de publicidad, rastreo y telemetría encontrados

| SDK | Evidencia | Qué hace / dominios |
|---|---|---|
| **Google Mobile Ads (AdMob)** + UMP (consentimiento) | `com.google.android.gms.ads.*`, `APPLICATION_ID = ca-app-pub-5441692529715561~2039158671`, `MobileAdsInitProvider` (se inicia solo al arrancar) | Banners en la pantalla LCD y **anuncio a pantalla completa cada 4 regresos a Inicio** (`features/ads/useHomeReturnAds.js`). `googleads.g.doubleclick.net`, `pagead2.googlesyndication.com`, `imasdk.googleapis.com`, `csi.gstatic.com/csi`, `fundingchoicesmessages.google.com` **[leído]** |
| **AppLovin MAX** (mediación) | `com.applovin.*`, `AppLovinInitProvider`, 15 actividades *MaxDebugger*, `libapplovin-native-crash-reporter.so` | Subastas de anuncios y **reporte de fallos nativo**. `a/b/d/ms/rt/md/prod-a/sts .applovin.com`, `*.applvn.com`, `p.applov.in` **[leído]** |
| **Meta Audience Network** | `com.facebook.ads.*`, DEX secundario en `assets/audience_network/`, `AudienceNetworkContentProvider` | Anuncios + **registro** a `https://www.facebook.com/adnw_logging/` **[leído]** |
| **Mintegral / Mbridge** | `com.mbridge.msdk.*` (18 MB), `NetWorkChangeReceiver` **exportado**, `MBAdTaskWatchService`, plantillas de anuncios jugables en `assets/template/` | Red publicitaria china; dominios ofuscados en el código. **[leído]** |
| **Liftoff / Vungle** | `com.vungle.ads.*`, `VungleProvider` | `config/adx/events/logs .ads.vungle.com` (incluye endpoint de *logs*) **[leído]** |
| **IAB OMID** | `com.iab.omid.*` | Medición de visibilidad de anuncios **[leído]** |
| **Google DataTransport (CCT)** | `datatransport.cct.CctBackendFactory`, `JobInfoSchedulerService` | Cola y envío programado de eventos de registro de los SDK de Google **[leído]** |
| **RevenueCat** + Play Billing 8.3.0 | `com.revenuecat.*` | Suscripciones; `api.revenuecat.com`, **`api-diagnostics.revenuecat.com`** (telemetría de diagnóstico), `a.revenue.cat`, `api-paywalls…` **[leído]** |
| **pairip** (Play Integrity / licencia) | `com.pairip.application.Application`, `com.pairip.licensecheck.LicenseActivity`, `CHECK_LICENSE`, `lib/playIntegrity.js` | Antimanipulación y verificación contra un backend propio (`REACT_APP_BACKEND_URL`) **[leído]** |
| WorkManager + `DiagnosticsReceiver` | `androidx.work.*` | Tareas en segundo plano usadas por los SDK **[leído]** |

Lo que **no** se encontró: Firebase Analytics, Crashlytics, Sentry, Mixpanel, Amplitude, Segment ni PostHog. **[leído, búsqueda de cadenas]**

## 3. Permisos solicitados (23)

**Publicidad / identificadores (sobran por completo en un launcher):**
`com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS`, `com.amazon.privacypass.ATTEST`.

**Red:** `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`. Un launcher no necesita red.

**Sensibles:** `CAMERA`, `RECORD_AUDIO` (cámara integrada con CameraX y vídeo), `READ_CONTACTS`, `READ_PHONE_STATE`, `CALL_PHONE`, `REQUEST_DELETE_PACKAGES`, `WRITE_SETTINGS`, `ACCESS_NOTIFICATION_POLICY`, `MODIFY_AUDIO_SETTINGS`.

**Otros:** `VIBRATE`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, `com.android.vending.BILLING`, `CHECK_LICENSE`.

## 4. Servicios con acceso privilegiado

| Componente | Qué puede ver | Uso observado |
|---|---|---|
| `NokiaAccessibilityService` | Ventanas y nodos de **todas** las apps | Modo "Dumb Mode": bloquea apps y secciones (p. ej. pestañas de navegador personalizadas) recorriendo el árbol de vistas y simulando gestos (`dispatchGesture`). **[leído]** |
| `NokiaNotificationListener` | Todas las notificaciones | Contadores/insignias por paquete. **[leído parcial]** |
| `NokiaIME` (teclado) | **Todo lo que se escribe** si se activa como teclado | Teclado T9 dentro de un `WebView` con puente JS `NokiaIMEBridge`. **[leído]** |

En el código propio de la app **no** encontré envío de texto tecleado, notificaciones o contenido de accesibilidad a la red. **[inferido: revisión parcial, no exhaustiva]**. Aun así, el riesgo existe porque **cinco SDK de anuncios corren en el mismo proceso** con permiso `INTERNET`, y la política de privacidad incluida admite que la mediación comparte identificadores publicitarios con Meta, AppLovin, Liftoff/Vungle y Mintegral. **[leído en `pages/privacyContent.js`]**

## 5. Otras señales

- **Patrones de retención** documentados en el código: "Endowment Nudge", "Weekly Calm Digest", "Muscle Memory Tip", aviso de *check-in* semanal (`features/retention/*`, `features/checkIn/*`). Todo local, sin red. **[leído]**
- Formulario externo de opiniones `https://insigh.to/b/nokia-launcher`. **[leído]**
- URL de preview de desarrollo: `nokia-launcher-1.preview.emergentagent.com`. **[leído]**
- `allowBackup=true`: los datos de la app entran en copias de seguridad. **[leído]**
- `com.mbridge…NetWorkChangeReceiver` exportado sin permiso. **[leído]**
- `capacitor.config.json` tiene `"loggingBehavior": "none"`, así que la consola del WebView no se vuelca a logcat. **[leído]**

## 6. Decisión: reescribir en lugar de parchear

Parchear el APK obligaría a firmar de nuevo, romper pairip/licencia, quitar 5 SDK entrelazados con la lógica de facturación y mantener un WebView de 15 MB de DEX. Además, la marca y los recursos gráficos (logo, fondos, sonidos) son propietarios.

Así que se escribió **una app nueva desde cero**: **Retro LCD Launcher** (`launcher-retro/`). Es Java puro sin AndroidX, sin WebView y **sin ningún permiso**: el manifiesto no declara ni `INTERNET`. La única fuente externa es VT323 (licencia OFL). Los detalles están en `README.md`.

| | Original | Retro LCD Launcher |
|---|---|---|
| Tamaño de la descarga | 41,3 MB (bundle) | **57 KB** |
| Permisos | 23 | **0** |
| SDK de terceros | ~10 (5 de anuncios) | **0** |
| Red | Sí | **No (sin permiso INTERNET)** |
| Accesibilidad / notificaciones / teclado | Sí | No |
