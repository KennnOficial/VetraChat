# VetraChat

Plugin de chat de Vetra Studio para Paper 1.21.4 a 1.21.11. Requiere Java 21.

Canales, mensajes privados, menciones, antispam, filtro de contenido y moderación, con menús dentro del juego.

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
| `/chat <lock\|clear>` | `vetrachat.admin` | OP |
| `/vchat <help\|admin\|reload>` | `vetrachat.admin` (`help`: todos) | OP |

Otros permisos, todos de OP por defecto: `vetrachat.color`, `vetrachat.alerts`, `vetrachat.mute.exempt`, `vetrachat.bypass.antispam`, `vetrachat.bypass.filter` y `vetrachat.bypass.lock`.

## Moderación

- **Mutes:** funcionan con jugadores desconectados que ya hayan entrado al servidor. Si el jugador resulta estar exento, el mute se retira cuando entra. También bloquean los comandos de `moderation.chat-commands`, como `/me` o `/minecraft:msg`.
- **Filtro:** viene activado para IPs y enlaces. Añade tus dominios en `filter.advertising.allowed-domains` y tus palabras en `filter.words`.
- **Datos:** el estado se guarda en `players.yml` y el historial de mutes en `history.yml`.

`/minecraft:msg` no respeta `/ignore`, `/msgtoggle` ni el social spy. Para cerrarlo, niega el permiso `minecraft.command.msg`.

## Novedades de la 0.3.0

- Mute y unmute de jugadores desconectados, con motivo y tiempo restante al intentar hablar.
- Los mutes ya no se pueden saltar con comandos como `/me`.
- `/msg` e `/ignore` ya no revelan a jugadores en vanish.
- Nuevos: `/mutehistory`, `/socialspy`, filtro de palabras y anuncios, avisos al staff y sonido en mensajes privados.
- `/channel` usa los mensajes de la configuración y muestra los canales personalizados.

## Desarrollo

`gradlew.bat test` ejecuta los tests y `gradlew.bat checkSupportedVersions` compila contra cada versión de Paper soportada.
