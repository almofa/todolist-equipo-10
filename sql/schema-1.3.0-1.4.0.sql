-- Migración del esquema de la versión 1.3.0 a la 1.4.0
--
-- Se aplica sobre una base de datos con el esquema 1.3.0:
--   psql -U mads mads < /mi-host/sql/schema-1.3.0-1.4.0.sql
-- Las columnas NOT NULL que se añaden a tablas que ya tienen datos llevan
-- un valor por defecto, para que las filas existentes queden con un valor válido.
-- Todo va en una transacción: si falla una sentencia no se aplica ningún cambio.

BEGIN;

-- ===== Tareas: prioridad (004), dificultad (005), progreso y fechas (calendario) =====

ALTER TABLE public.tareas ADD COLUMN prioridad character varying(255) NOT NULL DEFAULT 'MEDIA';
ALTER TABLE public.tareas ADD COLUMN dificultad character varying(255) NOT NULL DEFAULT 'MEDIA';
ALTER TABLE public.tareas ADD COLUMN progreso integer NOT NULL DEFAULT 0;
ALTER TABLE public.tareas ADD COLUMN fecha_inicio date;
ALTER TABLE public.tareas ADD COLUMN fecha_fin date;

-- ===== Tareas: papelera de reciclaje (016) =====

ALTER TABLE public.tareas ADD COLUMN eliminada boolean NOT NULL DEFAULT false;
ALTER TABLE public.tareas ADD COLUMN fecha_eliminacion timestamp without time zone;

-- ===== Equipos: líder del equipo =====

ALTER TABLE public.equipos ADD COLUMN lider_id bigint;
ALTER TABLE ONLY public.equipos
    ADD CONSTRAINT fksap9p5m4dv9oarw67xmsarngp FOREIGN KEY (lider_id) REFERENCES public.usuarios(id);

-- ===== Subtareas =====

CREATE TABLE public.subtareas (
    id bigint NOT NULL,
    completada boolean DEFAULT false NOT NULL,
    titulo character varying(255) NOT NULL,
    tarea_id bigint NOT NULL
);
CREATE SEQUENCE public.subtareas_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.subtareas_id_seq OWNED BY public.subtareas.id;
ALTER TABLE ONLY public.subtareas ALTER COLUMN id SET DEFAULT nextval('public.subtareas_id_seq'::regclass);
ALTER TABLE ONLY public.subtareas
    ADD CONSTRAINT subtareas_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.subtareas
    ADD CONSTRAINT fklcwneak7ckdpnub8lgxv2ehk7 FOREIGN KEY (tarea_id) REFERENCES public.tareas(id);

-- ===== Etiquetas (012) y etiquetas de cada tarea (013) =====

CREATE TABLE public.etiquetas (
    id bigint NOT NULL,
    color character varying(255) NOT NULL,
    nombre character varying(255) NOT NULL,
    usuario_id bigint NOT NULL
);
CREATE SEQUENCE public.etiquetas_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.etiquetas_id_seq OWNED BY public.etiquetas.id;
ALTER TABLE ONLY public.etiquetas ALTER COLUMN id SET DEFAULT nextval('public.etiquetas_id_seq'::regclass);
ALTER TABLE ONLY public.etiquetas
    ADD CONSTRAINT etiquetas_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.etiquetas
    ADD CONSTRAINT fkf8j96vlum3mik1dlhlbe8bi40 FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);

CREATE TABLE public.tarea_etiqueta (
    tarea_id bigint NOT NULL,
    etiqueta_id bigint NOT NULL
);
ALTER TABLE ONLY public.tarea_etiqueta
    ADD CONSTRAINT tarea_etiqueta_pkey PRIMARY KEY (tarea_id, etiqueta_id);
ALTER TABLE ONLY public.tarea_etiqueta
    ADD CONSTRAINT fk5sx3ktoaod8s9x8iofbn5mbr3 FOREIGN KEY (etiqueta_id) REFERENCES public.etiquetas(id);
ALTER TABLE ONLY public.tarea_etiqueta
    ADD CONSTRAINT fkkwt3iaarfhys9d7ebsk14suyj FOREIGN KEY (tarea_id) REFERENCES public.tareas(id);

-- ===== Tareas de equipo (007), su asignación a un miembro (008) y su columna del tablero (009) =====

CREATE TABLE public.tareas_equipo (
    id bigint NOT NULL,
    completada boolean NOT NULL,
    estado character varying(255) DEFAULT 'PENDIENTE'::character varying NOT NULL,
    titulo character varying(255) NOT NULL,
    asignado_id bigint,
    creador_id bigint NOT NULL,
    equipo_id bigint NOT NULL
);
CREATE SEQUENCE public.tareas_equipo_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.tareas_equipo_id_seq OWNED BY public.tareas_equipo.id;
ALTER TABLE ONLY public.tareas_equipo ALTER COLUMN id SET DEFAULT nextval('public.tareas_equipo_id_seq'::regclass);
ALTER TABLE ONLY public.tareas_equipo
    ADD CONSTRAINT tareas_equipo_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.tareas_equipo
    ADD CONSTRAINT fk14bkf4a88v5sr2n5l8f78dpsh FOREIGN KEY (asignado_id) REFERENCES public.usuarios(id);
ALTER TABLE ONLY public.tareas_equipo
    ADD CONSTRAINT fk7ym0sl5eh0d8vad63pjtroar7 FOREIGN KEY (creador_id) REFERENCES public.usuarios(id);
ALTER TABLE ONLY public.tareas_equipo
    ADD CONSTRAINT fkben4vk8059uxi9jhn90gxe16h FOREIGN KEY (equipo_id) REFERENCES public.equipos(id);

-- ===== Comentarios en las tareas de equipo (010) =====

CREATE TABLE public.comentarios_tarea_equipo (
    id bigint NOT NULL,
    fecha timestamp without time zone NOT NULL,
    texto character varying(500) NOT NULL,
    autor_id bigint NOT NULL,
    tarea_id bigint NOT NULL
);
CREATE SEQUENCE public.comentarios_tarea_equipo_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.comentarios_tarea_equipo_id_seq OWNED BY public.comentarios_tarea_equipo.id;
ALTER TABLE ONLY public.comentarios_tarea_equipo ALTER COLUMN id SET DEFAULT nextval('public.comentarios_tarea_equipo_id_seq'::regclass);
ALTER TABLE ONLY public.comentarios_tarea_equipo
    ADD CONSTRAINT comentarios_tarea_equipo_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.comentarios_tarea_equipo
    ADD CONSTRAINT fk7tdpcg89s2ps7ka97dljv11of FOREIGN KEY (autor_id) REFERENCES public.usuarios(id);
ALTER TABLE ONLY public.comentarios_tarea_equipo
    ADD CONSTRAINT fksmetxcx0mtkvix7mk7ce6xdnl FOREIGN KEY (tarea_id) REFERENCES public.tareas_equipo(id);

-- ===== Actividad reciente del equipo (011) =====

CREATE TABLE public.actividades_equipo (
    id bigint NOT NULL,
    descripcion character varying(600) NOT NULL,
    fecha timestamp without time zone NOT NULL,
    autor_id bigint NOT NULL,
    equipo_id bigint NOT NULL
);
CREATE SEQUENCE public.actividades_equipo_id_seq START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;
ALTER SEQUENCE public.actividades_equipo_id_seq OWNED BY public.actividades_equipo.id;
ALTER TABLE ONLY public.actividades_equipo ALTER COLUMN id SET DEFAULT nextval('public.actividades_equipo_id_seq'::regclass);
ALTER TABLE ONLY public.actividades_equipo
    ADD CONSTRAINT actividades_equipo_pkey PRIMARY KEY (id);
ALTER TABLE ONLY public.actividades_equipo
    ADD CONSTRAINT fkfgbt401yf9o7oe5al3fk3nyu5 FOREIGN KEY (autor_id) REFERENCES public.usuarios(id);
ALTER TABLE ONLY public.actividades_equipo
    ADD CONSTRAINT fks3i419l587cpms15441cm43to FOREIGN KEY (equipo_id) REFERENCES public.equipos(id);

-- ===== 017 Roles en el equipo: colaboradores de cada equipo =====
CREATE TABLE public.equipo_colaboradores (
    equipo_id bigint NOT NULL,
    usuario_id bigint NOT NULL
);
ALTER TABLE public.equipo_colaboradores OWNER TO mads;
ALTER TABLE ONLY public.equipo_colaboradores
    ADD CONSTRAINT equipo_colaboradores_pkey PRIMARY KEY (equipo_id, usuario_id);
ALTER TABLE ONLY public.equipo_colaboradores
    ADD CONSTRAINT fk8ksw1utaatv17jxe0xbg6imky FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);
ALTER TABLE ONLY public.equipo_colaboradores
    ADD CONSTRAINT fkhsjidlwfl7uo94y6h86cexbcc FOREIGN KEY (equipo_id) REFERENCES public.equipos(id);

COMMIT;
