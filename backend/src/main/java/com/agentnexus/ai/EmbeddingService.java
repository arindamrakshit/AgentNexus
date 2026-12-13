package com.agentnexus.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class EmbeddingService {
    private static final int DIMENSIONS = 128;
    private static final Map<String, List<String>> CONCEPT_SYNONYMS = Map.ofEntries(
            Map.entry("diwali", List.of("festival", "festive", "seasonal", "promotion", "retail", "commerce")),
            Map.entry("delivery", List.of("food", "commerce", "merchant", "checkout", "order", "ecommerce", "retail")),
            Map.entry("deliveries", List.of("delivery", "food", "commerce", "merchant", "checkout", "order")),
            Map.entry("off", List.of("discount", "offer", "cashback", "promotion", "deal", "savings")),
            Map.entry("discount", List.of("offer", "cashback", "promotion", "deal", "merchant", "savings")),
            Map.entry("offer", List.of("discount", "cashback", "promotion", "deal", "merchant", "payment")),
            Map.entry("upi", List.of("payment", "digital", "fintech", "cashback", "checkout", "merchant", "banking")),
            Map.entry("payment", List.of("upi", "digital", "fintech", "cashback", "card", "banking", "merchant")),
            Map.entry("payments", List.of("payment", "upi", "digital", "fintech", "cashback", "card", "banking")),
            Map.entry("cashback", List.of("offer", "discount", "upi", "payment", "rewards", "fintech", "card")),
            Map.entry("merchant", List.of("commerce", "retail", "payment", "partnership", "checkout", "offer")),
            Map.entry("bank", List.of("banking", "fintech", "card", "payment", "credit", "rewards", "finance")),
            Map.entry("banking", List.of("bank", "fintech", "card", "payment", "credit", "finance")),
            Map.entry("card", List.of("credit", "debit", "banking", "payment", "rewards", "offer", "cashback")),
            Map.entry("ecommerce", List.of("retail", "commerce", "shopping", "checkout", "delivery", "marketplace")),
            Map.entry("automotive", List.of("vehicle", "motorcycle", "scooter", "ev", "mobility", "auto")),
            Map.entry("motorcycle", List.of("automotive", "vehicle", "bike", "mobility", "auto")),
            Map.entry("scooter", List.of("automotive", "vehicle", "ev", "mobility", "auto"))
    );

    private final ObjectMapper objectMapper;

    public EmbeddingService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<Double> generateLocalSemanticVector(String text) {
        double[] vec = new double[DIMENSIONS];
        if (text == null || text.isBlank()) {
            return toList(vec);
        }
        String[] tokens = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").split("\\s+");
        for (String token : tokens) {
            if (token.length() < 2) continue;
            addTokenToVector(vec, token, 1.0);
            List<String> related = CONCEPT_SYNONYMS.get(token);
            if (related != null) {
                for (String syn : related) {
                    addTokenToVector(vec, syn, 0.55);
                }
            }
        }
        normalize(vec);
        return toList(vec);
    }

    public double cosineSimilarity(List<Double> a, List<Double> b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty() || a.size() != b.size()) {
            return 0.0;
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.size(); i++) {
            double va = a.get(i);
            double vb = b.get(i);
            dot += va * vb;
            normA += va * va;
            normB += vb * vb;
        }
        if (normA == 0.0 || normB == 0.0) return 0.0;
        return Math.max(0.0, Math.min(1.0, dot / (Math.sqrt(normA) * Math.sqrt(normB))));
    }

    public String serialize(List<Double> vector) {
        try {
            return objectMapper.writeValueAsString(vector);
        } catch (Exception e) {
            return "[]";
        }
    }

    public List<Double> deserialize(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private void addTokenToVector(double[] vec, String token, double weight) {
        int h1 = Math.floorMod(token.hashCode(), DIMENSIONS);
        int h2 = Math.floorMod((token + "_bi").hashCode(), DIMENSIONS);
        vec[h1] += weight;
        vec[h2] += weight * 0.5;
    }

    private void normalize(double[] vec) {
        double sumSq = 0.0;
        for (double v : vec) sumSq += v * v;
        if (sumSq == 0.0) return;
        double norm = Math.sqrt(sumSq);
        for (int i = 0; i < vec.length; i++) vec[i] /= norm;
    }

    private List<Double> toList(double[] vec) {
        List<Double> list = new ArrayList<>(vec.length);
        for (double v : vec) list.add(v);
        return list;
    }
}
