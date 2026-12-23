# MCA-RPolygamy

**Author / Autor:** Xavhez · **Version:** 1.0.0 · **Loader:** Minecraft Forge 1.20.1 · **License:** GPL-3.0-only · **Languages / Idiomas:** EN, ES (ES/MX)

[English](#english) | [Español](#español)

---
## English

An independent add-on for **Minecraft Comes Alive (MCA Reborn)**, built for **Minecraft 1.20.1 with Forge**. It expands the relationship system with support for multiple marriages, configurable rules for each world, jealousy based on personality compatibility, selective divorce, and an expanded family tree.

> **Translation note.** This English version was translated from Spanish with AI assistance, so there may be slight differences in wording or meaning. If anything is unclear, please refer to the Spanish version.
---
### Installation

1. Install **Forge** (`47.3.0+`, `<48`) for **Minecraft 1.20.1**.

2. Download **Minecraft Comes Alive (MCA Reborn)** (`7.7.1-beta.3` – `7.7.5`, no Architectury API required) from [Modrinth](https://modrinth.com/mod/minecraft-comes-alive-reborn/versions?g=1.20.1&l=forge) or [CurseForge](https://www.curseforge.com/minecraft/mc-mods/minecraft-comes-alive-reborn/files/all?page=1&pageSize=20&version=1.20.1&gameVersionTypeId=1&showAlphaFiles=hide).  
   Download **MCA-RPolygamy** from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/mca-rpolygamy).

3. Place both `MCA-RPolygamy-1.0.0.jar` and the MCA Reborn `.jar` in your `mods/` folder.

> **Compatibility note.** Verified against MCA Reborn **`7.7.1-beta.3` through `7.7.5`** (`[7.7.1-beta.3,7.8.0)`) on Forge 1.20.1 (`[47,48)`). On dedicated servers, you can pick the default preset for brand-new worlds via `defaultPreset` (`free_love`, `balanced_love`, or `complex_love`) in `config/mcapolygamy-common.toml`.
---
### What does this mod do?

#### 1. Multiple marriages and world sync

- Removes MCA Reborn's limit of one spouse per player and saves each marriage, engagement, and promise separately in the world's data (`SavedData`).

- If you install the add-on in an existing world, it automatically recognizes your existing MCA marriage and adds it to your partner list.

- You can set a spouse limit for each world. Choose **Unlimited** or a limit from **1 to 100**. If you lower the limit later, you keep your existing marriages and can marry again once a slot opens up.

#### 2. Three presets and a custom profile

When you click **Create New World**, or at any time from the pause menu, you can choose one of three ready-to-play presets or create your own profile.

| Mechanic | Free Love | Balanced Love | Complex Love |
| --- | --- | --- | --- |
| Plural engagement | Default MCA behavior | 80 hearts | 100 hearts |
| Plural marriage | Default MCA behavior | 150 hearts | 200 hearts |
| Jealousy | Disabled | Moderate (`75%`) | Intense (`100%`) |
| Penalty reduction for prior engagement | — | `50%` | `35%` |
| Personality effects | None | Based on compatibility | Based on compatibility |
| Jealousy memory | None | 1 Minecraft day (`24,000` ticks) | 3 Minecraft days (`72,000` ticks) |
| Cooldown between reassurance attempts | — | `2` minutes | `5` minutes |
| Reassurance difficulty | Unnecessary | Easier | More challenging |
| Reduced jealousy in large families | — | Enabled (reduced penalties) | Disabled (full penalties) |
| Minimum heart protection | — | Enabled (`40` hearts) | Configurable (default of `20` hearts) |
| Selective Divorce Deed | Disabled by default | Enabled | Enabled |
| Villager polygamy | Disabled | Villagers only (spouses are protected) | Spouses (manual) |

- **Custom Profile and Advanced Jealousy Settings.** You can enable or disable each mechanic and item individually, set custom heart requirements for plural rings (`50–300` for engagement, `100–500` for wedding), and choose from four **Villager Polygamy** modes (**Disabled**, **Villagers only**, **Spouses (Manual)** via the Matchmaker's Ring, or **Spouses (Auto)** for both the Matchmaker's Ring and automatic village marriages; procreation with your spouse always assigns the baby to the initiating player). Expand **Advanced Jealousy Settings** to adjust **Jealousy Intensity (`0–100%`)**, **Penalty Reduction for Prior Engagement (`0–100%`)**, **Minimum Heart Protection (`0–150`)**, **Jealousy Memory Duration (`1–30` Minecraft days)**, **Reassurance Cooldown (`0–60` minutes)**, **Strict Reassurance**, and **Reduced Jealousy in Large Families**.

#### 3. World-specific items and dynamic tooltips

- **Plural Rings (Gold and Rose Gold).** These include the Plural Engagement Ring (crafted with an MCA Engagement Ring, `4` emeralds, and `3` gold or rose gold ingots) and the Plural Wedding Ring (crafted with an MCA Wedding Ring, `2` amethyst shards, `1` diamond, `2` emeralds, and `3` gold or rose gold ingots). When plural ring progression is disabled, as in *Free Love*, you use MCA's standard rings. Plural rings display a tooltip indicating that they are disabled in that world.

- **Selective Divorce Deed.** You can get it by trading with level-1 clerics (`2` emeralds + `1` paper) when it is enabled in the world's rules. Use it to choose exactly which marriage or engagement to end while keeping your other relationships intact.

- Each item is available in the `MCA-RPolygamy` Creative tab, and its tooltip explains what it does, how to use it, and whether it is **Active** or **Disabled** in the current world. Active items also show the configured heart requirements where applicable.

#### 4. Jealousy, personality compatibility, and “Reassure about wedding”

- When jealousy is enabled, your current spouses react when a new wedding is confirmed.
  - **Without a prior engagement**, the base penalty is `-10` hearts and `-20` mood.
  - **With a prior engagement** using either a standard or plural ring, the base penalty is reduced (starting at `-5` hearts and `-10` mood with default settings, scaled by the world's jealousy intensity and prior engagement reduction).

- When **Personality & Jealousy** is enabled, the add-on uses a six-trait matrix to evaluate compatibility across MCA's 16 personalities. Compatibility affects how many hearts and how much mood each spouse loses. The chat shows the compatibility percentage and tells you who reacted or was affected the most.

- For spouses in unloaded chunks, each pending wedding is saved as a separate event. They receive all queued reactions when they load again.

- **Improved “Reassure about wedding” interaction**
  - Available while the jealousy memory is active (`1` Minecraft day in *Balanced Love* and `3` in *Complex Love*). You can use it from the spouse's interaction menu or directly from **Spouses & Fiancés** while within `10` blocks.
  - The chance of reconciliation depends on the spouse's current affection, their personality, and the profile's reassurance difficulty (*Easier* or *More challenging*).
  - Reassurance can recover up to the number of hearts and mood points actually lost to jealousy.
  - Failed and partially successful attempts both trigger a cooldown. The interaction button and the **Spouses & Fiancés** screen show the remaining time live (`M:SS`).

- **Villagers who reject polygamy *(postponed to next version)*.** The configurable mechanic that lets some villagers reject polygamy based on their personality or compatibility has been postponed to the next version, so it remains disabled in release `1.0.0`.

#### 5. Expanded family tree, partner list, and Survival commands

- **Spouses & Fiancés and Expanded Family Tree.** View all your current spouses and see children grouped by their parents. The tree keeps both parents visible after a divorce, identifies deceased family members and incomplete branches, and supports panning, zooming, and progressive loading for large families.

- **Survival commands without cheats.** Any player can use `/polygamy list`, `/polygamy settings`, and `/polygamy divorce <name|uuid>` (with tab-complete; requires and consumes `1` Selective Divorce Deed in Survival when the deed rule is enabled, bypassed only in Creative or with OP permissions). In single-player, the world owner can also change settings with `/polygamy set ...` and `/polygamy set preset <free_love|balanced_love|complex_love>` without enabling cheats. In multiplayer, only server operators (OPs) can change these settings.
  - Available `/polygamy set` options: `max_spouses <unlimited|-1..100>`, `plural_rings <true|false>`, `plural_engagement_hearts <50..300>`, `plural_wedding_hearts <100..500>`, `jealousy <true|false>`, `personality_jealousy <true|false>`, `jealousy_intensity <0..100>`, `engagement_reduction <0..100>`, `min_hearts_protection <true|false>`, `min_hearts_floor <0..150>`, `jealousy_memory_days <1..30>`, `reassure_cooldown_minutes <0..60>`, `strict_reassurance <true|false>`, `large_family_reduction <true|false>`, `selective_divorce_deed <true|false>`, and `villager_polygamy <off|villagers_only|spouses_manual|spouses_auto|true|false>`.
---
### Release 1.0.0 notes

Version **1.0.0** targets **Minecraft Forge 1.20.1**. The **polygamy refusal** mechanic has been postponed until the next version.

---
### Official repository, license, and source code

This is the official GitHub repository for **MCA-RPolygamy**. The source code is available here under the **GNU General Public License v3.0 only (GPL-3.0-only)**. See the [LICENSE](LICENSE) file for details.

To report a bug or suggest an improvement, open an issue on [GitHub](https://github.com/Xavhez/MCA-RPolygamy/issues).

---
### Required dependencies (not included)

This is an independent add-on for MCA Reborn. It does not include any MCA Reborn files or code. Download and install the dependency separately using one of the official links in the [Installation](#installation) section.

- **Minecraft Comes Alive (MCA Reborn)** `7.7.1-beta.3` – `7.7.5` (`[7.7.1-beta.3,7.8.0)`) for Forge on Minecraft 1.20.1 (Architectury API is no longer required)
---
### Acknowledgments and credits

- **Eldline**, whose mod **MCA:R POLYGAMY** inspired this project.

- **Luke100000** and the **MCA Reborn** team for creating and maintaining the base mod.

---
## Español

Addon independiente para **Minecraft Comes Alive (MCA Reborn)** en **Minecraft Forge 1.20.1** que amplía el sistema de relaciones para permitir múltiples matrimonios, reglas configurables por mundo, celos basados en compatibilidad de personalidades, divorcio selectivo y un árbol genealógico ampliado.

---
### Instalación

1. Instala **Minecraft Forge 1.20.1** (`47.3.0+`, `<48`).

2. Descarga **Minecraft Comes Alive (MCA Reborn)** (`7.7.1-beta.3` – `7.7.5`, ya no requiere Architectury API) desde [Modrinth](https://modrinth.com/mod/minecraft-comes-alive-reborn/versions?g=1.20.1&l=forge) o [CurseForge](https://www.curseforge.com/minecraft/mc-mods/minecraft-comes-alive-reborn/files/all?page=1&pageSize=20&version=1.20.1&gameVersionTypeId=1&showAlphaFiles=hide).  
   Descarga **MCA-RPolygamy** desde [CurseForge](https://www.curseforge.com/minecraft/mc-mods/mca-rpolygamy).

3. Coloca `MCA-RPolygamy-1.0.0.jar` y `MCA Reborn` dentro de tu carpeta `mods/`.

> **Nota:** Verificado con MCA Reborn desde **`7.7.1-beta.3` hasta `7.7.5`** (`[7.7.1-beta.3,7.8.0)`) en Forge 1.20.1 (`[47,48)`). En servidores dedicados puedes elegir la edición inicial de mundos nuevos con `defaultPreset` (`free_love`, `balanced_love` o `complex_love`) en `config/mcapolygamy-common.toml`.
---
### ¿Qué hace este mod?

#### 1. Múltiples matrimonios y sincronización

- Elimina la limitación de 1 solo cónyuge por jugador en MCA Reborn, guardando cada matrimonio, compromiso y promesa por separado en el mundo (`SavedData`).

- Si instalas el addon en un mundo ya existente, reconoce automáticamente el matrimonio que ya tenías en MCA y lo agrega a tu lista de parejas.

- Permite configurar un límite de cónyuges por mundo (`Ilimitado` o de `1` a `100`). Si bajas el límite después, conservas tus matrimonios actuales y podrás casarte de nuevo cuando vuelva a haber cupo.

#### 2. Tres ediciones precargadas + perfil personalizado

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

- **Perfil personalizado + sección desplegable «Ajustes avanzados de celos»:** Permite activar o desactivar cada mecánica y objeto por separado, ajustar los corazones requeridos de los anillos plurales (`50–300` para compromiso, `100–500` para boda) y elegir entre cuatro modos de **Poligamia en aldeanos** (**Desactivada**, **Solo aldeanos**, **Cónyuges (Manual)** con el anillo de casamentero o **Cónyuges (Automático)** para matrimonios automáticos de aldea y anillo de casamentero; al procrear con tu cónyuge, el bebé siempre se asigna al jugador que lo inició). Además, permite desplegar controles interactivos para **Intensidad de celos (`0–100%`)**, **Reducción por compromiso previo (`0–100%`)**, **Protección mínima de corazones (`0–150`)**, **Duración del recuerdo (`1–30` días MC)**, **Espera entre intentos de tranquilizar (`0–60` min)**, **Tranquilizar exigente** y **Reducir celos en familias numerosas**.

#### 3. Objetos personalizables por partida y descripciones dinámicas

- **Anillos plurales (oro y oro rosa):** Anillo de compromiso plural (crafteado con un anillo de compromiso de MCA, `4` esmeraldas y `3` lingotes de oro u oro rosa) y Anillo de boda plural (crafteado con un anillo de boda de MCA, `2` fragmentos de amatista, `1` diamante, `2` esmeraldas y `3` lingotes de oro u oro rosa). Cuando la progresión con anillos plurales está desactivada (por ejemplo en *Free Love*), se usan los anillos normales de MCA y los anillos plurales muestran en su descripción que están desactivados en ese mundo.

- **Acta de divorcio selectivo:** Se consigue comerciando con clérigos de nivel 1 (`2` esmeraldas + `1` papel) y solo aparece en sus intercambios cuando está activada en las reglas del mundo. Al usarla, eliges exactamente qué matrimonio o compromiso terminar sin afectar al resto de tus parejas.

- Todos los objetos cuentan con su propia pestaña creativa (`MCA-RPolygamy`) y muestran en su tooltip qué hacen, cómo se usan y si están **Activos** (con los corazones actuales configurados) o **Desactivados** en el mundo actual.

#### 4. Sistema de celos, matriz de personalidad y «Tranquilizar por la boda»

- Cuando los celos están activos, tus cónyuges actuales reaccionan al confirmarse una nueva boda:
  - Sin compromiso previo: penalización base de `-10` corazones y `-20` de ánimo.
  - Con compromiso previo (anillo normal o plural): penalización base reducida (de `-5` corazones y `-10` de ánimo con los ajustes por defecto, escalada según la intensidad de celos y la reducción por compromiso previo del mundo).

- Con **Personalidad y celos** activo, se evalúa la compatibilidad real entre las 16 personalidades de MCA (matriz de 6 rasgos) para ajustar la caída de corazones y de ánimo, mostrar el porcentaje de compatibilidad y avisar en el chat qué pareja reaccionó o resultó más afectada.

- Los cónyuges que estén en chunks descargados guardan cada boda pendiente como un evento independiente y reciben todas las reacciones acumuladas al volver a cargarse.

- **Sistema de «Tranquilizar por la boda» perfeccionado:**
  - Disponible mientras dure el recuerdo de celos (`1` día en *Balanced*, `3` días en *Complex*). Puede usarse desde el menú de interacción del cónyuge o directamente desde **Cónyuges y prometidos** estando a `10` bloques o menos.
  - La probabilidad de reconciliación depende del afecto actual, la personalidad del cónyuge y la dificultad del perfil (*Sencillo* vs. *Más exigente*).
  - Nunca se recupera más afecto (corazones ni ánimo) del que se perdió realmente por los celos.
  - Tanto al fallar como al tranquilizar parcialmente se aplica un tiempo de espera, mostrando en vivo cuánto tiempo falta (`M:SS`) en el botón de interacción y en «Cónyuges y prometidos».

- **Aldeanos que rechazan la poligamia *(pospuesto a la siguiente versión)*:** La mecánica configurable donde ciertos aldeanos puedan rechazar la poligamia según su personalidad o compatibilidad se ha pospuesto hasta la siguiente versión, por lo que permanece desactivada en la versión `1.0.0`.

#### 5. Árbol genealógico ampliado, lista de parejas y comandos sin trucos

- **Cónyuges y prometidos + Árbol genealógico ampliado:** Muestra todos tus cónyuges activos, agrupa a los hijos por progenitores (conservando ambos padres incluso tras un divorcio), indica familiares fallecidos o ramas incompletas y cuenta con arrastre, zoom y carga progresiva para familias grandes.

- **Comandos en Survival sin trucos:** `/polygamy list`, `/polygamy settings` y `/polygamy divorce <nombre|uuid>` (con autocompletado; exige y consume `1` Acta de divorcio selectivo en Survival cuando la regla está activa, omitido solo en Creativo o con permisos OP) funcionan para cualquier jugador. En un jugador, el dueño del mundo también puede cambiar ajustes con `/polygamy set ...` y `/polygamy set preset <free_love|balanced_love|complex_love>` sin activar trucos; en multijugador, esos cambios quedan restringidos a administradores (OP).
  - Opciones disponibles en `/polygamy set`: `max_spouses <unlimited|-1..100>`, `plural_rings <true|false>`, `plural_engagement_hearts <50..300>`, `plural_wedding_hearts <100..500>`, `jealousy <true|false>`, `personality_jealousy <true|false>`, `jealousy_intensity <0..100>`, `engagement_reduction <0..100>`, `min_hearts_protection <true|false>`, `min_hearts_floor <0..150>`, `jealousy_memory_days <1..30>`, `reassure_cooldown_minutes <0..60>`, `strict_reassurance <true|false>`, `large_family_reduction <true|false>`, `selective_divorce_deed <true|false>` y `villager_polygamy <off|villagers_only|spouses_manual|spouses_auto|true|false>`.
---
### Notas de la versión 1.0.0

La versión **1.0.0** está enfocada en **Minecraft Forge 1.20.1**. La mecánica de **rechazo de poligamia** se decidió posponer hasta la siguiente versión.

---
### Repositorio oficial, licencia y código fuente

Este es el repositorio oficial en GitHub de **MCA-RPolygamy**. El código fuente está disponible aquí bajo la **GNU General Public License v3.0 only (GPL-3.0-only)**. Consulta el archivo [LICENSE](LICENSE) para obtener más detalles.

Para informar de un error o sugerir una mejora, abre una incidencia (*issue*) en [GitHub](https://github.com/Xavhez/MCA-RPolygamy/issues).

---
### Dependencias obligatorias (no incluidas)

Este es un complemento independiente para MCA Reborn. No incluye ningún archivo ni código de MCA Reborn. Descarga e instala la dependencia por separado usando uno de los enlaces oficiales en la sección de [Instalación](#instalación).

- **Minecraft Comes Alive (MCA Reborn)** `7.7.1-beta.3` – `7.7.5` (`[7.7.1-beta.3,7.8.0)`) para Forge 1.20.1 (ya no requiere Architectury API)
---
### Agradecimientos y créditos

- A **Eldline**, por su mod **MCA:R POLYGAMY**, que sirvió como inspiración para crear este proyecto.

- Al equipo y autores de **MCA Reborn** (Luke100000 y colaboradores), por desarrollar y mantener este gran mod base.
