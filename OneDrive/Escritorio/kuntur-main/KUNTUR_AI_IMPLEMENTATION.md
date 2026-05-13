# Kuntur — Plan de implementación de IA

> **Para agentes:** Este documento es un plan de implementación ejecutable. Cada tarea incluye ruta de archivo, código completo y criterio de verificación. Ejecutar en el orden indicado. No omitir los pasos de verificación. Si un paso falla, detener y reportar antes de continuar.

---

## Contexto del proyecto

- **Stack:** Java 21, Spring Boot 3.5.0, Spring Data JPA, PostgreSQL, Spring Security, Thymeleaf, Spring AI (Groq/Llama 3.3 70B)
- **Paquete base:** `com.dev.kuntur`
- **Entidades existentes:** `Usuario`, `Servicio`, `Reserva`, `Calificacion`, `Categoria`, `Mensaje`
- **3 features a implementar:**
  1. RAG con contexto real del catálogo
  2. Resúmenes de calificaciones con IA
  3. Ranking semántico con embeddings (pgvector)

---

## PRE-REQUISITOS

Antes de iniciar, verificar:

```bash
# 1. Verificar versión de PostgreSQL (requiere 14+)
psql -U postgres -c "SELECT version();"

# 2. Verificar si pgvector está disponible
psql -U postgres -c "SELECT * FROM pg_available_extensions WHERE name = 'vector';"

# 3. Verificar conexión a Groq
curl https://api.groq.com/openai/v1/models \
  -H "Authorization: Bearer $GROQ_API_KEY"

# 4. Verificar que el proyecto compila limpio
./mvnw clean compile -q
```

> Si pgvector no está disponible, la Feature 3 requiere instalación manual. Ver sección de troubleshooting al final.

---

## FEATURE 1 — RAG con contexto real del catálogo

**Objetivo:** El asistente de IA consulta servicios reales de la base de datos antes de responder. Elimina respuestas genéricas e inventadas.

**Estimado:** ~4 horas

---

### F1-T1 — Actualizar `application.properties`

**Archivo:** `src/main/resources/application.properties`

Agregar o reemplazar la configuración de Spring AI:

```properties
# Spring AI — Groq como proveedor OpenAI-compatible
spring.ai.openai.api-key=${GROQ_API_KEY}
spring.ai.openai.base-url=https://api.groq.com/openai
spring.ai.openai.chat.options.model=llama-3.3-70b-versatile
spring.ai.openai.chat.options.max-tokens=512
spring.ai.openai.chat.options.temperature=0.4

# Embeddings — OpenAI (Groq no ofrece embeddings)
spring.ai.openai.embedding.api-key=${OPENAI_API_KEY}
spring.ai.openai.embedding.options.model=text-embedding-3-small
```

> `temperature=0.4` es intencional: evita que el LLM invente datos del catálogo.

**Verificación:**
```bash
./mvnw spring-boot:run &
sleep 10
curl -s http://localhost:8080/actuator/health | grep -q '"status":"UP"' && echo "OK" || echo "FALLO"
kill %1
```

---

### F1-T2 — Agregar método de búsqueda en `ServicioRepository`

**Archivo:** `src/main/java/com/dev/kuntur/repository/ServicioRepository.java`

Agregar los siguientes métodos a la interfaz existente:

```java
/**
 * Busca servicios por texto libre en título, descripción y categoría.
 * Devuelve los 8 mejores ordenados por calificación.
 */
@Query("""
    SELECT s FROM Servicio s
    JOIN s.categoria c
    WHERE s.activo = true
      AND (LOWER(s.titulo) LIKE LOWER(CONCAT('%', :q, '%'))
        OR LOWER(s.descripcion) LIKE LOWER(CONCAT('%', :q, '%'))
        OR LOWER(c.nombre) LIKE LOWER(CONCAT('%', :q, '%')))
    ORDER BY s.calificacionPromedio DESC
    LIMIT 8
    """)
List<Servicio> buscarParaRAG(@Param("q") String query);

/**
 * Devuelve los 8 servicios con mejor calificación (fallback cuando la búsqueda es vacía).
 */
@Query("""
    SELECT s FROM Servicio s
    WHERE s.activo = true
    ORDER BY s.calificacionPromedio DESC
    LIMIT 8
    """)
List<Servicio> findTopServicios();

/**
 * Servicios sin embedding generado (para indexación por lotes).
 */
@Query("SELECT s FROM Servicio s WHERE s.activo = true AND s.embedding IS NULL")
List<Servicio> findByEmbeddingIsNull();
```

> **Nota:** Si la entidad `Servicio` no tiene el campo `calificacionPromedio`, agregar antes de continuar (ver F2-T1).

**Verificación:**
```bash
./mvnw test -Dtest=ServicioRepositoryTest -q && echo "OK" || echo "FALLO — revisar queries JPQL"
```

---

### F1-T3 — Crear `KunturAiService`

**Archivo:** `src/main/java/com/dev/kuntur/service/KunturAiService.java`

Crear el archivo con el siguiente contenido:

```java
package com.dev.kuntur.service;

import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.repository.ServicioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class KunturAiService {

    private final ChatClient chatClient;
    private final ServicioRepository servicioRepository;

    private static final String SYSTEM_TEMPLATE = """
            Eres el asistente de Kuntur, un marketplace de servicios profesionales en Ecuador.
            Responde siempre en español. Tono amigable y profesional. Máximo 3 párrafos.

            SERVICIOS DISPONIBLES EN ESTE MOMENTO:
            %s

            REGLAS OBLIGATORIAS:
            - Solo recomienda servicios de la lista de arriba.
            - Si ningún servicio coincide con la consulta, dilo claramente y menciona qué categorías sí están disponibles.
            - Nunca inventes precios, horarios ni datos que no estén en la lista.
            - Cuando recomiendes un servicio, menciona el nombre del proveedor y el precio.
            - No respondas preguntas que no estén relacionadas con los servicios de la plataforma.
            """;

    /**
     * Punto de entrada principal del asistente.
     * Construye el contexto desde la DB y llama al LLM.
     */
    public String chat(String userMessage) {
        String contexto = buildContexto(userMessage);
        return chatClient.prompt()
                .system(SYSTEM_TEMPLATE.formatted(contexto))
                .user(userMessage)
                .call()
                .content();
    }

    /**
     * Construye el bloque de contexto a partir de servicios reales de la DB.
     * Si la búsqueda no retorna resultados, carga el top general.
     */
    private String buildContexto(String query) {
        List<Servicio> servicios = servicioRepository.buscarParaRAG(query);
        if (servicios.isEmpty()) {
            servicios = servicioRepository.findTopServicios();
        }
        if (servicios.isEmpty()) {
            return "No hay servicios registrados en la plataforma todavía.";
        }
        return servicios.stream()
                .map(s -> "- %s | Proveedor: %s | Precio: $%.2f | Categoría: %s | Rating: %.1f/5%s"
                        .formatted(
                                s.getTitulo(),
                                s.getProveedor().getNombre(),
                                s.getPrecio(),
                                s.getCategoria().getNombre(),
                                s.getCalificacionPromedio(),
                                s.getDescripcion() != null
                                        ? " | " + s.getDescripcion().substring(0, Math.min(80, s.getDescripcion().length()))
                                        : ""
                        ))
                .collect(Collectors.joining("\n"));
    }
}
```

**Verificación:**
```bash
./mvnw compile -q && echo "COMPILA OK" || echo "ERROR DE COMPILACIÓN"
```

---

### F1-T4 — Actualizar el controller del asistente

**Archivo:** `src/main/java/com/dev/kuntur/controller/AiController.java`

Si el controller ya existe, reemplazar el método que llama al LLM. Si no existe, crear el archivo:

```java
package com.dev.kuntur.controller;

import com.dev.kuntur.service.KunturAiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final KunturAiService kunturAiService;

    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> body) {
        String mensaje = body.getOrDefault("mensaje", "").trim();
        if (mensaje.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "El mensaje no puede estar vacío"));
        }
        String respuesta = kunturAiService.chat(mensaje);
        return ResponseEntity.ok(Map.of("respuesta", respuesta));
    }
}
```

**Verificación:**
```bash
./mvnw spring-boot:run &
sleep 15
curl -s -X POST http://localhost:8080/api/ai/chat \
  -H "Content-Type: application/json" \
  -d '{"mensaje":"Necesito un electricista"}' | grep -q "respuesta" && echo "RAG OK" || echo "FALLO"
kill %1
```

---

## FEATURE 2 — Resúmenes de calificaciones con IA

**Objetivo:** Cada servicio muestra un resumen generado por IA de sus reseñas, actualizado automáticamente. El resumen se cachea 24h para no llamar al LLM en cada visita.

**Estimado:** ~4 horas

---

### F2-T1 — Agregar campos a la entidad `Servicio`

**Archivo:** `src/main/java/com/dev/kuntur/model/Servicio.java`

Agregar los siguientes campos a la clase:

```java
// Campo existente que puede necesitar ser agregado si no existe
@Column(nullable = false, columnDefinition = "DOUBLE PRECISION DEFAULT 0")
private Double calificacionPromedio = 0.0;

// Nuevos campos para resúmenes IA
@Column(columnDefinition = "TEXT")
private String resumenCalificaciones;

@Column(name = "resumen_actualizado_en")
private LocalDateTime resumenActualizadoEn;
```

Agregar imports si no existen:
```java
import java.time.LocalDateTime;
```

---

### F2-T2 — Migración SQL

**Archivo:** `src/main/resources/db/migration/V2__ai_fields.sql`  
*(Si no usas Flyway, ejecutar directamente en la base de datos)*

```sql
-- Agregar campo de calificación promedio si no existe
ALTER TABLE servicio
    ADD COLUMN IF NOT EXISTS calificacion_promedio DOUBLE PRECISION NOT NULL DEFAULT 0;

-- Campos para resúmenes generados por IA
ALTER TABLE servicio
    ADD COLUMN IF NOT EXISTS resumen_calificaciones TEXT,
    ADD COLUMN IF NOT EXISTS resumen_actualizado_en TIMESTAMP;

-- Índice para acelerar las consultas RAG
CREATE INDEX IF NOT EXISTS idx_servicio_activo_rating
    ON servicio(activo, calificacion_promedio DESC);
```

**Verificación:**
```bash
psql $DATABASE_URL -c "\d servicio" | grep -E "resumen|calificacion_promedio" && echo "MIGRACIÓN OK" || echo "FALLO — ejecutar SQL manualmente"
```

---

### F2-T3 — Crear `ResumenCalificacionService`

**Archivo:** `src/main/java/com/dev/kuntur/service/ResumenCalificacionService.java`

```java
package com.dev.kuntur.service;

import com.dev.kuntur.model.Calificacion;
import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.repository.CalificacionRepository;
import com.dev.kuntur.repository.ServicioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumenCalificacionService {

    private final ChatClient chatClient;
    private final CalificacionRepository calificacionRepository;
    private final ServicioRepository servicioRepository;

    /** Número mínimo de reseñas para generar resumen */
    private static final int MIN_CALIFICACIONES = 3;

    /** Horas que se mantiene válido el resumen en caché */
    private static final int HORAS_CACHE = 24;

    /**
     * Devuelve el resumen vigente o lo regenera si está vencido.
     * Método principal a llamar desde el controller/vista.
     */
    @Transactional
    public String obtenerResumen(Servicio servicio) {
        if (!debeRegenerarResumen(servicio)) {
            return servicio.getResumenCalificaciones();
        }
        String nuevoResumen = generarResumen(servicio);
        if (nuevoResumen != null) {
            servicio.setResumenCalificaciones(nuevoResumen);
            servicio.setResumenActualizadoEn(LocalDateTime.now());
            servicioRepository.save(servicio);
        }
        return nuevoResumen;
    }

    /**
     * Invalida el caché de resumen para forzar regeneración en la próxima visita.
     * Llamar desde CalificacionService al guardar una nueva calificación.
     */
    public void invalidarCache(Servicio servicio) {
        servicio.setResumenActualizadoEn(null);
        servicioRepository.save(servicio);
        log.debug("Caché de resumen invalidado para servicio id={}", servicio.getId());
    }

    private boolean debeRegenerarResumen(Servicio s) {
        if (s.getResumenCalificaciones() == null) return true;
        if (s.getResumenActualizadoEn() == null) return true;
        return s.getResumenActualizadoEn().isBefore(LocalDateTime.now().minusHours(HORAS_CACHE));
    }

    private String generarResumen(Servicio servicio) {
        List<Calificacion> calificaciones =
                calificacionRepository.findByServicioOrderByFechaDesc(servicio);

        if (calificaciones.size() < MIN_CALIFICACIONES) {
            log.debug("Servicio id={} tiene menos de {} reseñas, no se genera resumen",
                    servicio.getId(), MIN_CALIFICACIONES);
            return null;
        }

        String reseñasTexto = calificaciones.stream()
                .filter(c -> c.getComentario() != null && !c.getComentario().isBlank())
                .map(c -> "- [%d estrellas] %s".formatted(c.getPuntaje(), c.getComentario()))
                .collect(Collectors.joining("\n"));

        if (reseñasTexto.isBlank()) {
            return null;
        }

        String prompt = """
                Analiza las siguientes %d reseñas del servicio "%s" y escribe un resumen de exactamente 2 oraciones.
                Primera oración: menciona los aspectos positivos más recurrentes.
                Segunda oración: menciona aspectos a mejorar si los hay, o condiciones especiales del servicio.
                Tono neutral y objetivo. Solo el resumen, sin introducción ni cierre.

                Reseñas:
                %s
                """.formatted(calificaciones.size(), servicio.getTitulo(), reseñasTexto);

        try {
            return chatClient.prompt().user(prompt).call().content();
        } catch (Exception e) {
            log.error("Error generando resumen para servicio id={}: {}", servicio.getId(), e.getMessage());
            return null;
        }
    }
}
```

---

### F2-T4 — Agregar método en `CalificacionRepository`

**Archivo:** `src/main/java/com/dev/kuntur/repository/CalificacionRepository.java`

Agregar los siguientes métodos a la interfaz:

```java
List<Calificacion> findByServicioOrderByFechaDesc(Servicio servicio);

@Query("SELECT AVG(c.puntaje) FROM Calificacion c WHERE c.servicio.id = :servicioId")
Double calcularPromedioPorServicio(@Param("servicioId") Long servicioId);
```

---

### F2-T5 — Actualizar `CalificacionService`

**Archivo:** `src/main/java/com/dev/kuntur/service/CalificacionService.java`

Agregar la inyección de `ResumenCalificacionService` e invocar `invalidarCache` al guardar:

```java
@Service
@RequiredArgsConstructor
public class CalificacionService {

    private final CalificacionRepository calificacionRepository;
    private final ServicioRepository servicioRepository;
    private final ResumenCalificacionService resumenService; // NUEVO

    @Transactional
    public Calificacion guardar(Calificacion calificacion) {
        Calificacion saved = calificacionRepository.save(calificacion);

        // Recalcular promedio del servicio
        Servicio servicio = calificacion.getServicio();
        Double promedio = calificacionRepository
                .calcularPromedioPorServicio(servicio.getId());
        servicio.setCalificacionPromedio(promedio != null ? promedio : 0.0);
        servicioRepository.save(servicio);

        // Invalidar caché del resumen IA para que se regenere en la próxima visita
        resumenService.invalidarCache(servicio);

        return saved;
    }
}
```

---

### F2-T6 — Actualizar vista de detalle del servicio

**Archivo:** `src/main/resources/templates/servicios/detalle.html`  
*(Ajustar el nombre del template según el existente en el proyecto)*

Agregar el bloque de resumen IA dentro de la sección de calificaciones:

```html
<!-- Resumen IA — mostrar solo si existe -->
<div th:if="${resumenCalificaciones != null and not #strings.isEmpty(resumenCalificaciones)}"
     class="ai-summary">
    <div class="ai-summary__header">
        <span class="ai-badge">Kuntur AI</span>
        <span class="ai-summary__label">Resumen de reseñas</span>
    </div>
    <p class="ai-summary__text" th:text="${resumenCalificaciones}"></p>
</div>
```

CSS mínimo a agregar en el CSS del proyecto:

```css
.ai-summary {
    border: 1px solid #e8e6fd;
    border-radius: 8px;
    padding: 12px 16px;
    background: #f9f9fe;
    margin-bottom: 1rem;
}
.ai-badge {
    font-size: 11px;
    font-weight: 600;
    background: #EEEDFE;
    color: #3C3489;
    padding: 2px 8px;
    border-radius: 20px;
}
.ai-summary__label {
    font-size: 13px;
    color: #6b7280;
    margin-left: 6px;
}
.ai-summary__text {
    font-size: 14px;
    color: #374151;
    margin: 8px 0 0;
    line-height: 1.6;
}
```

---

### F2-T7 — Actualizar el controller para pasar el resumen al modelo

**Archivo:** `src/main/java/com/dev/kuntur/controller/ServicioController.java`

En el método que carga el detalle del servicio, agregar:

```java
@GetMapping("/servicios/{id}")
public String detalle(@PathVariable Long id, Model model) {
    Servicio servicio = servicioRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

    // Obtener (o generar) el resumen IA de calificaciones
    String resumen = resumenCalificacionService.obtenerResumen(servicio);

    model.addAttribute("servicio", servicio);
    model.addAttribute("resumenCalificaciones", resumen);
    return "servicios/detalle";
}
```

**Verificación del Feature 2 completo:**
```bash
./mvnw compile -q && echo "COMPILA OK" || echo "ERROR"
# Crear manualmente 3 calificaciones de prueba en la DB y verificar que el endpoint devuelve resumen
```

---

## FEATURE 3 — Ranking semántico con embeddings (pgvector)

**Objetivo:** La búsqueda de servicios entiende lenguaje natural. "Alguien que arregle tuberías" encuentra al plomero aunque no use esa palabra exacta.

**Estimado:** ~10 horas

> **Requisito previo:** pgvector instalado en PostgreSQL. Ver sección de troubleshooting si no está disponible.

---

### F3-T1 — Habilitar pgvector en la base de datos

Ejecutar una sola vez como superusuario:

```sql
CREATE EXTENSION IF NOT EXISTS vector;
```

**Verificación:**
```bash
psql $DATABASE_URL -c "SELECT extname FROM pg_extension WHERE extname = 'vector';" | grep -q "vector" && echo "pgvector OK" || echo "EXTENSIÓN NO DISPONIBLE"
```

---

### F3-T2 — Agregar dependencias en `pom.xml`

Agregar dentro de `<dependencies>`:

```xml
<!-- Spring AI PGVector Store -->
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-pgvector-store-spring-boot-starter</artifactId>
</dependency>

<!-- Spring AI OpenAI (para embeddings — Groq no los ofrece) -->
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
</dependency>
```

**Verificación:**
```bash
./mvnw dependency:resolve -q && echo "DEPS OK" || echo "ERROR EN DEPENDENCIAS"
```

---

### F3-T3 — Migración SQL para columna de embeddings

**Archivo:** `src/main/resources/db/migration/V3__embeddings.sql`

```sql
-- Columna para almacenar el vector de embedding (1536 dims = text-embedding-3-small)
ALTER TABLE servicio
    ADD COLUMN IF NOT EXISTS embedding vector(1536);

-- Índice HNSW para búsqueda aproximada eficiente (recomendado sobre ivfflat para < 1M filas)
CREATE INDEX IF NOT EXISTS idx_servicio_embedding_hnsw
    ON servicio USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);
```

**Verificación:**
```bash
psql $DATABASE_URL -c "\d servicio" | grep -q "embedding" && echo "COLUMNA OK" || echo "FALLO"
```

---

### F3-T4 — Agregar campo `embedding` a la entidad `Servicio`

**Archivo:** `src/main/java/com/dev/kuntur/model/Servicio.java`

Agregar el campo y el converter necesario para mapear `float[]` ↔ `vector`:

```java
// Importar al inicio de la clase
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Campo dentro de la clase Servicio
@Column(columnDefinition = "vector(1536)")
@JdbcTypeCode(SqlTypes.VECTOR)
private float[] embedding;
```

> Si Hibernate no resuelve `SqlTypes.VECTOR` automáticamente en tu versión, usar `@Column(columnDefinition = "vector(1536)")` con un `@Convert` personalizado (ver apéndice al final).

---

### F3-T5 — Crear `EmbeddingService`

**Archivo:** `src/main/java/com/dev/kuntur/service/EmbeddingService.java`

```java
package com.dev.kuntur.service;

import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.repository.ServicioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;
    private final ServicioRepository servicioRepository;

    /**
     * Genera y persiste el embedding para un servicio individual.
     * Llamar al crear o actualizar un servicio.
     */
    @Transactional
    public void generarEmbedding(Servicio servicio) {
        try {
            String texto = buildTextoParaEmbedding(servicio);
            float[] vector = embeddingModel.embed(texto);
            servicio.setEmbedding(vector);
            servicioRepository.save(servicio);
            log.debug("Embedding generado para servicio id={}", servicio.getId());
        } catch (Exception e) {
            log.error("Error generando embedding para servicio id={}: {}", servicio.getId(), e.getMessage());
        }
    }

    /**
     * Job automático: indexa hasta 20 servicios sin embedding cada 60s.
     * Se auto-detiene cuando todos están indexados.
     */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void indexarPendientes() {
        List<Servicio> pendientes = servicioRepository.findByEmbeddingIsNull()
                .stream().limit(20).toList();
        if (pendientes.isEmpty()) return;
        log.info("Indexando {} servicios sin embedding...", pendientes.size());
        pendientes.forEach(this::generarEmbedding);
    }

    /**
     * Indica si al menos el 80% del catálogo ya tiene embedding generado.
     * Usado para decidir si activar la búsqueda semántica o el fallback LIKE.
     */
    public boolean isReady() {
        long total = servicioRepository.count();
        if (total == 0) return false;
        long sinEmbedding = servicioRepository.findByEmbeddingIsNull().size();
        return ((double)(total - sinEmbedding) / total) >= 0.8;
    }

    /**
     * Construye el texto que se convierte en vector.
     * Incluir toda la información relevante para la búsqueda.
     */
    private String buildTextoParaEmbedding(Servicio s) {
        return "%s. %s. Categoría: %s. Precio: $%.2f.".formatted(
                s.getTitulo(),
                s.getDescripcion() != null ? s.getDescripcion() : "",
                s.getCategoria().getNombre(),
                s.getPrecio()
        );
    }
}
```

---

### F3-T6 — Agregar query de búsqueda híbrida en `ServicioRepository`

**Archivo:** `src/main/java/com/dev/kuntur/repository/ServicioRepository.java`

Agregar el método de búsqueda híbrida (semántica + keyword + rating):

```java
/**
 * Búsqueda híbrida: combina similitud vectorial, match de keyword y rating.
 * Ponderación: 60% semántica + 30% keyword exacto + 10% rating.
 *
 * Operador <=> = distancia coseno en pgvector (menor = más similar).
 * Se convierte a similitud con (1 - distancia).
 */
@Query(value = """
        SELECT s.*,
               (1 - (s.embedding <=> CAST(:vector AS vector))) * 0.6
               + CASE WHEN LOWER(s.titulo) LIKE LOWER(CONCAT('%', :q, '%'))
                      THEN 0.3 ELSE 0 END
               + (COALESCE(s.calificacion_promedio, 0) / 5.0) * 0.1 AS score
        FROM servicio s
        WHERE s.activo = true
          AND s.embedding IS NOT NULL
        ORDER BY score DESC
        LIMIT :limite
        """, nativeQuery = true)
List<Servicio> busquedaHibrida(
        @Param("vector") float[] vector,
        @Param("q") String query,
        @Param("limite") int limite
);
```

---

### F3-T7 — Crear `BusquedaSemanticaService`

**Archivo:** `src/main/java/com/dev/kuntur/service/BusquedaSemanticaService.java`

```java
package com.dev.kuntur.service;

import com.dev.kuntur.model.Servicio;
import com.dev.kuntur.repository.ServicioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BusquedaSemanticaService {

    private final EmbeddingModel embeddingModel;
    private final ServicioRepository servicioRepository;
    private final EmbeddingService embeddingService;

    private static final int LIMITE_DEFAULT = 12;

    /**
     * Búsqueda semántica híbrida.
     * Si los embeddings no están listos, delega a búsqueda LIKE tradicional.
     */
    public List<Servicio> buscar(String query) {
        return buscar(query, LIMITE_DEFAULT);
    }

    public List<Servicio> buscar(String query, int limite) {
        if (!embeddingService.isReady()) {
            log.debug("Embeddings no listos, usando búsqueda LIKE como fallback");
            return servicioRepository.buscarParaRAG(query);
        }
        try {
            float[] queryVector = embeddingModel.embed(query);
            return servicioRepository.busquedaHibrida(queryVector, query, limite);
        } catch (Exception e) {
            log.error("Error en búsqueda semántica: {}. Usando fallback.", e.getMessage());
            return servicioRepository.buscarParaRAG(query);
        }
    }
}
```

---

### F3-T8 — Actualizar `ServicioController` para usar búsqueda semántica

**Archivo:** `src/main/java/com/dev/kuntur/controller/ServicioController.java`

Inyectar `BusquedaSemanticaService` y `EmbeddingService`, y actualizar los métodos de búsqueda y creación:

```java
// Agregar a las inyecciones existentes:
private final BusquedaSemanticaService busquedaSemanticaService;
private final EmbeddingService embeddingService;

// Reemplazar el método de búsqueda:
@GetMapping("/servicios/buscar")
public String buscar(@RequestParam(required = false) String q, Model model) {
    List<Servicio> resultados;
    if (q != null && !q.isBlank()) {
        resultados = busquedaSemanticaService.buscar(q);
        model.addAttribute("query", q);
    } else {
        resultados = servicioRepository.findTopServicios();
    }
    model.addAttribute("servicios", resultados);
    model.addAttribute("semanticaActiva", embeddingService.isReady());
    return "servicios/lista";
}

// En el método de creación de servicio, agregar después de guardar:
@PostMapping("/proveedor/servicios")
public String crearServicio(@ModelAttribute Servicio servicio, ...) {
    Servicio saved = servicioService.guardar(servicio);
    // Generar embedding de forma asíncrona
    embeddingService.generarEmbedding(saved);
    return "redirect:/proveedor/servicios";
}
```

---

### F3-T9 — Habilitar scheduling en la aplicación principal

**Archivo:** `src/main/java/com/dev/kuntur/KunturApplication.java`

Agregar la anotación si no está presente:

```java
@SpringBootApplication
@EnableScheduling // AGREGAR ESTA LÍNEA
public class KunturApplication {
    public static void main(String[] args) {
        SpringApplication.run(KunturApplication.class, args);
    }
}
```

**Verificación del Feature 3 completo:**
```bash
./mvnw clean compile -q && echo "COMPILA OK" || echo "ERROR"

# Verificar que el job de indexación corre
./mvnw spring-boot:run &
sleep 90
# Revisar logs — debe aparecer "Indexando N servicios sin embedding..."
kill %1
```

---

## VERIFICACIÓN FINAL INTEGRAL

Ejecutar después de completar los tres features:

```bash
# 1. Build completo
./mvnw clean package -DskipTests -q && echo "BUILD OK" || echo "BUILD FALLÓ"

# 2. Tests
./mvnw test -q && echo "TESTS OK" || echo "TESTS FALLARON"

# 3. Levantar y verificar endpoints
./mvnw spring-boot:run &
sleep 20

# RAG
curl -s -X POST http://localhost:8080/api/ai/chat \
  -H "Content-Type: application/json" \
  -d '{"mensaje":"Busco un plomero"}' | python3 -m json.tool

# Búsqueda semántica
curl -s "http://localhost:8080/servicios/buscar?q=alguien+que+repare+cañerias"

kill %1
```

---

## TROUBLESHOOTING

### pgvector no está disponible

```bash
# Ubuntu/Debian
sudo apt-get install postgresql-16-pgvector

# macOS con Homebrew
brew install pgvector

# Docker — usar imagen con pgvector incluido
# Reemplazar imagen en docker-compose.yml:
# image: ankane/pgvector:latest
```

### Error: `operator does not exist: vector <=> vector`

El tipo `vector` no está registrado. Verificar que `CREATE EXTENSION vector;` se ejecutó en la base de datos correcta (no en `postgres` por defecto sino en la DB del proyecto).

### Embeddings generan error 401

La variable `OPENAI_API_KEY` no está configurada. Los embeddings usan OpenAI, no Groq:

```bash
export OPENAI_API_KEY=sk-...
```

### El LLM inventa servicios que no existen

Verificar que `temperature` está en `0.4` o menos en `application.properties`. Valores altos (`> 0.6`) aumentan la creatividad del modelo y pueden causar alucinaciones sobre el catálogo.

### `@JdbcTypeCode(SqlTypes.VECTOR)` no resuelve

Agregar la dependencia de Hibernate Types si la versión de Hibernate no incluye soporte nativo para vector:

```xml
<dependency>
    <groupId>io.hypersistence</groupId>
    <artifactId>hypersistence-utils-hibernate-62</artifactId>
    <version>3.7.3</version>
</dependency>
```

Y cambiar el mapeo en `Servicio.java`:

```java
@Type(io.hypersistence.utils.hibernate.type.array.FloatArrayType.class)
@Column(columnDefinition = "vector(1536)")
private float[] embedding;
```

---

## APÉNDICE — Variables de entorno requeridas

| Variable | Descripción | Ejemplo |
|---|---|---|
| `GROQ_API_KEY` | API key de Groq para el LLM | `gsk_...` |
| `OPENAI_API_KEY` | API key de OpenAI para embeddings | `sk-...` |
| `DATABASE_URL` | URL de conexión a PostgreSQL | `postgresql://user:pass@host/kuntur` |
| `SPRING_DATASOURCE_URL` | URL en formato Spring | `jdbc:postgresql://host/kuntur` |

---

*Generado para Kuntur v0.2 — Spring Boot 3.5 / Java 21 / Spring AI*
