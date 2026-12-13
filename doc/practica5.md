# Práctica 5 · Iteraciones Scrum

Equipo 10: Àlex Morell, Iker Roig, Óscar y Nicole Peiró.

- Tablero Trello (backlog del producto): https://trello.com/b/eRWzFoCy/todolist-equipo-10
- Tablero GitHub (backlog del sprint): https://github.com/users/almofa/projects/4

## Historias de usuario del sprint

| Historia | Responsable | Puntos |
|---|---|---|
| 004 Prioridad en las tareas | Àlex | 1 |
| 005 Dificultad de las tareas | Àlex | 2 |
| 006 IA generativa de tareas | Àlex | 2 |
| 016 Papelera de reciclaje de tareas | Àlex | 1 |
| 007 Tareas de equipo | Nicole | 2 |
| 008 Asignar tareas de equipo a miembros | Nicole | 1 |
| 009 Tablero Kanban del equipo | Nicole | 2 |
| 010 Comentarios en tareas de equipo | Nicole | 1 |
| 011 Actividad del equipo | Nicole | 1 |
| 012 Gestionar mis etiquetas | Iker | 2 |
| 013 Etiquetar una tarea | Iker | 1 |
| 014 Filtrar tareas por etiqueta | Iker | 1 |
| 015 Tareas vencidas resaltadas | Iker | 1 |
| Crear subtareas | Óscar | _pendiente_ |
| Crear calendario para tareas | Óscar | _pendiente_ |
| Listar estadísticas del progreso de tareas | Óscar | _pendiente_ |

## Metodología

Hemos seguido el flujo de trabajo de la práctica 4, organizado como un sprint de Scrum:

1. **Backlog del producto en Trello.** Cada historia de usuario es una tarjeta con título, descripción, detalles, condiciones de satisfacción y una etiqueta con su tamaño (1 o 2 puntos). Las tarjetas pasan por las columnas *Backlog → Seleccionadas → En marcha → En prueba → Terminadas*.
2. **Google Doc de cada historia.** Cuando una historia pasa a *Seleccionadas*, su responsable escribe un documento público con la descripción, los detalles, un boceto de la interfaz y las condiciones de satisfacción (COS). Se adjunta a la tarjeta y solo entonces la historia pasa a *En marcha*.
3. **Backlog del sprint en GitHub.** Cada historia se divide en uno o más issues, normalmente uno para el servicio y otro para la vista y el controller. Los issues llevan la etiqueta de su historia y pasan por *Sprint backlog → In progress → In pull request → Done*.
4. **Una rama por issue** creada desde `develop`, con nombres como `feature/009-tablero-equipo-service`.
5. **TDD.** Cada funcionalidad se desarrolla con ciclos de test en rojo → código en verde → refactor, con un commit por ciclo (`Primer test - …`, `Refactor - …`).
6. **Pull request a `develop`** con al menos una aprobación de otro miembro del equipo. GitHub Actions lanza los tests en cada PR.
7. **Prueba manual.** Cuando todos los PRs de una historia están en `develop`, la tarjeta pasa a *En prueba* con un enlace al commit. Otro miembro comprueba sus COS con PostgreSQL y la pasa a *Terminadas*.
8. **Migración de la base de datos.** Cada historia que cambia el modelo añade sus cambios a `sql/schema-1.3.0-1.4.0.sql`, para que la release no tenga que hacerlo todo al final.

## Nuevas funcionalidades

### Épica «Trabajo en equipo» (Nicole)

Hasta ahora los equipos solo tenían miembros. Esta épica los convierte en un espacio de trabajo compartido.

| Historia | Qué puede hacer el usuario | Google Doc |
|---|---|---|
| **007 Tareas de equipo** | Cada equipo tiene sus propias tareas, que ven todos sus miembros: crearlas, completarlas o reabrirlas (✓ / ↺) y borrarlas. Quien no es miembro no las ve. | [Doc](https://docs.google.com/document/d/1B2I2jtTRjdM84TOzJVWNltqxEPFZ-Hhzq3b6U1wb2d0/edit?usp=sharing) |
| **008 Asignar tareas de equipo a miembros** | El líder asigna cada tarea a un miembro. Cada usuario ve sus tareas resaltadas («★ Asignada a ti») y tiene la página **Mis tareas de equipo**, agrupadas por equipo. | [Doc](https://docs.google.com/document/d/17WqF8b5KHeAJcNuY-LAsUO1vBMVe7GrXA-PXGEfw1Ew/edit?usp=sharing) |
| **009 Tablero Kanban del equipo** | Tablero con las columnas *Pendiente*, *En curso* y *Hecha*. Las tarjetas se arrastran entre columnas y el cambio lo ven todos los miembros. Mover a *Hecha* completa la tarea. | [Doc](https://docs.google.com/document/d/1gjoTC8m3H8nZKki1vRasRJjrdfnUTp26Wu6uQXrXE4E/edit?usp=sharing) |
| **010 Comentarios en tareas de equipo** | Página de detalle de cada tarea con una conversación entre los miembros. En la página del equipo, cada tarea muestra cuántos comentarios tiene (💬). | [Doc](https://docs.google.com/document/d/1l6R4bsA8pbb85IPT3flNp_JyWZBLHbZ6k27b-IysS20/edit?usp=sharing) |
| **011 Actividad del equipo** | Sección «Actividad reciente» en la página del equipo: quién creó, completó, movió, asignó, comentó o borró cada tarea y cuándo. | [Doc](https://docs.google.com/document/d/1XJKmr3ITGCpRAbeiT2stbK3xlr9W7VL4Sb_b_TbZemk/edit?usp=sharing) |

**Decisiones técnicas:**
- Entidades nuevas `TareaEquipo`, `ComentarioTareaEquipo` y `ActividadEquipo`, separadas de las tareas personales.
- Las relaciones usan `cascade = REMOVE`: al borrar un equipo se borran sus tareas, comentarios y actividad, sin errores de clave ajena.
- En la 009 una tarea tiene `estado` (columna del tablero) y `completada` (de la 007). El servicio los mantiene sincronizados: *Hecha* ⇔ completada.
- La actividad guarda el título de la tarea como texto, para que el historial se conserve aunque la tarea se borre.
- Todos los permisos (miembro, líder) se comprueban en el servicio, no solo en la vista.

### Tareas personales (Àlex)

| Historia | Qué puede hacer el usuario |
|---|---|
| **004 Prioridad en las tareas** | Dar prioridad (alta, media o baja) a cada tarea y filtrar por ella. |
| **005 Dificultad de las tareas** | Indicar la dificultad de cada tarea y filtrar por ella. |
| **006 IA generativa de tareas** | Generar tareas automáticamente con IA. |
| **016 Papelera de reciclaje** | Las tareas borradas van a una papelera, desde donde se pueden recuperar o borrar definitivamente. |

### Etiquetas (Iker)

| Historia | Qué puede hacer el usuario |
|---|---|
| **012 Gestionar mis etiquetas** | Crear, editar y borrar etiquetas propias con nombre y color. |
| **013 Etiquetar una tarea** | Poner una o varias etiquetas a cada tarea y verlas en el listado. |
| **014 Filtrar tareas por etiqueta** | Filtrar el listado por etiqueta, combinándolo con los demás filtros. |
| **015 Tareas vencidas resaltadas** | Las tareas pendientes con la fecha límite pasada se resaltan como «Vencida». |

### Planificación (Óscar)

| Historia | Qué puede hacer el usuario |
|---|---|
| **Crear subtareas** | Dividir una tarea en subtareas y ver su progreso. |
| **Crear calendario para tareas** | Ver las tareas en un calendario según su fecha de creación y de fin. |
| **Listar estadísticas** | Ver estadísticas del progreso: total, realizadas, pendientes y progreso medio. |

## Integración continua y tests

- Cada PR a `develop` lanza en GitHub Actions los tests con H2 y con PostgreSQL.
- Al final del sprint el proyecto tiene **337 tests** automáticos.
- Ningún PR se ha fusionado con los tests en rojo.

## Evolución de los tableros

El enunciado pide 4 capturas de cada tablero, tomadas en fechas distintas.

### Tablero Trello

| # | Fecha | Captura |
|---|---|---|
| 1 | 03/12/2026 | ![Trello 03/12/2026](semana_1.png) |
| 2 | 11/12/2026 | ![Trello 11/12/2026](semana_2.png) |
| 3 | 13/12/2026 | ![Trello 13/12/2026](trello_2026-12-13.jpg) |
| 4 | _pendiente_ | _pendiente (al cerrar el sprint)_ |

### Tablero GitHub

| # | Fecha | Captura |
|---|---|---|
| 1 | 13/12/2026 | ![GitHub 13/12/2026](github_2026-12-13.jpg) |
| 2 | _pendiente_ | _pendiente_ |
| 3 | _pendiente_ | _pendiente_ |
| 4 | _pendiente_ | _pendiente (al cerrar el sprint)_ |

## Sesiones de pair programming

Hicimos las dos sesiones el **miércoles 09/12/2026 en la biblioteca**, los cuatro juntos. Cada sesión tuvo **4 turnos de 20 minutos** con dos parejas trabajando a la vez. Para que todos trabajásemos con todos, cambiamos de pareja cada dos turnos y recorrimos las tres combinaciones posibles de parejas.

En cada pareja, el **piloto** escribía el código en su ordenador y hacía los commits, y el **copiloto** revisaba lo que se escribía, preguntaba por las decisiones y avisaba de los errores. Por eso cada commit de la sesión aparece con el nombre de quien era piloto en ese momento.

### Sesión 1 · 09/12/2026, 13:30 – 14:50 (80 minutos)

| Turnos | Pareja A | Pareja B |
|---|---|---|
| 1 y 2 (13:30 – 14:10) | Iker (piloto) · Óscar (copiloto) | Àlex (piloto) · Nicole (copiloto) |
| 3 y 4 (14:10 – 14:50) | Iker (piloto) · Nicole (copiloto) | Àlex (piloto) · Óscar (copiloto) |

**Qué se hizo:**
- **Iker · 012 Gestionar mis etiquetas (servicio):** tests 1 a 13 con TDD, desde crear una etiqueta en memoria hasta guardarla, listarla, modificarla, borrarla y validar que el nombre no esté vacío ni repetido. Los copilotos insistieron en comprobar los casos de error (usuario inexistente, nombre repetido) antes de dar por buena cada funcionalidad.
- **Àlex · 006 IA generativa de tareas (servicio):** generación de tareas y subtareas desde lenguaje natural, limpieza de prefijos en el título, títulos largos acotados a 80 caracteres y tests de la API externa con `MockRestServiceServer`. Durante la revisión salieron mejoras de seguridad y de timeouts que se aplicaron en el refactor final.

### Sesión 2 · 09/12/2026, 16:40 – 18:00 (80 minutos)

| Turnos | Pareja A | Pareja B |
|---|---|---|
| 1 a 4 (16:40 – 18:00) | Àlex · Iker (se turnan de piloto) | Nicole (piloto) · Óscar (copiloto) |

**Qué se hizo:**
- **Àlex · 006 IA generativa (vista y controller):** endpoint para crear tareas con IA, formulario en el listado de tareas, configuración del modelo y de la API key.
- **Iker · 013 Etiquetar una tarea:** relación entre tareas y etiquetas, asignar y quitar etiquetas y borrar etiquetas que ya están en tareas.
- **Nicole · 007 Tareas de equipo:** test del título demasiado largo, refactor del `hashCode` de `TareaEquipo` y la sección «Tareas del equipo» en la página de detalle del equipo.

### Conclusiones

- **El copiloto detecta errores que el piloto no ve**, sobre todo casos límite y excepciones que faltaban por probar.
- **Trabajar con todos** sirvió para que cada uno conociera el código de los demás, lo que después ayudó en las revisiones de los PRs.
- **Cambiar de rol cada 20 minutos** cuesta al principio, porque hay que explicar en qué punto está el código, pero obliga a que el piloto vaya explicando lo que hace.

## Retrospectiva del sprint

- **Fecha:** 12/12/2026
- **Lugar:** clase de prácticas
- **Duración:** 20 minutos
- **Participantes:** Àlex, Iker, Óscar y Nicole

Repasamos el sprint entre los cuatro: cada uno comentó qué le había funcionado y qué le había costado, y acordamos qué cambiar en lo que queda de práctica.

### Qué ha funcionado bien

- **TDD con un commit por ciclo.** Nos obligó a pensar primero en las condiciones de satisfacción y deja en el historial cómo se construyó cada funcionalidad.
- **Las revisiones de código han servido.** Varias revisiones encontraron fallos reales antes de llegar a `develop`, por ejemplo tests rotos en la historia de la IA y un guardado a medias al editar las etiquetas de una tarea.
- **GitHub Actions en todos los PRs.** Ningún PR se ha fusionado con los tests en rojo.
- **Dividir cada historia en un issue de servicio y otro de vista.** Los PRs son más pequeños y se revisan antes.
- **Reparto por temas** (trabajo en equipo, etiquetas, planificación, tareas personales). Cada uno ha podido avanzar sin pisar el código de los demás.

### Qué ha funcionado regular y hay que mejorar

- **El script de migración se quedó atrás.** Hasta el 11/12 solo tenía la columna de prioridad; faltaban casi todos los cambios del sprint y la 1.4.0 no habría arrancado en producción. Lo mismo nos pasó con `completada` en la 1.3.0.
- **Algunos PRs se fusionaron sin aprobación.** Saltarse la revisión es justo lo que permite que pasen errores.
- **Las pruebas manuales se acumularon en «En prueba».** Varias historias estuvieron días esperando a que alguien las probara con PostgreSQL.
- **No todas las historias tenían Google Doc** antes de empezar a desarrollarlas, y las etiquetas de puntos no siempre se pusieron al crear la tarjeta.
- **Las revisiones a veces tardaban** y bloqueaban al que tenía que seguir con el siguiente issue de su historia.
- **Conflictos al fusionar** cuando dos historias tocaban la misma página o el mismo servicio.

### Acciones acordadas

1. **Cada PR que cambie el modelo actualiza también `sql/schema-1.3.0-1.4.0.sql`.** Quien lo revisa lo comprueba.
2. **Nadie fusiona un PR sin al menos una aprobación**, aunque los tests estén en verde.
3. **Cuando una historia llega a «En prueba», otro miembro la prueba en uno o dos días** y la pasa a *Terminadas* o abre un issue de bug.
4. **Google Doc y puntos antes de pasar una historia a «En marcha».**
5. **Revisar los PRs en cuanto se pide la revisión** y avisar por el grupo cuando uno bloquea a otro.
6. **Traer `develop` a la rama antes de abrir el PR** para resolver los conflictos en local.

## Release 1.4.0

- **Script de migración:** `sql/schema-1.3.0-1.4.0.sql`
- **Esquema de la nueva versión:** _pendiente_ (`sql/schema-1.4.0.sql`)
- **Copia de seguridad antes de migrar:** _pendiente_
- **Copia de seguridad después de migrar y probar:** _pendiente_
- **Imagen Docker:** _pendiente_ (`nicoleepeiro/mads-todolist-equipo10:1.4.0`)
