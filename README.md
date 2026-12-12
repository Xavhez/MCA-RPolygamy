# MCA-RPolygamy

**Author / Autor:** Xavhez · **Version:** 1.0.0 (Beta) · **Loader:** Minecraft Forge 1.20.1 · **License:** GPL-3.0-only

[English](#english) | [Español](#español)

### English
An independent add-on for **Minecraft Comes Alive (MCA Reborn)**, built for **Minecraft 1.20.1 with Forge**. It expands the relationship system with support for multiple marriages, configurable rules for each world, jealousy based on personality compatibility, selective divorce, and an expanded family tree.

### Español
Addon independiente para **Minecraft Comes Alive (MCA Reborn)** en **Minecraft Forge 1.20.1** que amplía el sistema de relaciones para permitir múltiples matrimonios, reglas configurables por mundo, celos basados en compatibilidad de personalidades, divorcio selectivo y un árbol genealógico ampliado.

---
## English

### Installation
1. Install **Minecraft Forge 1.20.1** (`47.3.0+`).
2. Download **Minecraft Comes Alive (MCA Reborn)** (`7.7.0+`) and **Architectury API** for Forge 1.20.1.
3. Place `MCA-RPolygamy-1.0.0.jar`, `MCA Reborn`, and `Architectury API` into your `mods/` folder (or download the compiled `.jar` from Modrinth / CurseForge when published).

### What does this mod do?

### 1. Multiple Marriages & World Sync
- Removes MCA Reborn's 1-spouse limit per player, storing every marriage, engagement, and promise per world (`SavedData`).
- If installed on an existing world, it automatically recognizes your current vanilla MCA marriage and adds it to your partner list.
- Configurable spouse limit per world (**Unlimited** or **1 to 100**). If you lower the limit later, you keep your existing spouses and can marry again once a slot is free.

### 2. Three Presets + Custom Profile
When clicking **Create New World** (and anytime from the pause menu), you can choose between three ready-to-play presets or build your own custom profile:

| Mechanic | Free Love | Balanced Love | Complex Love |
|---|---|---|---|
| Plural engagement | Vanilla MCA | 80 hearts | 100 hearts |
| Plural marriage | Vanilla MCA | 150 hearts | 200 hearts |
| Jealousy | Disabled | Moderate (`75%`) | Intense (`100%`) |
| Prior engagement discount | — | `50%` | `35%` |
| Personality compatibility | No effect | Active | Active |
| Jealousy memory | None | 1 MC day (`24,000` ticks) | 3 MC days (`72,000` ticks) |
| Reassure cooldown | — | `2` minutes | `5` minutes |
| Reassure difficulty | Not needed | Simple | Strict |
| Large family reduction | — | Enabled | Disabled |
| Minimum hearts floor | — | `40` hearts | `20` hearts |
| Selective Divorce Deed | Disabled | Enabled | Enabled |
| Villager polygamy | Disabled | Villagers only | Spouses (Manual) |

- **Custom Profile + Advanced Jealousy Settings:** Toggle every mechanic and item individually, and fine-tune **Jealousy Intensity (`0–100%`)**, **Prior Engagement Discount (`0–100%`)**, **Minimum Protected Hearts (`0–150`)**, **Memory Duration (`1–30` MC days)**, **Reassure Cooldown (`0–60` min)**, and **Large Family Reduction**.

### 3. Optional Items & Dynamic Tooltips
- **Plural Rings (Gold & Rose Gold):** *Plural Engagement Ring* and *Plural Wedding Ring*. When plural ring progression is disabled (such as in *Free Love*), vanilla MCA rings are used and plural rings display that they are disabled in that world.
- **Selective Divorce Deed:** Traded by clerics (only appears in their trades when enabled in world rules). Right-click to choose which specific marriage or engagement to end without affecting your other partners.
- Every item dynamically displays what it does, how to use it, and whether it is **Active** (with current heart requirements) or **Disabled** in the current world.

### 4. Personality Jealousy & "Reassure about wedding"
- When jealousy is enabled, existing spouses react to new weddings:
  - Direct wedding (no prior engagement): `-10` hearts and `-20` mood base.
  - With prior engagement (vanilla or plural ring): reduced penalty (`-5` hearts and `-8` mood base, scaled by world settings).
- With **Personality & Jealousy** enabled, compatibility across all 16 MCA personalities is evaluated: personality compatibility affects how many hearts and how much mood a spouse loses after a new wedding, shows compatibility percentage, and notifies you in chat who reacted and who was most affected.
- Spouses in unloaded chunks queue each wedding independently and receive all accumulated reactions when loaded again.
- Use **"Reassure about wedding"** (directly in the spouse's menu, while talking, or by clicking them in *Spouses & Fiancés*) to recover lost affection, with a live `M:SS` cooldown timer.

### 5. Expanded Family Tree & Survival Commands
- **Spouses & Fiancés + Expanded Family Tree:** Displays all active spouses, late spouses (even without children), divorced co-parents, and children grouped by parents, with pan, zoom, and progressive loading for large families.
- **No-Cheat Survival Commands:** `/polygamy list`, `/polygamy settings`, and `/polygamy divorce <name>` work for any player. Singleplayer owners and server admins (OP) can also change rules via `/polygamy set ...` and `/polygamy set preset <free_love|balanced_love|complex_love>`.

### Beta Status & Upcoming Fabric Port
This is a beta release for **Forge 1.20.1**, so you may encounter bugs. A **Fabric** port will be developed once this Forge version reaches stability.

### Required Dependencies (Not Included)
- **Minecraft Comes Alive (MCA Reborn)** `7.7.0+` for Forge 1.20.1
- **Architectury API** (required by MCA Reborn)

### Source Code & Issue Tracker
This is the official GitHub repository for **MCA-RPolygamy**. The source code is available here under the **GNU General Public License v3.0 only (GPL-3.0-only)**. See the [LICENSE](LICENSE) file for details.

To report a bug or suggest an improvement, open an issue on [GitHub](https://github.com/Xavhez/MCA-RPolygamy/issues).

### Credits
- **Eldline**, for **MCA:R POLYGAMY**, which inspired this project.
- **Luke100000** and the **MCA Reborn** team for creating and maintaining the base mod.

---
## Español

### Instalación
1. Instala **Minecraft Forge 1.20.1** (`47.3.0+`).
2. Descarga **Minecraft Comes Alive (MCA Reborn)** (`7.7.0+`) y **Architectury API** para Forge 1.20.1.
3. Coloca `MCA-RPolygamy-1.0.0.jar`, `MCA Reborn` y `Architectury API` dentro de tu carpeta `mods/` (o descarga el `.jar` compilado desde Modrinth / CurseForge cuando esté publicado).

### ¿Qué hace este mod?

### 1. Múltiples matrimonios y sincronización
- Elimina la limitación de 1 solo cónyuge por jugador en MCA Reborn, guardando cada matrimonio, compromiso y promesa por separado en el mundo (`SavedData`).
- Si instalas el addon en un mundo ya existente, reconoce automáticamente el matrimonio que ya tenías en MCA y lo agrega a tu lista de parejas.
- Permite configurar un límite de cónyuges por mundo (`Ilimitado` o de `1` a `100`). Si bajas el límite después, conservas tus matrimonios actuales y podrás casarte de nuevo cuando vuelva a haber cupo.

### 2. Tres ediciones precargadas + perfil personalizado
Al pulsar **Crear mundo** (y en cualquier momento desde el menú de pausa), puedes elegir entre tres modos listos para jugar o crear tu propio perfil:

| Mecánica | Free Love | Balanced Love | Complex Love |
|---|---|---|---|
| Compromiso plural | Original de MCA | 80 corazones | 100 corazones |
| Matrimonio plural | Original de MCA | 150 corazones | 200 corazones |
| Celos | Desactivados | Moderados (`75%`) | Intensos (`100%`) |
| Reducción por compromiso previo | — | `50%` | `35%` |
| Personalidades | Sin efecto | Compatibilidad | Compatibilidad |
| Recuerdo de celos | Ninguno | 1 día de Minecraft (`24 000` ticks) | 3 días de Minecraft (`72 000` ticks) |
| Espera entre intentos de tranquilizar | — | `2` minutos | `5` minutos |
| Tranquilizar | Innecesario | Sencillo | Más exigente |
| Reducción en familias numerosas | — | Activada (penalizaciones moderadas) | Desactivada (penalizaciones completas) |
| Protección mínima de corazones | — | Sí (`40` corazones) | Configurable (base `20` corazones) |
| Acta de divorcio selectivo | Desactivada por defecto | Activada | Activada |
| Poligamia en aldeanos | Desactivada | Solo aldeanos (cónyuges protegidos) | Cónyuges (Manual) |

- **Perfil personalizado + sección desplegable «Ajustes avanzados de celos»:** Permite activar o desactivar cada mecánica y objeto por separado, además de desplegar controles interactivos para **Intensidad de celos (`0–100%`)**, **Reducción por compromiso previo (`0–100%`)**, **Protección mínima de corazones (`0–150`)**, **Duración del recuerdo (`1–30` días MC)**, **Espera entre intentos de tranquilizar (`0–60` min)** y **Reducir celos en familias numerosas**.

### 3. Objetos personalizables por partida y descripciones dinámicas
- **Anillos plurales (oro y oro rosa):** Anillo de compromiso plural y Anillo de boda plural. Cuando la progresión con anillos plurales está desactivada (por ejemplo en *Free Love*), se usan los anillos normales de MCA y los anillos plurales muestran en su descripción que están desactivados en ese mundo.
- **Acta de divorcio selectivo:** Se consigue comerciando con clérigos (solo aparece en sus intercambios cuando está activada en las reglas del mundo). Al usarla, eliges exactamente qué matrimonio o compromiso terminar sin afectar al resto de tus parejas.
- Cada objeto muestra en su tooltip qué hace, cómo se usa y si está **Activo** (con los corazones actuales configurados) o **Desactivado** en el mundo actual.

### 4. Sistema de celos, matriz de personalidad y «Tranquilizar por la boda»
- Cuando los celos están activos, tus cónyuges actuales reaccionan al confirmarse una nueva boda:
  - Sin compromiso previo: penalización base de `-10` corazones y `-20` de ánimo.
  - Con compromiso previo (anillo normal o plural): penalización reducida de `-5` corazones y `-8` de ánimo.
- Con **Personalidad y celos** activo, se evalúa la compatibilidad real entre las 16 personalidades de MCA (matriz de 6 rasgos) para ajustar la caída de corazones y de ánimo, mostrar el porcentaje de compatibilidad y avisar en el chat qué pareja reaccionó o resultó más afectada.
- Los cónyuges que estén en chunks descargados guardan cada boda pendiente como un evento independiente y reciben todas las reacciones acumuladas al volver a cargarse.
- **Sistema de «Tranquilizar por la boda» perfeccionado:**
  - Disponible mientras dure el recuerdo de celos (`1` día en *Balanced*, `3` días en *Complex*).
  - La probabilidad de reconciliación depende del afecto actual, la personalidad del cónyuge y la dificultad del perfil (*Sencillo* vs. *Más exigente*).
  - Nunca se recupera más afecto (corazones ni ánimo) del que se perdió realmente por los celos.
  - Tanto al fallar como al tranquilizar parcialmente se aplica un tiempo de espera, mostrando en vivo cuánto tiempo falta (`M:SS`) en el botón de interacción y en «Cónyuges y prometidos».
- **Aldeanos que rechazan la poligamia *(próximamente, en planeación)*:** Se planea incorporar en una actualización futura una mecánica configurable donde ciertos aldeanos puedan rechazar la poligamia según su personalidad o compatibilidad. De momento permanece desactivada para no interferir durante esta beta.

### 5. Árbol genealógico ampliado, lista de parejas y comandos sin trucos
- **Cónyuges y prometidos + Árbol genealógico ampliado:** Muestra todos tus cónyuges activos, agrupa a los hijos por progenitores (conservando ambos padres incluso tras un divorcio), indica familiares fallecidos o ramas incompletas y cuenta con arrastre, zoom y carga progresiva para familias grandes.
- **Comandos en Survival sin trucos:** `/polygamy list`, `/polygamy settings` y `/polygamy divorce <nombre>` funcionan para cualquier jugador. En un jugador, el dueño del mundo también puede cambiar ajustes con `/polygamy set ...` y `/polygamy set preset <free_love|balanced_love|complex_love>` sin activar trucos; en multijugador, esos cambios quedan restringidos a administradores (OP).

---

## Estado Beta y próximo porteo a Fabric

Próximamente se trabajará en una versión para **Fabric**. De momento esta es una **beta** para **Forge 1.20.1** y no está exenta de bugs o algunos otros problemas; en cuanto se arreglen y se consiga una versión estable, será publicada oficialmente y se realizará el porteo correspondiente a Fabric.

---

## Repositorio oficial, licencia y código fuente

Este es el repositorio oficial en GitHub de **MCA-RPolygamy**. El código fuente está disponible aquí bajo la **GNU General Public License v3.0 only (GPL-3.0-only)**. Consulta el archivo [LICENSE](LICENSE) para obtener más detalles.

Para informar de un error o sugerir una mejora, abre una incidencia (*issue*) en [GitHub](https://github.com/Xavhez/MCA-RPolygamy/issues).

---

## Dependencias obligatorias (no incluidas)

Este mod es un **addon independiente** para MCA Reborn y **no incluye** archivos ni código de MCA Reborn ni de Architectury API. Debes descargar e instalar por separado desde sus páginas oficiales:
- **Minecraft Comes Alive (MCA Reborn)** `7.7.0+` para Forge 1.20.1
- **Architectury API** (requerido por MCA Reborn)

---

## Agradecimientos y créditos
- A **Eldline**, por su mod **MCA:R POLYGAMY**, que sirvió como inspiración para crear este proyecto.
- Al equipo y autores de **MCA Reborn** (Luke100000 y colaboradores), por desarrollar y mantener este gran mod base.
