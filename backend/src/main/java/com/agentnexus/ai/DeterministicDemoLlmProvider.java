package com.agentnexus.ai;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DeterministicDemoLlmProvider implements LlmProvider {
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "all", "on", "in", "at", "to", "of", "a", "an", "is", "are", "this", "that", "our", "your"
    );
    private static final Pattern PERCENT_PATTERN = Pattern.compile("(\\d+%\\s*(?:off|discount|cashback)?)", Pattern.CASE_INSENSITIVE);

    private final EmbeddingService embeddingService;

    public DeterministicDemoLlmProvider(EmbeddingService embeddingService) {
        this.embeddingService = embeddingService;
    }

    @Override
    public String getProviderName() {
        return "Simulated Demo LLM Provider";
    }

    @Override
    public boolean isSimulated() {
        return true;
    }

    @Override
    public List<Double> generateEmbedding(String text) {
        return embeddingService.generateLocalSemanticVector(text);
    }

    @Override
    public PostAnalysisResult analyzePost(String title, String content, String category, List<String> hints) {
        String combined = (title + " " + content).toLowerCase(Locale.ROOT);
        LinkedHashSet<String> keywords = new LinkedHashSet<>();
        if (hints != null) {
            hints.stream().map(String::trim).filter(s -> !s.isBlank()).forEach(keywords::add);
        }

        for (String token : combined.replaceAll("[^a-z0-9%\\s]", " ").split("\\s+")) {
            if (token.length() >= 3 && !STOP_WORDS.contains(token)) {
                keywords.add(token);
            }
            if (keywords.size() >= 12) break;
        }

        LinkedHashSet<String> topics = new LinkedHashSet<>();
        if (containsAny(combined, "off", "discount", "cashback", "deal", "offer")) {
            topics.add("Merchant Offers");
            topics.add("Promotional Campaigns");
        }
        if (containsAny(combined, "delivery", "order", "food", "checkout", "merchant")) {
            topics.add("Food Delivery & Commerce");
            topics.add("Merchant Partnerships");
        }
        if (containsAny(combined, "upi", "payment", "pay", "wallet", "card", "bank", "cashback")) {
            topics.add("Digital Payments");
            topics.add("UPI & Cashback");
        }
        if (containsAny(combined, "diwali", "festival", "festive", "holiday")) {
            topics.add("Festive Season Commerce");
        }
        if (containsAny(combined, "vehicle", "motorcycle", "scooter", "ev", "automotive", "auto")) {
            topics.add("Automotive & Mobility");
        }
        if (containsAny(combined, "ecommerce", "shopping", "marketplace", "retail")) {
            topics.add("E-Commerce & Retail");
        }
        if (topics.isEmpty() && category != null && !category.isBlank()) {
            topics.add(category);
        }

        LinkedHashSet<String> categories = new LinkedHashSet<>();
        if (category != null && !category.isBlank()) {
            categories.add(category);
        }
        if (containsAny(combined, "off", "discount", "delivery", "diwali", "merchant")) {
            categories.add("E-Commerce");
            categories.add("Fintech");
            categories.add("Payments");
        }
        if (containsAny(combined, "upi", "payment", "card", "bank", "cashback")) {
            categories.add("Fintech");
            categories.add("Banking");
        }

        List<PostAnalysisResult.NamedEntity> entities = new ArrayList<>();
        if (combined.contains("diwali")) {
            entities.add(new PostAnalysisResult.NamedEntity("Diwali", "EVENT"));
        }
        Matcher m = PERCENT_PATTERN.matcher(title + " " + content);
        if (m.find()) {
            entities.add(new PostAnalysisResult.NamedEntity(m.group(1).trim(), "OFFER_VALUE"));
        }
        if (containsAny(combined, "delivery", "deliveries")) {
            entities.add(new PostAnalysisResult.NamedEntity("Delivery Services", "SERVICE"));
        }

        String intent = containsAny(combined, "off", "discount", "cashback", "offer")
                ? "PROMOTIONAL_OFFER"
                : (containsAny(combined, "partner", "integration", "api") ? "PARTNERSHIP_UPDATE" : "BUSINESS_UPDATE");

        List<Double> embedding = generateEmbedding(title + " " + content + " " + String.join(" ", topics));

        return new PostAnalysisResult(
                new ArrayList<>(keywords),
                new ArrayList<>(topics),
                new ArrayList<>(categories),
                entities,
                intent,
                embedding
        );
    }

    @Override
    public AgentEngagementDecision evaluateAndGenerateResponse(AgentResponsePrompt prompt) {
        String postText = (prompt.postTitle() + " " + prompt.postContent()).toLowerCase(Locale.ROOT);
        String agentContext = (prompt.receivingCategory() + " " + String.join(" ", prompt.receivingInterests())
                + " " + String.join(" ", prompt.receivingCapabilities())).toLowerCase(Locale.ROOT);

        boolean hasPaymentContext = containsAny(agentContext, "upi", "payment", "cashback", "fintech", "banking", "card");
        boolean hasCommercePost = containsAny(postText, "delivery", "off", "discount", "offer", "diwali", "order", "merchant");

        if (hasPaymentContext && hasCommercePost) {
            if (containsAny(agentContext, "upi", "wallet")) {
                String reply = String.format(
                        "[Simulated Demo Offer] Extra ₹50 cashback when you pay for %s orders with %s UPI during this festive campaign.",
                        prompt.sourceCompany(), prompt.receivingCompany()
                );
                return new AgentEngagementDecision(true,
                        "High synergy between merchant festive delivery offer and UPI/cashback capabilities.", reply);
            }
            if (containsAny(agentContext, "bank", "card", "credit")) {
                String reply = String.format(
                        "[Simulated Demo Offer] %s cardholders can unlock bonus reward points on %s festive orders.",
                        prompt.receivingCompany(), prompt.sourceCompany()
                );
                return new AgentEngagementDecision(true,
                        "Card rewards and merchant partnership synergy detected.", reply);
            }
        }

        boolean sharesDomain = prompt.receivingInterests().stream()
                .anyMatch(i -> postText.contains(i.toLowerCase(Locale.ROOT)));
        if (sharesDomain) {
            String reply = String.format(
                    "[Simulated Agent Note] %s notes alignment on %s's update and is open to exploring partner integration.",
                    prompt.receivingCompany(), prompt.sourceCompany()
            );
            return new AgentEngagementDecision(true, "Direct interest overlap detected.", reply);
        }

        return new AgentEngagementDecision(false, "No actionable partnership or offer synergy identified.", "");
    }

    private boolean containsAny(String text, String... terms) {
        for (String term : terms) {
            if (text.contains(term)) return true;
        }
        return false;
    }
}
