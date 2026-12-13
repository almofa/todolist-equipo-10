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

Dos sesiones, cada una con 4 turnos de 20 minutos.

### Sesión 1

- **Fecha:** _pendiente_
- **Duración:** _pendiente_
- **Participantes:** _pendiente_
- **Issue / historia trabajada:** _pendiente_

| Turno | Piloto | Copiloto | Qué se hizo |
|---|---|---|---|
| 1 (20 min) | | | |
| 2 (20 min) | | | |
| 3 (20 min) | | | |
| 4 (20 min) | | | |

**Desarrollo y conclusiones:** _pendiente_

### Sesión 2

- **Fecha:** _pendiente_
- **Duración:** _pendiente_
- **Participantes:** _pendiente_
- **Issue / historia trabajada:** _pendiente_

| Turno | Piloto | Copiloto | Qué se hizo |
|---|---|---|---|
| 1 (20 min) | | | |
| 2 (20 min) | | | |
| 3 (20 min) | | | |
| 4 (20 min) | | | |

**Desarrollo y conclusiones:** _pendiente_

## Retrospectiva del sprint

- **Fecha:** _pendiente_
- **Duración:** _pendiente_
- **Participantes:** _pendiente_

### Qué ha funcionado bien

- _pendiente_

### Qué ha funcionado regular y hay que mejorar

- _pendiente_

### Acciones para el próximo sprint

- _pendiente_

## Release 1.4.0

- **Script de migración:** `sql/schema-1.3.0-1.4.0.sql`
- **Esquema de la nueva versión:** _pendiente_ (`sql/schema-1.4.0.sql`)
- **Copia de seguridad antes de migrar:** _pendiente_
- **Copia de seguridad después de migrar y probar:** _pendiente_
- **Imagen Docker:** _pendiente_ (`nicoleepeiro/mads-todolist-equipo10:1.4.0`)
