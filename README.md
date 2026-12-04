# Shenlong QWERTY

Teclado táctil para Android, **100 % sin conexión** (sin permiso de Internet). Único permiso: `VIBRATE`.

- Paquete: `com.shenlong.qwerty` · Android 7.0+ (API 24)
- 20 idiomas (español México por defecto), 50 estilos de tecla, 30 sonidos sintetizados, 44 temas neón/multicolor/claros
- Fondo de imagen o video desde tus archivos, fuentes y tamaño de letra ajustables, fila de números opcional
- Barra de menú con iconos deslizable, emojis, portapapeles, modo una mano, símbolos, acentos con pulsación larga
- Sin sugerencias ni corrección (a propósito: no hay diccionarios que descargar)

## Cómo compilar y firmar en GitHub

1. Crea un repositorio y sube **todo el contenido de esta carpeta** (rama `main`).
2. Crea tu keystore (una sola vez, en tu PC; guárdalo bien, sin él no podrás actualizar la app):
   ```
   keytool -genkeypair -v -keystore shenlong.jks -alias shenlong -keyalg RSA -keysize 2048 -validity 10000
   ```
3. Conviértelo a base64:
   - Linux/Mac: `base64 -w0 shenlong.jks > shenlong.b64`
   - Windows (PowerShell): `[Convert]::ToBase64String([IO.File]::ReadAllBytes("shenlong.jks")) > shenlong.b64`
4. En GitHub: *Settings → Secrets and variables → Actions → New repository secret*. Crea estos 4:

   | Secreto | Valor |
   |---|---|
   | `KEYSTORE_BASE64` | contenido de `shenlong.b64` |
   | `KEYSTORE_PASSWORD` | contraseña del keystore |
   | `KEY_ALIAS` | `shenlong` (o el alias que usaste) |
   | `KEY_PASSWORD` | contraseña de la llave |

5. La compilación arranca sola en **cada push a cualquier rama** (también puedes lanzarla a mano en *Actions → Build APK firmado → Run workflow*). Al terminar, descarga `ShenlongQwerty.apk` en *Artifacts*.
   Si subes un tag como `v1.0.0`, el APK también se publica en *Releases*.

Sin los secretos, el workflow igual compila pero firma con la llave de depuración (no sirve para publicar).
**Nunca subas el `.jks` al repositorio.**

## Instalar y activar

1. Instala el APK y ábrelo.
2. Paso 1: *Activar "Shenlong QWERTY"* → enciende el interruptor.
3. Paso 2: *Elegir Shenlong QWERTY como teclado*.

## Uso rápido

- 🌐 toca = siguiente idioma · mantén pulsado = lista de idiomas (en la lista, mantén un idioma para marcarlo ★ favorito)
- Desliza el dedo sobre la barra espaciadora para cambiar de idioma
- Mantén una letra para ver acentos (á, é, ñ…); mantén un número para su símbolo
- Barra superior (desliza): ajustes, fila de números, idioma, colores, estilo, fuente, sonido, vibración, fondo, emojis, portapapeles, una mano, altura, ocultar
- Chino: escribe pinyin y elige candidato (o números 1–9) · Japonés: escribe romaji, espacio convierte · Coreano: teclado hangul 두벌식

## Estilo del texto que escribes

Android no permite que un teclado cambie la fuente de otras apps. Por eso el botón 🅰️ (o *Ajustes → Estilo del texto que escribes*) envía letras Unicode con forma de negrita, cursiva, Courier, manuscrita, gótica, círculos, etc. Se ven bien en casi todas las apps de chat y redes, pero no son texto con formato real.

## Fuentes y sonidos propios

- Fuentes: pon `.ttf`/`.otf` en `app/src/main/assets/fonts/` o impórtalas desde Ajustes.
- Sonidos: se generan por código en `Synth.kt` (no hay archivos de audio).

## Limitaciones conocidas

- El diccionario de chino y japonés es básico (palabras y caracteres comunes). No hay sugerencias ni corrección.
- Este código se escribió sin poder compilarlo en el entorno de desarrollo; si GitHub Actions muestra algún error, pega el log y se corrige.
