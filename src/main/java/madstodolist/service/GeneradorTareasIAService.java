package madstodolist.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import madstodolist.dto.TareaGeneradaIAData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GeneradorTareasIAService {

    private static final Logger logger = LoggerFactory.getLogger(GeneradorTareasIAService.class);
    private static final int MAX_LONGITUD_TITULO = 80;
    private static final int MAX_SUBTAREAS = 10;

    @Configuration
    static class IaRestTemplateConfig {
        @Bean
        public RestTemplate iaRestTemplate(RestTemplateBuilder builder) {
            return builder
                    .setConnectTimeout(Duration.ofSeconds(5))
                    .setReadTimeout(Duration.ofSeconds(30))
                    .build();
        }
    }

    @Autowired
    private RestTemplate iaRestTemplate;

    @Value("${ia.api.key:}")
    private String apiKey;

    @Value("${ia.api.provider:gemini}")
    private String provider;

    @Value("${ia.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent}")
    private String apiUrl;

    @Value("${ia.api.model:openai/gpt-oss-20b}")
    private String model;

    @Value("${ia.env.file:.env}")
    private String envFilePath;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String getApiKey() {
        return apiKey == null ? "" : apiKey;
    }

    public boolean configurarApiKey(String nuevaKey) {
        if (nuevaKey == null) {
            this.apiKey = "";
            return persistirApiKeyEnEnv("");
        }
        String limpia = nuevaKey.trim();
        validarApiKeySinInyeccion(limpia);
        this.apiKey = limpia;
        return persistirApiKeyEnEnv(limpia);
    }

    public static void validarApiKeySinInyeccion(String candidateKey) {
        if (candidateKey == null) {
            return;
        }
        for (int i = 0; i < candidateKey.length(); i++) {
            char c = candidateKey.charAt(i);
            if (c == '\r' || c == '\n' || Character.isISOControl(c)) {
                throw new IllegalArgumentException("La clave de API contiene caracteres de control o saltos de línea no permitidos");
            }
        }
        if (candidateKey.endsWith("\\")) {
            throw new IllegalArgumentException("La clave de API no puede terminar en barra invertida");
        }
    }

    private boolean persistirApiKeyEnEnv(String claveLimpia) {
        if (envFilePath == null || envFilePath.trim().isEmpty()) {
            return false;
        }
        try {
            Path rutaEnv = Paths.get(envFilePath.trim());
            List<String> lineas = Files.exists(rutaEnv)
                    ? new ArrayList<>(Files.readAllLines(rutaEnv, StandardCharsets.UTF_8))
                    : new ArrayList<>();

            boolean reemplazada = false;
            for (int i = 0; i < lineas.size(); i++) {
                String linea = lineas.get(i);
                if (linea.startsWith("IA_API_KEY=") || linea.startsWith("ia.api.key=")) {
                    String prefijo = linea.startsWith("IA_API_KEY=") ? "IA_API_KEY=" : "ia.api.key=";
                    lineas.set(i, prefijo + claveLimpia);
                    reemplazada = true;
                    break;
                }
            }
            if (!reemplazada) {
                lineas.add("IA_API_KEY=" + claveLimpia);
            }
            Files.write(rutaEnv, lineas, StandardCharsets.UTF_8);
            return true;
        } catch (Exception e) {
            logger.warn("No se pudo actualizar el fichero de entorno ({})", e.getClass().getSimpleName());
            return false;
        }
    }

    public TareaGeneradaIAData generarDesdePrompt(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new TareaServiceException("La descripción para generar la tarea con IA no puede estar vacía");
        }

        String promptLimpio = prompt.trim();
        if (apiKey != null && !apiKey.trim().isEmpty()) {
            try {
                ConfiguracionProveedor config = resolverConfiguracionProveedor(apiKey.trim());
                TareaGeneradaIAData desdeApi = "openai".equalsIgnoreCase(config.provider())
                        ? llamarApiOpenAi(promptLimpio, config.url(), config.model())
                        : llamarApiGemini(promptLimpio, config.url());
                if (desdeApi != null && desdeApi.getTitulo() != null && !desdeApi.getTitulo().trim().isEmpty()) {
                    return sanearResultado(desdeApi, promptLimpio);
                }
                logger.warn("La API externa de IA devolvió una respuesta vacía o sin título; usando analizador local de respaldo.");
            } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
                logger.error("Clave de API de IA inválida o sin permisos (HTTP {}); usando analizador local de respaldo.", e.getRawStatusCode());
            } catch (Exception e) {
                logger.warn("Error al invocar la API externa de IA ({}); usando analizador local de respaldo.", e.getClass().getSimpleName());
            }
        }

        return sanearResultado(analizarLocalmente(promptLimpio), promptLimpio);
    }

    private static class ConfiguracionProveedor {
        private final String provider;
        private final String url;
        private final String model;

        private ConfiguracionProveedor(String provider, String url, String model) {
            this.provider = provider;
            this.url = url;
            this.model = model;
        }

        private String provider() {
            return provider;
        }

        private String url() {
            return url;
        }

        private String model() {
            return model;
        }
    }

    private ConfiguracionProveedor resolverConfiguracionProveedor(String key) {
        if (key.startsWith("AIza")) {
            return new ConfiguracionProveedor(
                    "gemini",
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent",
                    "gemini-2.0-flash"
            );
        }
        if (key.startsWith("gsk_")) {
            return new ConfiguracionProveedor(
                    "openai",
                    "https://api.groq.com/openai/v1/chat/completions",
                    "openai/gpt-oss-20b"
            );
        }
        if (key.startsWith("sk-or-")) {
            return new ConfiguracionProveedor(
                    "openai",
                    "https://openrouter.ai/api/v1/chat/completions",
                    "openai/gpt-4o-mini"
            );
        }
        if (key.startsWith("sk-")) {
            return new ConfiguracionProveedor(
                    "openai",
                    "https://api.openai.com/v1/chat/completions",
                    "gpt-4o-mini"
            );
        }
        return new ConfiguracionProveedor(
                provider != null ? provider.trim() : "gemini",
                apiUrl != null ? apiUrl.trim() : "",
                model != null ? model.trim() : ""
        );
    }

    private TareaGeneradaIAData llamarApiOpenAi(String prompt, String urlDestino, String modeloDestino) throws Exception {
        String systemPrompt = "Analiza esta petición de tarea en español y responde ÚNICAMENTE con un JSON válido " +
                "con las claves: titulo (string breve y limpio), " +
                "prioridad (ALTA, MEDIA o BAJA), dificultad (FACIL, MEDIA o DIFICIL) y subtareas (array de strings con los pasos necesarios, o [] si no aplica).";

        Map<String, Object> sysMsg = new HashMap<>();
        sysMsg.put("role", "system");
        sysMsg.put("content", systemPrompt);

        Map<String, Object> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);

        Map<String, Object> body = new HashMap<>();
        body.put("model", modeloDestino);
        body.put("messages", Arrays.asList(sysMsg, userMsg));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey.trim());

        HttpEntity<?> request = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = iaRestTemplate.postForEntity(urlDestino, request, String.class);

        if (response.getBody() == null || response.getBody().trim().isEmpty()) {
            return null;
        }

        JsonNode root = objectMapper.readTree(response.getBody());
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            return null;
        }

        String textoRespuesta = choices.get(0).path("message").path("content").asText("");
        if (textoRespuesta.trim().isEmpty()) {
            return null;
        }

        String jsonLimpio = textoRespuesta
                .replaceAll("(?s)```json\\s*", "")
                .replaceAll("(?s)```\\s*", "")
                .trim();

        return objectMapper.readValue(jsonLimpio, TareaGeneradaIAData.class);
    }

    private TareaGeneradaIAData llamarApiGemini(String prompt, String urlDestino) throws Exception {
        String instruccion = "Analiza esta petición de tarea en español y responde ÚNICAMENTE con un JSON válido " +
                "con las claves: titulo (string breve y limpio), " +
                "prioridad (ALTA, MEDIA o BAJA), dificultad (FACIL, MEDIA o DIFICIL) y subtareas (array de strings con los pasos necesarios, o [] si no aplica). " +
                "Petición: " + prompt;

        Map<String, Object> part = new HashMap<>();
        part.put("text", instruccion);

        Map<String, Object> content = new HashMap<>();
        content.put("parts", Collections.singletonList(part));

        Map<String, Object> body = new HashMap<>();
        body.put("contents", Collections.singletonList(content));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey.trim());

        HttpEntity<?> request = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = iaRestTemplate.postForEntity(urlDestino, request, String.class);

        if (response.getBody() == null || response.getBody().trim().isEmpty()) {
            return null;
        }

        JsonNode root = objectMapper.readTree(response.getBody());
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            return null;
        }

        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            return null;
        }

        String textoRespuesta = parts.get(0).path("text").asText("");
        if (textoRespuesta.trim().isEmpty()) {
            return null;
        }

        String jsonLimpio = textoRespuesta
                .replaceAll("(?s)```json\\s*", "")
                .replaceAll("(?s)```\\s*", "")
                .trim();

        return objectMapper.readValue(jsonLimpio, TareaGeneradaIAData.class);
    }

    private TareaGeneradaIAData sanearResultado(TareaGeneradaIAData datos, String promptOriginal) {
        String titulo = (datos.getTitulo() == null || datos.getTitulo().trim().isEmpty())
                ? promptOriginal
                : limpiarTitulo(datos.getTitulo().trim());
        titulo = truncarConPuntos(titulo, MAX_LONGITUD_TITULO);

        List<String> subtareasLimpias = new ArrayList<>();
        if (datos.getSubtareas() != null) {
            for (String sub : datos.getSubtareas()) {
                if (sub != null && !sub.trim().isEmpty()) {
                    subtareasLimpias.add(capitalizar(sub.trim()));
                    if (subtareasLimpias.size() >= MAX_SUBTAREAS) {
                        break;
                    }
                }
            }
        }

        return new TareaGeneradaIAData(
                titulo,
                normalizarPrioridad(datos.getPrioridad()),
                normalizarDificultad(datos.getDificultad()),
                subtareasLimpias
        );
    }

    private TareaGeneradaIAData analizarLocalmente(String prompt) {
        String lower = quitarTildes(prompt).toLowerCase(Locale.ROOT);

        String prioridad = "MEDIA";
        if (contienePalabra(lower, "urgente", "prioridad alta", "importante", "critico", "cuanto antes", "hoy")) {
            prioridad = "ALTA";
        } else if (contienePalabra(lower, "prioridad baja", "poca prisa", "sin prisa", "cuando pueda", "opcional")) {
            prioridad = "BAJA";
        }

        String dificultad = "MEDIA";
        if (contienePalabra(lower, "complejo", "compleja", "dificil", "arquitectura", "proyecto final", "avanzado")) {
            dificultad = "DIFICIL";
        } else if (contienePalabra(lower, "facil", "sencillo", "sencilla", "rapido", "simple")) {
            dificultad = "FACIL";
        }

        String textoPrincipal = prompt;
        List<String> subtareas = new ArrayList<>();

        Pattern patronPasos = Pattern.compile("(?i)(?:con\\s+pasos|pasos|subtareas|incluyendo)\\s*:\\s*(.+)$");
        Matcher matcher = patronPasos.matcher(prompt);
        if (matcher.find()) {
            textoPrincipal = prompt.substring(0, matcher.start()).trim();
            String bloquePasos = matcher.group(1).trim();
            subtareas = dividirEnPasos(bloquePasos);
        }

        String titulo = limpiarTitulo(textoPrincipal);
        if (titulo.isEmpty()) {
            titulo = truncarConPuntos(capitalizar(prompt.trim()), MAX_LONGITUD_TITULO);
        }

        return new TareaGeneradaIAData(titulo, prioridad, dificultad, subtareas);
    }

    private String quitarTildes(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private List<String> dividirEnPasos(String bloque) {
        String[] partes = bloque.split("\\s*[,;]\\s*");
        List<String> resultado = new ArrayList<>();
        for (String parte : partes) {
            String limpia = parte.trim().replaceAll("^[\\-•*0-9.)]+\\s*", "");
            if (!limpia.isEmpty()) {
                resultado.add(capitalizar(limpia));
            }
        }
        return resultado;
    }

    private String limpiarTitulo(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return "Nueva tarea";
        }

        String limpio = texto.trim();
        String etiqPrefijo = "(?:prioridad\\s+(?:alta|media|baja)|sin\\s+prisa|poca\\s+prisa|cuando\\s+pueda|cuanto\\s+antes|urgente|cr[ií]tica|critica|importante|opcional|alta|baja|f[aá]cil|facil|sencillo|sencilla|dif[ií]cil|dificil|complejo|compleja|r[aá]pido|rapido|simple|avanzado|media)";

        limpio = limpio.replaceAll(
                "(?iu)^(?:tarea\\s+)?" + etiqPrefijo + "(?:\\s*(?:,|y|e)\\s*" + etiqPrefijo + ")*\\s*[:\\-]\\s*",
                ""
        );

        limpio = limpio.replaceAll(
                "(?iu)^(?:sin\\s+prisa|poca\\s+prisa|cuando\\s+pueda|opcional|cuanto\\s+antes)\\s*[,:\\-]\\s*",
                ""
        );

        limpio = limpio.replaceAll("[,:;]+$", "").trim();

        if (limpio.isEmpty()) {
            limpio = texto.trim().replaceAll("[,:;]+$", "").trim();
        }

        return truncarConPuntos(capitalizar(limpio), MAX_LONGITUD_TITULO);
    }

    private String truncarConPuntos(String texto, int maxLongitud) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim();
        if (limpio.length() <= maxLongitud) {
            return limpio;
        }
        int corte = Math.max(1, maxLongitud - 3);
        return limpio.substring(0, corte).trim() + "...";
    }

    private String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) {
            return "";
        }
        return texto.substring(0, 1).toUpperCase(Locale.ROOT) + texto.substring(1);
    }

    private boolean contienePalabra(String texto, String... expresiones) {
        for (String expr : expresiones) {
            Pattern p = Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])" + Pattern.quote(expr) + "(?![\\p{L}\\p{N}])");
            if (p.matcher(texto).find()) {
                return true;
            }
        }
        return false;
    }

    private String normalizarPrioridad(String p) {
        if (p == null) return "MEDIA";
        String norm = p.trim().toUpperCase(Locale.ROOT);
        return Arrays.asList("ALTA", "MEDIA", "BAJA").contains(norm) ? norm : "MEDIA";
    }

    private String normalizarDificultad(String d) {
        if (d == null) return "MEDIA";
        String norm = d.trim().toUpperCase(Locale.ROOT);
        return Arrays.asList("FACIL", "MEDIA", "DIFICIL").contains(norm) ? norm : "MEDIA";
    }
}