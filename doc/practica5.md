# Práctica 5 · Iteraciones Scrum

Equipo 10: Àlex Morell, Iker Roig, Óscar y Nicole Manresa.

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
| 017 Roles en el equipo: colaboradores | Nicole | 1 |
| 012 Gestionar mis etiquetas | Iker | 2 |
| 013 Etiquetar una tarea | Iker | 1 |
| 014 Filtrar tareas por etiqueta | Iker | 1 |
| 015 Tareas vencidas resaltadas | Iker | 1 |
| Progreso de las tareas con porcentaje y colores | Óscar | 2 |
| Líder de equipo | Óscar | 2 |
| Crear subtareas | Óscar | 2 |
| Crear calendario para tareas | Óscar | 2 |
| Listar estadísticas del progreso de tareas | Óscar | 2 |

## Metodología

Hemos seguido el flujo de trabajo de la práctica 4, organizado como un sprint de Scrum:

1. **Backlog del producto en Trello.** Cada historia de usuario es una tarjeta con título, descripción, detalles, condiciones de satisfacción y una etiqueta con su tamaño (1 o 2 puntos). Las tarjetas pasan por las columnas *Backlog → Seleccionadas → En marcha → En prueba → Terminadas*.
2. **Backlog del sprint en GitHub.** Cada historia se divide en uno o más issues, normalmente uno para el servicio y otro para la vista y el controller. Los issues llevan la etiqueta de su historia y pasan por *Sprint backlog → In progress → In pull request → Done*.
3. **Una rama por issue** creada desde `develop`, con nombres como `feature/009-tablero-equipo-service`.
4. **TDD.** Cada funcionalidad se desarrolla con ciclos de test en rojo → código en verde → refactor, con un commit por ciclo (`Primer test - …`, `Refactor - …`).
5. **Pull request a `develop`** con al menos una aprobación de otro miembro del equipo. GitHub Actions lanza los tests en cada PR.
6. **Prueba manual.** Cuando todos los PRs de una historia están en `develop`, la tarjeta pasa a *En prueba* con un enlace al commit. Otro miembro comprueba sus condiciones de satisfacción con PostgreSQL y la pasa a *Terminadas*.
7. **Migración de la base de datos.** Cada historia que cambia el modelo añade sus cambios a `sql/schema-1.3.0-1.4.0.sql`, para que la release no tenga que hacerlo todo al final.

## Nuevas funcionalidades

### Trabajo en equipo (Nicole)

Hasta ahora los equipos solo tenían miembros. Estas historias los convierten en un espacio de trabajo compartido.

| Historia | Qué puede hacer el usuario |
|---|---|
| **007 Tareas de equipo** | Cada equipo tiene sus propias tareas, que ven todos sus miembros: crearlas, completarlas o reabrirlas (✓ / ↺) y borrarlas. Quien no es miembro no las ve. |
| **008 Asignar tareas de equipo a miembros** | El líder asigna cada tarea a un miembro. Cada usuario ve sus tareas resaltadas («★ Asignada a ti») y tiene la página **Mis tareas de equipo**, agrupadas por equipo. |
| **009 Tablero Kanban del equipo** | Tablero con las columnas *Pendiente*, *En curso* y *Hecha*. Las tarjetas se arrastran entre columnas y el cambio lo ven todos los miembros. Mover a *Hecha* completa la tarea. |
| **010 Comentarios en tareas de equipo** | Página de detalle de cada tarea con una conversación entre los miembros. En la página del equipo, cada tarea muestra cuántos comentarios tiene (💬). |
| **011 Actividad del equipo** | Sección «Actividad reciente» en la página del equipo: quién creó, completó, movió, asignó, comentó o borró cada tarea y cuándo. |
| **017 Roles en el equipo: colaboradores** | La lista de miembros muestra el rol de cada uno (Líder, Colaborador o Miembro). El líder puede nombrar colaboradores y quitarles el rol, y los colaboradores también pueden asignar las tareas del equipo. |

**Decisiones técnicas:**
- Entidades nuevas `TareaEquipo`, `ComentarioTareaEquipo` y `ActividadEquipo`, separadas de las tareas personales.
- En la 017 los colaboradores son una relación `@ManyToMany` de `Equipo` con `Usuario` (tabla `equipo_colaboradores`). Un colaborador deja de serlo si sale del equipo o pasa a ser el líder, para que nadie tenga los dos roles a la vez.
- Las relaciones usan `cascade = REMOVE`: al borrar un equipo se borran sus tareas, comentarios y actividad, sin errores de clave ajena.
- En la 009 una tarea tiene `estado` (columna del tablero) y `completada` (de la 007). El servicio los mantiene sincronizados: *Hecha* ⇔ completada.
- La actividad guarda el título de la tarea como texto, para que el historial se conserve aunque la tarea se borre.
- Todos los permisos (miembro, líder, colaborador) se comprueban en el servicio, no solo en la vista.

### Tareas personales (Àlex)

| Historia | Qué puede hacer el usuario |
|---|---|
| **004 Prioridad en las tareas** | Dar prioridad (alta, media o baja) a cada tarea y filtrar por ella. |
| **005 Dificultad de las tareas** | Indicar la dificultad de cada tarea y filtrar por ella. |
| **006 IA generativa de tareas** | Generar tareas automáticamente con IA. |
| **016 Papelera de reciclaje** | Las tareas borradas van a una papelera, desde donde se pueden recuperar o borrar definitivamente. |

**Decisiones técnicas:**
- La prioridad y la dificultad son columnas de `tareas` con valor por defecto `MEDIA`, para que las tareas que ya existían en producción sigan siendo válidas tras la migración.
- La papelera es un **borrado lógico**: borrar una tarea solo marca `eliminada = true` y guarda `fecha_eliminacion`. Restaurarla desmarca el campo, y solo «Vaciar papelera» la borra de verdad. Los listados normales ignoran las tareas eliminadas.
- La IA (`GeneradorTareasIAService`) llama a una API externa con `RestTemplate`. El proveedor (Gemini u OpenAI) se detecta por el prefijo de la clave de API, y si la API falla o no hay clave se usa un analizador local, así que la funcionalidad nunca deja de responder.

### Etiquetas (Iker)

| Historia | Qué puede hacer el usuario |
|---|---|
| **012 Gestionar mis etiquetas** | Crear, editar y borrar etiquetas propias con nombre y color. |
| **013 Etiquetar una tarea** | Poner una o varias etiquetas a cada tarea y verlas en el listado. |
| **014 Filtrar tareas por etiqueta** | Filtrar el listado por etiqueta, combinándolo con los demás filtros. |
| **015 Tareas vencidas resaltadas** | Las tareas pendientes con la fecha límite pasada se resaltan como «Vencida». |

**Decisiones técnicas:**
- Entidad nueva `Etiqueta`, que pertenece a un usuario (cada uno tiene las suyas). La relación con las tareas es `@ManyToMany` con la tabla `tarea_etiqueta`, porque una tarea puede tener varias etiquetas y una etiqueta, varias tareas.
- Al borrar una etiqueta, antes se quita de todas sus tareas, para que no falle la clave ajena.
- El filtro por etiqueta se añadió al método de filtrado que ya existía, así que se combina con los filtros de estado, prioridad y dificultad.
- «Vencida» no se guarda en la base de datos: lo calcula `Tarea.isVencida()` comparando la fecha de fin con la de hoy, y una tarea completada nunca está vencida.

### Planificación y líder de equipo (Óscar)

| Historia | Qué puede hacer el usuario |
|---|---|
| **Progreso de las tareas** | Indicar el porcentaje de avance de cada tarea, que se muestra con un color según lo avanzada que está. |
| **Líder de equipo** | Cada equipo tiene un líder, y se puede elegir o transferir quién lo es. |
| **Crear subtareas** | Dividir una tarea en subtareas y ver su progreso. |
| **Crear calendario para tareas** | Ver las tareas en un calendario según su fecha de creación y de fin. |
| **Listar estadísticas** | Ver estadísticas del progreso: total, realizadas, pendientes y progreso medio. |

**Decisiones técnicas:**
- El progreso es una columna de `tareas` con valor entre 0 y 100. El propio modelo lo limita a ese rango.
- Entidad nueva `Subtarea`, unida a su tarea con `cascade = ALL` y `orphanRemoval`. Si una tarea tiene subtareas, su progreso se calcula solo a partir de las completadas, y al llegar al 100 % la tarea se marca como completada.
- El líder es una relación `@ManyToOne` de `Equipo` con `Usuario` (columna `lider_id`). Solo el líder actual puede transferir el liderazgo, y si sale del equipo pasa a otro miembro.
- El calendario usa las fechas de inicio y de fin de cada tarea: una tarea aparece en todos los días entre las dos.
- Las estadísticas se calculan en el servicio a partir de las tareas del usuario, sin guardar nada nuevo en la base de datos.

## Mejoras técnicas

Además de las historias de usuario, durante el sprint hicimos estas mejoras:

- **Script de migración 1.3.0 → 1.4.0 completo (#88).** El script solo tenía la columna de prioridad. Se completó con todos los cambios del modelo del sprint (dificultad, progreso, fechas, papelera, líder de equipo, subtareas, etiquetas y tareas de equipo), generándolos con Hibernate sobre PostgreSQL, y se probó aplicándolo al backup de la versión 1.3.0 y arrancando la aplicación con el perfil `postgres-prod`. Después, cada historia que cambió el modelo añadió sus cambios al script en su propio PR.
- **Menú de usuario en «Editar tarea» y «Cambiar contraseña» (#108).** El menú superior aparecía como si no hubiera sesión iniciada porque esas vistas no recibían el usuario. Se detectó al probar a mano las historias en *En prueba* y se corrigió con TDD.
- **Estilo de la interfaz unificado (#110).** Hoja de estilos común `static/css/app.css` para todas las páginas, con los estilos de los tableros Kanban que antes estaban repetidos en cada plantilla. También se cambiaron las clases de Bootstrap 5 por las de Bootstrap 4, que es la versión que usa el proyecto (por ejemplo, el botón de cerrar de las alertas no funcionaba).

## Integración continua y tests

- Cada PR a `develop` lanza en GitHub Actions los tests con H2 y con PostgreSQL.
- Al final del sprint el proyecto tiene **352 tests** automáticos.
- Ningún PR se ha fusionado con los tests en rojo.

## Evolución de los tableros

Capturas de los dos tableros en distintos momentos del sprint.

### Tablero Trello

| # | Fecha | Captura |
|---|---|---|
| 1 | 03/12/2026 | ![Trello 03/12/2026](semana_1.png) |
| 2 | 10/12/2026 | ![Trello 10/12/2026](trello_2026-12-10.png) |
| 3 | 11/12/2026 | ![Trello 11/12/2026](semana_2.png) |
| 4 | 13/12/2026 | ![Trello 13/12/2026](trello_2026-12-13.jpg) |

### Tablero GitHub

| # | Fecha | Captura |
|---|---|---|
| 1 | 10/12/2026 | ![GitHub 10/12/2026](github_2026-12-10.png) |
| 2 | 13/12/2026 | ![GitHub 13/12/2026](github_2026-12-13.jpg) |
| 3 | 13/12/2026 (noche, sprint terminado: todo en *Done*) | ![GitHub 13/12/2026 sprint terminado](github_2026-12-13-final.jpg) |

## Sesiones de pair programming

Hicimos dos sesiones en la **biblioteca**, los cuatro juntos. Cada sesión tuvo **4 turnos de 20 minutos** con dos parejas trabajando a la vez. Para que todos trabajásemos con todos, fuimos cambiando de pareja y recorrimos las tres combinaciones posibles.

En cada pareja, el **piloto** escribía el código y el **copiloto** revisaba lo que se escribía, preguntaba por las decisiones y avisaba de los errores. Los roles se intercambiaban en cada turno, y el piloto trabajaba en su propia historia.

### Sesión 1 · lunes 07/12/2026 por la mañana (80 minutos)

| Turnos | Pareja A | Pareja B |
|---|---|---|
| 1 y 2 | Iker · Óscar | Àlex · Nicole |
| 3 y 4 | Iker · Nicole | Àlex · Óscar |

**Qué se hizo:**
- **Iker · 012 Gestionar mis etiquetas (servicio):** crear, listar, modificar y borrar etiquetas con TDD. Los copilotos insistieron en probar los casos de error (usuario inexistente, nombre vacío o repetido).
- **Àlex · 006 IA generativa de tareas (servicio):** generar tareas y subtareas a partir de un texto y limpiar el título generado.
- **Óscar · Crear subtareas:** añadir subtareas a una tarea y calcular su progreso.
- **Nicole · 007 Tareas de equipo (servicio):** entidad `TareaEquipo`, crear y listar las tareas de un equipo y comprobar que solo los miembros pueden verlas.

### Sesión 2 · miércoles 09/12/2026 por la tarde (80 minutos)

| Turnos | Pareja A | Pareja B |
|---|---|---|
| 1 a 4 | Àlex · Iker | Nicole · Óscar |

**Qué se hizo:**
- **Àlex · 006 IA generativa (vista y controller):** formulario para crear tareas con IA desde el listado de tareas y configuración de la API key.
- **Iker · 013 Etiquetar una tarea:** asignar y quitar etiquetas a una tarea y borrar etiquetas que ya están en tareas.
- **Óscar · Crear subtareas:** continuación de la sesión anterior.
- **Nicole · 007 Tareas de equipo (vista):** la sección «Tareas del equipo» en la página de detalle del equipo.

### Conclusiones

- **El copiloto detecta errores que el piloto no ve**, sobre todo casos límite y excepciones que faltaban por probar.
- **Trabajar con todos** sirvió para que cada uno conociera el código de los demás, lo que después ayudó en las revisiones de los PRs.
- **Cambiar de rol cada 20 minutos** cuesta al principio, porque hay que explicar en qué punto está el código, pero obliga a que el piloto vaya explicando lo que hace.

## Retrospectiva del sprint

- **Fecha:** 11/12/2026
- **Lugar:** sala de estudio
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
- **Las revisiones a veces tardaban** y bloqueaban al que tenía que seguir con el siguiente issue de su historia.
- **Conflictos al fusionar** cuando dos historias tocaban la misma página o el mismo servicio.

### Acciones acordadas

1. **Cada PR que cambie el modelo actualiza también `sql/schema-1.3.0-1.4.0.sql`.** Quien lo revisa lo comprueba.
2. **Nadie fusiona un PR sin al menos una aprobación**, aunque los tests estén en verde.
3. **Cuando una historia llega a «En prueba», otro miembro la prueba en uno o dos días** y la pasa a *Terminadas* o abre un issue de bug.
4. **Revisar los PRs en cuanto se pide la revisión** y avisar por el grupo cuando uno bloquea a otro.
5. **Traer `develop` a la rama antes de abrir el PR** para resolver los conflictos en local.

## Release 1.4.0

La versión 1.4.0 se ha publicado con el mismo flujo que la 1.3.0:

1. **Rama `release-1.4.0`** creada desde `develop`, con la versión 1.4.0 en el `pom.xml` y en la página «Acerca de».
2. **Esquema de la nueva versión** generado por Hibernate sobre PostgreSQL: `sql/schema-1.4.0.sql`.
3. **Puesta en producción:**
   1. Copia de seguridad de la base de datos de producción **antes** de migrar: `sql/backup-1.4.0-antes.sql`.
   2. Aplicación del script de migración `sql/schema-1.3.0-1.4.0.sql`.
   3. Arranque de la versión 1.4.0 con el perfil `postgres-prod` (Hibernate en modo `validate`, que comprueba que el esquema coincide con el modelo) y prueba de las funcionalidades nuevas añadiendo datos.
   4. Copia de seguridad **después** de migrar y probar: `sql/backup-1.4.0-despues.sql`.
4. **Pull request de `release-1.4.0` a `main`**, etiqueta `1.4.0` y release en GitHub. Después, `main` se vuelve a integrar en `develop`.
5. **Imagen Docker** publicada en Docker Hub: `nicoleepeiro/mads-todolist-equipo10:1.4.0`.
