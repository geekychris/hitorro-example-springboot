package com.hitorro.example.controller;

import com.hitorro.example.service.JvsService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * NLP / NER enrichment of a JVS document. OpenNLP and ONNX models arrive transitively through
 * hitorro-jsontypesystem; this is a thin front for {@link JvsService#enrichDocument}.
 *
 * <p>POST /api/nlp/enrich {@code {"document": {...} | "json": "...", "tags": "basic,segmented,ner"}}
 */
@RestController
@RequestMapping("/api/nlp")
public class NlpController {

    private final JvsService jvs;

    public NlpController(JvsService jvs) {
        this.jvs = jvs;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("typeSystemAvailable", jvs.isTypeSystemAvailable());
        m.put("tags", new String[] {"basic", "segmented", "ner"});
        return ResponseEntity.ok(m);
    }

    @PostMapping("/enrich")
    public ResponseEntity<Map<String, Object>> enrich(@RequestBody JsonNode request) {
        JsonNode doc = request.has("document") ? request.get("document") : request.get("json");
        if (doc == null || doc.isNull()) {
            return ResponseEntity.badRequest().body(Map.of("error", "'document' is required"));
        }
        String json = doc.isString() ? doc.asString() : doc.toString();
        String tags = request.has("tags") && !request.get("tags").isNull() ? request.get("tags").asString() : null;
        return ResponseEntity.ok(jvs.enrichDocument(json, tags));
    }
}
