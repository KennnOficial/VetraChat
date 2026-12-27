# VetraChat

Plugin de chat de Vetra Studio para Paper 1.21.4 a 1.21.11. Requiere Java 21.

Canales, mensajes privados, menciones, antispam, filtro de contenido, moderación y juegos de chat, con menús dentro del juego.

## Instalación

1. Compila con `gradlew.bat build`.
2. Copia `build/libs/VetraChat-0.3.0.jar` a `plugins/` y quita la versión anterior.
3. Reinicia el servidor. Edita `plugins/VetraChat/config.yml` y ejecuta `/vchat reload`, o usa `/vchat admin`.

LuckPerms, PlaceholderAPI y VetraLobby son opcionales.

## Comandos

| Comando | Permiso | Por defecto |
| --- | --- | --- |
| `/channels`, `/channel <canal>` (`/ch`) | `vetrachat.channel.<canal>` | Global y local: todos |
| `/staffchat [mensaje]` (`/sc`) | `vetrachat.channel.staff` | OP |
| `/msg <jugador> <mensaje>` (`/tell`, `/w`), `/reply` (`/r`) | `vetrachat.msg` | Todos |
| `/msgtoggle` | `vetrachat.msgtoggle` | Todos |
| `/mentions` | `vetrachat.mentions` | Todos |
| `/ignore <jugador>` | `vetrachat.ignore` | Todos |
| `/mute <jugador> [duración\|permanent] [motivo]`, `/unmute <jugador>` | `vetrachat.moderate` | OP |
| `/mutehistory <jugador>` (`/mutelog`) | `vetrachat.moderate` | OP |
| `/socialspy` (`/spy`) | `vetrachat.socialspy` | OP |
| `/chatgames` (`/cg`, `/juegos`) | Ranking: todos | Todos |
| `/chatgames <start [tipo]\|stop\|menu>` | `vetrachat.admin` | OP |
| `/chat <lock\|clear>` | `vetrachat.admin` | OP |
| `/vchat <help\|admin\|reload>` | `vetrachat.admin` (`help`: todos) | OP |

Otros permisos, todos de OP por defecto: `vetrachat.color`, `vetrachat.alerts`, `vetrachat.mute.exempt`, `vetrachat.bypass.antispam`, `vetrachat.bypass.filter` y `vetrachat.bypass.lock`.

## Idiomas

VetraChat está en español (`es`), inglés (`en`) y portugués (`pt`). Cada jugador ve los mensajes y menús en el idioma de su Minecraft; la consola, los juegos de chat y quien use otro idioma ven el de `language.default`.

- **Elegir:** `language.default` y `language.use-client-language` en `config.yml`, o `/vchat admin` → Idiomas.
- **Editar textos:** en `plugins/VetraChat/lang/` (`es.yml`, `en.yml`, `pt.yml`) seguido de `/vchat reload`, o desde el mismo menú.
- **Juegos:** cada idioma tiene sus propias preguntas y palabras.
- **Al actualizar** desde una versión anterior, los textos que habías cambiado en `config.yml` pasan al idioma predeterminado y se guarda una copia en `config-before-languages.yml`.

## Moderación

- **Mutes:** funcionan con jugadores desconectados que ya hayan entrado al servidor. Si el jugador resulta estar exento, el mute se retira cuando entra. También bloquean los comandos de `moderation.chat-commands`, como `/me` o `/minecraft:msg`.
- **Filtro:** viene activado para IPs y enlaces. Añade tus dominios en `filter.advertising.allowed-domains` y tus palabras en `filter.words`.
- **Datos:** el estado se guarda en `players.yml` y el historial de mutes en `history.yml`.

`/minecraft:msg` no respeta `/ignore`, `/msgtoggle` ni el social spy. Para cerrarlo, niega el permiso `minecraft.command.msg`.

## Juegos de chat

Cada cierto tiempo sale una pregunta y gana el primero que escribe la respuesta en un canal público. No importan mayúsculas, tildes ni la puntuación de los extremos.

| Tipo | Qué hace |
| --- | --- |
| `trivia` | Preguntas y respuestas, con varias respuestas válidas |
| `unscramble` | Ordenar las letras de una palabra |
| `complete` | Completar las letras que faltan |
| `math` | Sumas, restas y multiplicaciones generadas |
| `typing` | Escribir un texto antes que nadie |

Todo se edita con `/chatgames menu` (o `/vchat admin`) y en la sección `games` de `config.yml`: activación, intervalo, duración, jugadores mínimos, sonidos, preguntas, palabras y premios. Los textos están en `messages.game-*` de cada idioma.

- **Preguntas:** `pregunta = respuesta; otra respuesta`.
- **Premios:** comandos de consola, como `give {player} diamond 1`. Cada juego puede tener los suyos.
- **Participar** requiere `vetrachat.games.play`, que todos tienen por defecto. Las victorias se guardan en `games.yml`.

## Novedades de la 0.3.0

- Español, inglés y portugués, con idioma automático por jugador y menú para editar los textos.
- Juegos de chat con menú, premios y ranking.
- Mute y unmute de jugadores desconectados, con motivo y tiempo restante al intentar hablar.
- Los mutes ya no se pueden saltar con comandos como `/me`.
- `/msg` e `/ignore` ya no revelan a jugadores en vanish.
- Nuevos: `/mutehistory`, `/socialspy`, filtro de palabras y anuncios, avisos al staff y sonido en mensajes privados.
- `/channel` usa los mensajes de la configuración y muestra los canales personalizados.

## Desarrollo

`gradlew.bat test` ejecuta los tests y `gradlew.bat checkSupportedVersions` compila contra cada versión de Paper soportada.
