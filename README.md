# Retro LCD Launcher

Launcher para Android **ultraligero (61 KB), sin permisos y sin rastreo**. Convierte tu smartphone en un teléfono clásico con pantalla LCD, teclas de función y teclado T9.

**[⬇️ Descargar APK (v1.1, 61 KB)](https://github.com/web-gdl/launcher_nokia/raw/main/descargas/RetroLCD.apk)** · Android 6.0 o superior

SHA-256: `2e0a04c69b42e44e7269ffccfa4dbfb32875d089a3c1f4c23194c768b41e4c57`

<p>
<img src="docs/capturas/01-inicio.png" width="200" alt="Pantalla de inicio">
<img src="docs/capturas/03-menu.png" width="200" alt="Menú de apps">
<img src="docs/capturas/04-menu-t9.png" width="200" alt="Búsqueda T9">
<img src="docs/capturas/06-ajustes.png" width="200" alt="Ajustes">
</p>
<p>
<img src="docs/capturas/05-ir-a.png" width="200" alt="Ir a">
<img src="docs/capturas/07-tema-ambar.png" width="200" alt="Tema ámbar">
<img src="docs/capturas/08-marcar.png" width="200" alt="Marcación">
<img src="docs/capturas/10-sin-teclado.png" width="200" alt="Sin teclado en pantalla">
</p>

> Las capturas se generaron en un simulador de Android (Robolectric), con apps de ejemplo y en inglés. En un teléfono real se ven el operador, la fecha en tu idioma, la batería y la cobertura.

## Diseño

Todo el aspecto "realista" se dibuja en código, sin una sola imagen:

- **LCD:** retroiluminación con el centro más claro, retícula de píxeles, sombra de cada píxel sobre el fondo (como en las pantallas reales), sombra interior en los bordes y reflejo de cristal en diagonal.
- **Teclas 3D:** sombra proyectada, canto lateral, degradado, brillo especular y filo de luz. Al pulsarlas se hunden.
- **Cruceta** basculante con botón central de aro metálico; auriculares verde y rojo para llamar y colgar.
- **Carcasa** con luz cenital, viñeta y reflejos laterales, y marco negro brillante alrededor de la pantalla.
- **Pantalla completa:** oculta las barras de Android y dibuja su propia barra de estado dentro del LCD.

## Por qué existe

Este proyecto nació de analizar un launcher retro popular de Play Store (`com.nokialauncher` 1.3.6). La app original pesa 41 MB, pide 23 permisos e incluye 5 redes de anuncios (AdMob, AppLovin, Meta Audience Network, Mintegral, Vungle) y varios canales de telemetría. Además muestra un anuncio a pantalla completa cada 4 regresos a Inicio. El informe completo está en [docs/INFORME-ANALISIS.md](docs/INFORME-ANALISIS.md).

Retro LCD **no reutiliza código, imágenes, sonidos ni marcas** de esa app. Está escrito desde cero en Java puro.

## Privacidad

- **0 permisos.** El manifiesto no declara ninguno, ni siquiera `INTERNET`: la app no puede conectarse a la red.
- Sin SDKs de terceros, sin AndroidX, sin Google Play Services y sin WebView.
- Sin servicios en segundo plano, accesibilidad, lector de notificaciones ni teclado (IME).
- `allowBackup="false"`. Los ajustes viven solo en `SharedPreferences` privadas.
- La visibilidad de paquetes se limita a las apps con icono en el lanzador (`<queries>` MAIN/LAUNCHER). No usa `QUERY_ALL_PACKAGES`.
- "Llamar" abre el marcador del sistema con el número (`ACTION_DIAL`), así que no necesita `CALL_PHONE`.

## Tamaño

| | |
|---|---|
| APK firmado | **≈ 61 KB** (frente a 41,3 MB del original) |
| Código | ~1.500 líneas de Java, 13 clases |
| Recursos | fuente VT323 (50 KB, OFL) + icono vectorial |

## Funciones

- **Pantalla completa:** oculta la barra de estado y la de navegación de Android. El LCD dibuja su propia barra con cobertura, perfil de sonido, hora y batería. Deslizar desde el borde muestra las barras del sistema un momento.
- **Inicio:** operador (de la red o personalizado), fecha, hora en la barra, batería y cobertura (si el sistema lo permite sin permisos), y 5 accesos editables. Cada acceso usa un icono pixel-art propio o, si se prefiere, el icono real teñido al color del LCD.
- **Menú (tecla central):** todas las apps en orden alfabético. Con los números se filtra por T9 (p. ej. `77` → Spotify, WhatsApp). `*` o `#` borra la búsqueda. **Opciones** (tecla izquierda o pulsación larga) → Abrir, Fijar en inicio, Info de la app.
- **Ir a (tecla izquierda):** Teléfono, Mensajes, Contactos, Cámara, Alarmas, Calendario, Calculadora, Música, Serpiente, Todas las apps, Ajustes del teléfono.
- **Ajustes (tecla derecha):** tema (Verde clásico, Ámbar, Azul hielo, Papel gris, Nocturno), accesos de inicio, teclado en pantalla sí/no (para teléfonos con teclado físico), tonos DTMF, vibración, iconos pixel/reales, retícula LCD, formato de hora, nombre de operador y launcher predeterminado.
- **Marcación:** en inicio, cualquier número abre la pantalla de marcar. Pulsar `*` dos veces da `+`.
- **Serpiente:** minijuego propio con récord (2/4/6/8, cruceta o deslizando el dedo).
- Funciona con teclado físico (cruceta, números, Llamar/Colgar, teclas soft) y con pantalla táctil. Tocar las etiquetas inferiores del LCD equivale a pulsar las teclas de función.

## Instalar

1. Descarga [RetroLCD.apk](https://github.com/web-gdl/launcher_nokia/raw/main/descargas/RetroLCD.apk) en el teléfono y ábrelo. Si Android lo pide, permite instalar apps de esta fuente.
2. Pulsa Inicio y elige **Retro LCD** como launcher. También puedes hacerlo en Ajustes → Launcher predeterminado.
3. Para volver atrás, cambia el launcher predeterminado en los ajustes de Android y desinstala la app.

Si ya tenías una versión anterior, instálala encima y conservarás tus ajustes.

> El APK publicado está firmado con una clave de depuración genérica. Si vas a distribuirlo, compílalo y fírmalo con tu propia clave.

## Compilar

**Android Studio / Gradle:** abre la carpeta del repositorio (AGP 8.7, compileSdk 34, minSdk 23). No tiene dependencias.

**Sin Gradle** (así se compiló el APK publicado):
```bash
ANDROID_JAR=…/platforms/android-34/android.jar \
AAPT2=…/build-tools/34.0.0/aapt2 \
D8_JAR=…/build-tools/34.0.0/lib/d8.jar \
./build-sin-gradle.sh
apksigner sign --ks mi-clave.jks build-cli/app-unsigned.apk
```

## Estructura

```
app/src/main/java/org/retrolcd/launcher/
  MainActivity.java   actividad única, pantalla completa, teclas físicas
  LcdView.java        pantalla LCD dibujada con Canvas y barra de estado propia
  KeypadView.java     teclado de teléfono en pantalla
  HomeScreen.java     inicio: operador, fecha, hora, 5 accesos
  MenuScreen.java     lista de apps con filtro T9
  ListScreen.java     menús genéricos
  Lists.java          Ir a, Ajustes, temas, accesos, opciones de app
  DialScreen.java     marcación
  SnakeScreen.java    juego de la serpiente
  AppRepo.java        apps instaladas + búsqueda T9
  Glyphs.java         iconos pixel-art propios
  Skin.java           acabados: carcasa, marco, cristal y teclas 3D
```

## Licencia

**Dominio público** ([The Unlicense](LICENSE)): es un regalo para la humanidad. Úsalo, cópialo, modifícalo o véndelo sin pedir permiso.

La única excepción es la fuente VT323 incluida: © 2011 The VT323 Project Authors, con licencia [SIL Open Font License 1.1](app/src/main/assets/fonts/OFL.txt).

Este proyecto no está afiliado a Nokia ni a HMD Global. "Nokia" es una marca de sus respectivos titulares.
