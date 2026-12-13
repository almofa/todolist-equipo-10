--
-- PostgreSQL database dump
--

\restrict Hhwam7heVr7QSadOS8hhnKuO4hZEcGwKH0hyA86wtvTy2VDWO1jaIOWKrJd1gDo

-- Dumped from database version 13.23 (Debian 13.23-1.pgdg13+1)
-- Dumped by pg_dump version 13.23 (Debian 13.23-1.pgdg13+1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: actividades_equipo; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.actividades_equipo (
    id bigint NOT NULL,
    descripcion character varying(600) NOT NULL,
    fecha timestamp without time zone NOT NULL,
    autor_id bigint NOT NULL,
    equipo_id bigint NOT NULL
);


ALTER TABLE public.actividades_equipo OWNER TO mads;

--
-- Name: actividades_equipo_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.actividades_equipo_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.actividades_equipo_id_seq OWNER TO mads;

--
-- Name: actividades_equipo_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.actividades_equipo_id_seq OWNED BY public.actividades_equipo.id;


--
-- Name: comentarios_tarea_equipo; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.comentarios_tarea_equipo (
    id bigint NOT NULL,
    fecha timestamp without time zone NOT NULL,
    texto character varying(500) NOT NULL,
    autor_id bigint NOT NULL,
    tarea_id bigint NOT NULL
);


ALTER TABLE public.comentarios_tarea_equipo OWNER TO mads;

--
-- Name: comentarios_tarea_equipo_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.comentarios_tarea_equipo_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.comentarios_tarea_equipo_id_seq OWNER TO mads;

--
-- Name: comentarios_tarea_equipo_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.comentarios_tarea_equipo_id_seq OWNED BY public.comentarios_tarea_equipo.id;


--
-- Name: equipo_colaboradores; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.equipo_colaboradores (
    equipo_id bigint NOT NULL,
    usuario_id bigint NOT NULL
);


ALTER TABLE public.equipo_colaboradores OWNER TO mads;

--
-- Name: equipo_usuario; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.equipo_usuario (
    fk_equipo bigint NOT NULL,
    fk_usuario bigint NOT NULL
);


ALTER TABLE public.equipo_usuario OWNER TO mads;

--
-- Name: equipos; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.equipos (
    id bigint NOT NULL,
    nombre character varying(255),
    descripcion character varying(255),
    lider_id bigint
);


ALTER TABLE public.equipos OWNER TO mads;

--
-- Name: equipos_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.equipos_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.equipos_id_seq OWNER TO mads;

--
-- Name: equipos_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.equipos_id_seq OWNED BY public.equipos.id;


--
-- Name: etiquetas; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.etiquetas (
    id bigint NOT NULL,
    color character varying(255) NOT NULL,
    nombre character varying(255) NOT NULL,
    usuario_id bigint NOT NULL
);


ALTER TABLE public.etiquetas OWNER TO mads;

--
-- Name: etiquetas_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.etiquetas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.etiquetas_id_seq OWNER TO mads;

--
-- Name: etiquetas_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.etiquetas_id_seq OWNED BY public.etiquetas.id;


--
-- Name: subtareas; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.subtareas (
    id bigint NOT NULL,
    completada boolean DEFAULT false NOT NULL,
    titulo character varying(255) NOT NULL,
    tarea_id bigint NOT NULL
);


ALTER TABLE public.subtareas OWNER TO mads;

--
-- Name: subtareas_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.subtareas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.subtareas_id_seq OWNER TO mads;

--
-- Name: subtareas_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.subtareas_id_seq OWNED BY public.subtareas.id;


--
-- Name: tarea_etiqueta; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.tarea_etiqueta (
    tarea_id bigint NOT NULL,
    etiqueta_id bigint NOT NULL
);


ALTER TABLE public.tarea_etiqueta OWNER TO mads;

--
-- Name: tareas; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.tareas (
    id bigint NOT NULL,
    titulo character varying(255) NOT NULL,
    usuario_id bigint NOT NULL,
    completada boolean DEFAULT false NOT NULL,
    prioridad character varying(255) DEFAULT 'MEDIA'::character varying NOT NULL,
    dificultad character varying(255) DEFAULT 'MEDIA'::character varying NOT NULL,
    progreso integer DEFAULT 0 NOT NULL,
    fecha_inicio date,
    fecha_fin date,
    eliminada boolean DEFAULT false NOT NULL,
    fecha_eliminacion timestamp without time zone
);


ALTER TABLE public.tareas OWNER TO mads;

--
-- Name: tareas_equipo; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.tareas_equipo (
    id bigint NOT NULL,
    completada boolean NOT NULL,
    estado character varying(255) DEFAULT 'PENDIENTE'::character varying NOT NULL,
    titulo character varying(255) NOT NULL,
    asignado_id bigint,
    creador_id bigint NOT NULL,
    equipo_id bigint NOT NULL
);


ALTER TABLE public.tareas_equipo OWNER TO mads;

--
-- Name: tareas_equipo_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.tareas_equipo_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.tareas_equipo_id_seq OWNER TO mads;

--
-- Name: tareas_equipo_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.tareas_equipo_id_seq OWNED BY public.tareas_equipo.id;


--
-- Name: tareas_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.tareas_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.tareas_id_seq OWNER TO mads;

--
-- Name: tareas_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.tareas_id_seq OWNED BY public.tareas.id;


--
-- Name: usuarios; Type: TABLE; Schema: public; Owner: mads
--

CREATE TABLE public.usuarios (
    id bigint NOT NULL,
    admin boolean,
    bloqueado boolean,
    email character varying(255) NOT NULL,
    fecha_nacimiento date,
    nombre character varying(255),
    password character varying(255),
    descripcion character varying(255)
);


ALTER TABLE public.usuarios OWNER TO mads;

--
-- Name: usuarios_id_seq; Type: SEQUENCE; Schema: public; Owner: mads
--

CREATE SEQUENCE public.usuarios_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER TABLE public.usuarios_id_seq OWNER TO mads;

--
-- Name: usuarios_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: mads
--

ALTER SEQUENCE public.usuarios_id_seq OWNED BY public.usuarios.id;


--
-- Name: actividades_equipo id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.actividades_equipo ALTER COLUMN id SET DEFAULT nextval('public.actividades_equipo_id_seq'::regclass);


--
-- Name: comentarios_tarea_equipo id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios_tarea_equipo ALTER COLUMN id SET DEFAULT nextval('public.comentarios_tarea_equipo_id_seq'::regclass);


--
-- Name: equipos id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos ALTER COLUMN id SET DEFAULT nextval('public.equipos_id_seq'::regclass);


--
-- Name: etiquetas id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.etiquetas ALTER COLUMN id SET DEFAULT nextval('public.etiquetas_id_seq'::regclass);


--
-- Name: subtareas id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.subtareas ALTER COLUMN id SET DEFAULT nextval('public.subtareas_id_seq'::regclass);


--
-- Name: tareas id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas ALTER COLUMN id SET DEFAULT nextval('public.tareas_id_seq'::regclass);


--
-- Name: tareas_equipo id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas_equipo ALTER COLUMN id SET DEFAULT nextval('public.tareas_equipo_id_seq'::regclass);


--
-- Name: usuarios id; Type: DEFAULT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.usuarios ALTER COLUMN id SET DEFAULT nextval('public.usuarios_id_seq'::regclass);


--
-- Data for Name: actividades_equipo; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.actividades_equipo (id, descripcion, fecha, autor_id, equipo_id) FROM stdin;
1	creó la tarea «Release 1.4.0»	2026-12-13 22:09:58.653	2	2
2	creó la tarea «Diapositivas de la presentación»	2026-12-13 22:09:58.668	2	2
3	creó la tarea «Ensayar la demo»	2026-12-13 22:09:58.682	2	2
4	asignó la tarea «Release 1.4.0» a Nicole	2026-12-13 22:09:59.001	2	2
5	asignó la tarea «Diapositivas de la presentación» a Iker	2026-12-13 22:09:59.02	3	2
6	asignó la tarea «Ensayar la demo» a Oscar	2026-12-13 22:09:59.038	3	2
7	movió la tarea «Release 1.4.0» a En curso	2026-12-13 22:09:59.053	2	2
8	completó la tarea «Diapositivas de la presentación»	2026-12-13 22:09:59.081	4	2
9	comentó la tarea «Release 1.4.0»	2026-12-13 22:09:59.102	5	2
\.


--
-- Data for Name: comentarios_tarea_equipo; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.comentarios_tarea_equipo (id, fecha, texto, autor_id, tarea_id) FROM stdin;
1	2026-12-13 22:09:59.099	Cuando esté la imagen Docker aviso para probar la demo	5	1
\.


--
-- Data for Name: equipo_colaboradores; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.equipo_colaboradores (equipo_id, usuario_id) FROM stdin;
2	3
\.


--
-- Data for Name: equipo_usuario; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.equipo_usuario (fk_equipo, fk_usuario) FROM stdin;
1	1
2	2
2	3
2	4
2	5
\.


--
-- Data for Name: equipos; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.equipos (id, nombre, descripcion, lider_id) FROM stdin;
1	Equipo 10	Equipo de la práctica de MADS	\N
2	Equipo 10 MADS	Demo de la versión 1.4.0	2
\.


--
-- Data for Name: etiquetas; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.etiquetas (id, color, nombre, usuario_id) FROM stdin;
1	#0d6efd	Clase	2
\.


--
-- Data for Name: subtareas; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.subtareas (id, completada, titulo, tarea_id) FROM stdin;
2	f	Ensayar la demo	5
1	t	Hacer las diapositivas	5
\.


--
-- Data for Name: tarea_etiqueta; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.tarea_etiqueta (tarea_id, etiqueta_id) FROM stdin;
5	1
\.


--
-- Data for Name: tareas; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.tareas (id, titulo, usuario_id, completada, prioridad, dificultad, progreso, fecha_inicio, fecha_fin, eliminada, fecha_eliminacion) FROM stdin;
2	Ir al gym	1	f	MEDIA	MEDIA	0	\N	\N	f	\N
4	Repasar GitFlow	1	f	MEDIA	MEDIA	0	\N	\N	f	\N
1	Comprar carne	1	t	MEDIA	MEDIA	0	\N	\N	f	\N
3	Preparar entrega práctica 4	1	f	MEDIA	MEDIA	0	\N	\N	f	\N
5	Preparar la presentación	2	f	ALTA	DIFICIL	50	2026-12-13	\N	f	\N
6	Revisar la memoria	2	f	MEDIA	FACIL	60	2026-12-13	\N	f	\N
7	Tarea para la papelera	2	f	BAJA	FACIL	0	2026-12-13	\N	t	2026-12-13 22:09:58.323
\.


--
-- Data for Name: tareas_equipo; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.tareas_equipo (id, completada, estado, titulo, asignado_id, creador_id, equipo_id) FROM stdin;
3	f	PENDIENTE	Ensayar la demo	5	2	2
1	f	EN_CURSO	Release 1.4.0	2	2	2
2	t	HECHA	Diapositivas de la presentación	4	2	2
\.


--
-- Data for Name: usuarios; Type: TABLE DATA; Schema: public; Owner: mads
--

COPY public.usuarios (id, admin, bloqueado, email, fecha_nacimiento, nombre, password, descripcion) FROM stdin;
1	f	f	iker@ua.es	2005-06-25	iker roig	iker	\N
2	f	f	nicole@ua	\N	Nicole	123	\N
3	f	f	alex@ua	\N	Alex	123	\N
4	f	f	iker@ua	\N	Iker	123	\N
5	f	f	oscar@ua	\N	Oscar	123	\N
\.


--
-- Name: actividades_equipo_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.actividades_equipo_id_seq', 9, true);


--
-- Name: comentarios_tarea_equipo_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.comentarios_tarea_equipo_id_seq', 1, true);


--
-- Name: equipos_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.equipos_id_seq', 2, true);


--
-- Name: etiquetas_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.etiquetas_id_seq', 1, true);


--
-- Name: subtareas_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.subtareas_id_seq', 2, true);


--
-- Name: tareas_equipo_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.tareas_equipo_id_seq', 3, true);


--
-- Name: tareas_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.tareas_id_seq', 7, true);


--
-- Name: usuarios_id_seq; Type: SEQUENCE SET; Schema: public; Owner: mads
--

SELECT pg_catalog.setval('public.usuarios_id_seq', 5, true);


--
-- Name: actividades_equipo actividades_equipo_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.actividades_equipo
    ADD CONSTRAINT actividades_equipo_pkey PRIMARY KEY (id);


--
-- Name: comentarios_tarea_equipo comentarios_tarea_equipo_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios_tarea_equipo
    ADD CONSTRAINT comentarios_tarea_equipo_pkey PRIMARY KEY (id);


--
-- Name: equipo_colaboradores equipo_colaboradores_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_colaboradores
    ADD CONSTRAINT equipo_colaboradores_pkey PRIMARY KEY (equipo_id, usuario_id);


--
-- Name: equipo_usuario equipo_usuario_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT equipo_usuario_pkey PRIMARY KEY (fk_equipo, fk_usuario);


--
-- Name: equipos equipos_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos
    ADD CONSTRAINT equipos_pkey PRIMARY KEY (id);


--
-- Name: etiquetas etiquetas_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.etiquetas
    ADD CONSTRAINT etiquetas_pkey PRIMARY KEY (id);


--
-- Name: subtareas subtareas_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.subtareas
    ADD CONSTRAINT subtareas_pkey PRIMARY KEY (id);


--
-- Name: tarea_etiqueta tarea_etiqueta_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tarea_etiqueta
    ADD CONSTRAINT tarea_etiqueta_pkey PRIMARY KEY (tarea_id, etiqueta_id);


--
-- Name: tareas_equipo tareas_equipo_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas_equipo
    ADD CONSTRAINT tareas_equipo_pkey PRIMARY KEY (id);


--
-- Name: tareas tareas_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT tareas_pkey PRIMARY KEY (id);


--
-- Name: usuarios usuarios_pkey; Type: CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.usuarios
    ADD CONSTRAINT usuarios_pkey PRIMARY KEY (id);


--
-- Name: tareas_equipo fk14bkf4a88v5sr2n5l8f78dpsh; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas_equipo
    ADD CONSTRAINT fk14bkf4a88v5sr2n5l8f78dpsh FOREIGN KEY (asignado_id) REFERENCES public.usuarios(id);


--
-- Name: tarea_etiqueta fk5sx3ktoaod8s9x8iofbn5mbr3; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tarea_etiqueta
    ADD CONSTRAINT fk5sx3ktoaod8s9x8iofbn5mbr3 FOREIGN KEY (etiqueta_id) REFERENCES public.etiquetas(id);


--
-- Name: comentarios_tarea_equipo fk7tdpcg89s2ps7ka97dljv11of; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios_tarea_equipo
    ADD CONSTRAINT fk7tdpcg89s2ps7ka97dljv11of FOREIGN KEY (autor_id) REFERENCES public.usuarios(id);


--
-- Name: tareas_equipo fk7ym0sl5eh0d8vad63pjtroar7; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas_equipo
    ADD CONSTRAINT fk7ym0sl5eh0d8vad63pjtroar7 FOREIGN KEY (creador_id) REFERENCES public.usuarios(id);


--
-- Name: equipo_colaboradores fk8ksw1utaatv17jxe0xbg6imky; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_colaboradores
    ADD CONSTRAINT fk8ksw1utaatv17jxe0xbg6imky FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: tareas_equipo fkben4vk8059uxi9jhn90gxe16h; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas_equipo
    ADD CONSTRAINT fkben4vk8059uxi9jhn90gxe16h FOREIGN KEY (equipo_id) REFERENCES public.equipos(id);


--
-- Name: tareas fkdmoaxl7yv4q6vkc9h32wvbddr; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tareas
    ADD CONSTRAINT fkdmoaxl7yv4q6vkc9h32wvbddr FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: etiquetas fkf8j96vlum3mik1dlhlbe8bi40; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.etiquetas
    ADD CONSTRAINT fkf8j96vlum3mik1dlhlbe8bi40 FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id);


--
-- Name: actividades_equipo fkfgbt401yf9o7oe5al3fk3nyu5; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.actividades_equipo
    ADD CONSTRAINT fkfgbt401yf9o7oe5al3fk3nyu5 FOREIGN KEY (autor_id) REFERENCES public.usuarios(id);


--
-- Name: equipo_colaboradores fkhsjidlwfl7uo94y6h86cexbcc; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_colaboradores
    ADD CONSTRAINT fkhsjidlwfl7uo94y6h86cexbcc FOREIGN KEY (equipo_id) REFERENCES public.equipos(id);


--
-- Name: equipo_usuario fkk4y9gec15ccnirp3r7w29o66p; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT fkk4y9gec15ccnirp3r7w29o66p FOREIGN KEY (fk_equipo) REFERENCES public.equipos(id);


--
-- Name: tarea_etiqueta fkkwt3iaarfhys9d7ebsk14suyj; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.tarea_etiqueta
    ADD CONSTRAINT fkkwt3iaarfhys9d7ebsk14suyj FOREIGN KEY (tarea_id) REFERENCES public.tareas(id);


--
-- Name: subtareas fklcwneak7ckdpnub8lgxv2ehk7; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.subtareas
    ADD CONSTRAINT fklcwneak7ckdpnub8lgxv2ehk7 FOREIGN KEY (tarea_id) REFERENCES public.tareas(id);


--
-- Name: actividades_equipo fks3i419l587cpms15441cm43to; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.actividades_equipo
    ADD CONSTRAINT fks3i419l587cpms15441cm43to FOREIGN KEY (equipo_id) REFERENCES public.equipos(id);


--
-- Name: equipo_usuario fksabsvjgvfuen6hmyg7gn7oq4v; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipo_usuario
    ADD CONSTRAINT fksabsvjgvfuen6hmyg7gn7oq4v FOREIGN KEY (fk_usuario) REFERENCES public.usuarios(id);


--
-- Name: equipos fksap9p5m4dv9oarw67xmsarngp; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.equipos
    ADD CONSTRAINT fksap9p5m4dv9oarw67xmsarngp FOREIGN KEY (lider_id) REFERENCES public.usuarios(id);


--
-- Name: comentarios_tarea_equipo fksmetxcx0mtkvix7mk7ce6xdnl; Type: FK CONSTRAINT; Schema: public; Owner: mads
--

ALTER TABLE ONLY public.comentarios_tarea_equipo
    ADD CONSTRAINT fksmetxcx0mtkvix7mk7ce6xdnl FOREIGN KEY (tarea_id) REFERENCES public.tareas_equipo(id);


--
-- PostgreSQL database dump complete
--

\unrestrict Hhwam7heVr7QSadOS8hhnKuO4hZEcGwKH0hyA86wtvTy2VDWO1jaIOWKrJd1gDo

