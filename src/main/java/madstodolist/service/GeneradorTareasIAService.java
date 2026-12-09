package madstodolist.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import madstodolist.dto.TareaGeneradaIAData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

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

    @Value("${ia.api.key:}")
    private String apiKey;

    @Value("${ia.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent}")
    private String apiUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public TareaGeneradaIAData generarDesdePrompt(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new TareaServiceException("La descripción para generar la tarea con IA no puede estar vacía");
        }

        if (apiKey != null && !apiKey.trim().isEmpty()) {
            try {
                TareaGeneradaIAData desdeApi = llamarApiGemini(prompt.trim());
                if (desdeApi.getTitulo() != null && !desdeApi.getTitulo().trim().isEmpty()) {
                    return desdeApi;
                }
            } catch (Exception e) {
                logger.warn("Fallo al invocar API externa de IA, usando analizador local de respaldo: {}", e.getMessage());
            }
        }

        return analizarLocalmente(prompt.trim());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private TareaGeneradaIAData llamarApiGemini(String prompt) throws Exception {
        RestTemplate restTemplate = new RestTemplate();
        String urlConClave = apiUrl + "?key=" + apiKey.trim();

        String instruccion = "Analiza esta petición de tarea en español y responde ÚNICAMENTE con un JSON válido " +
                "con las claves: titulo (string breve y claro), prioridad (ALTA, MEDIA o BAJA), " +
                "dificultad (FACIL, MEDIA o DIFICIL) y subtareas (array de strings con los pasos necesarios, o [] si no aplica). " +
                "Petición: " + prompt;

        Map part = new HashMap();
        part.put("text", instruccion);

        Map content = new HashMap();
        content.put("parts", Collections.singletonList(part));

        Map body = new HashMap();
        body.put("contents", Collections.singletonList(content));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity request = new HttpEntity(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(urlConClave, request, String.class);

        JsonNode root = objectMapper.readTree(response.getBody());
        String textoRespuesta = root.path("candidates").get(0)
                .path("content").path("parts").get(0)
                .path("text").asText();

        String jsonLimpio = textoRespuesta
                .replaceAll("(?s)```json\\s*", "")
                .replaceAll("(?s)```\\s*", "")
                .trim();

        TareaGeneradaIAData resultado = objectMapper.readValue(jsonLimpio, TareaGeneradaIAData.class);
        resultado.setPrioridad(normalizarPrioridad(resultado.getPrioridad()));
        resultado.setDificultad(normalizarDificultad(resultado.getDificultad()));
        return resultado;
    }

    private TareaGeneradaIAData analizarLocalmente(String prompt) {
        String lower = prompt.toLowerCase(Locale.ROOT);

        String prioridad = "MEDIA";
        if (contieneAlguna(lower, "urgente", "prioridad alta", "importante", "crítico", "critico", "cuanto antes", "hoy")) {
            prioridad = "ALTA";
        } else if (contieneAlguna(lower, "prioridad baja", "poca prisa", "sin prisa", "cuando pueda", "opcional")) {
            prioridad = "BAJA";
        }

        String dificultad = "MEDIA";
        if (contieneAlguna(lower, "complejo", "compleja", "difícil", "dificil", "arquitectura", "proyecto final", "avanzado")) {
            dificultad = "DIFICIL";
        } else if (contieneAlguna(lower, "fácil", "facil", "sencillo", "sencilla", "rápido", "rapido", "simple")) {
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
            titulo = prompt;
        }
        if (titulo.length() > 80) {
            titulo = titulo.substring(0, 77).trim() + "...";
        }

        return new TareaGeneradaIAData(titulo, prioridad, dificultad, subtareas);
    }

    private List<String> dividirEnPasos(String bloque) {
        String[] partes = bloque.split("\\s*(?:,|;|\\s+y\\s+|\\s+e\\s+)\\s*");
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
        String prefijo = "(?:urgente|importante|complejo|compleja|difícil|dificil|fácil|facil|sencillo|sencilla|sin\\s+prisa|poca\\s+prisa|prioridad\\s+alta|prioridad\\s+baja)";
        String limpio = texto.replaceAll("(?i)^" + prefijo + "(?:\\s+y\\s+" + prefijo + ")*\\s*:\\s*", "");
        limpio = limpio.replaceAll("[,:;]+$", "").trim();
        return capitalizar(limpio);
    }

    private String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) return "";
        return texto.substring(0, 1).toUpperCase(Locale.ROOT) + texto.substring(1);
    }

    private boolean contieneAlguna(String texto, String... palabras) {
        for (String p : palabras) {
            if (texto.contains(p)) return true;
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