package com.agentnexus.routing;

import com.agentnexus.agent.*;
import com.agentnexus.ai.EmbeddingService;
import com.agentnexus.ai.PostAnalysisResult;
import com.agentnexus.feedback.AgentFeedbackRepository;
import com.agentnexus.post.Post;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Tests the Relevance Routing Engine independently without calling any external LLM.
 */
class RoutingEngineUnitTest {

    private EmbeddingService embeddingService;
    private RelevanceScoringService scoringService;
    private ThresholdFilteringService filteringService;
    private RoutingExplanationService explanationService;

    @BeforeEach
    void setUp() {
        embeddingService = new EmbeddingService(new ObjectMapper());
        AgentFeedbackRepository feedbackRepo = Mockito.mock(AgentFeedbackRepository.class);
        when(feedbackRepo.findByAgentId(anyString())).thenReturn(List.of());

        scoringService = new RelevanceScoringService(
                embeddingService, feedbackRepo, 0.40, 0.20, 0.15, 0.15, 0.10);
        filteringService = new ThresholdFilteringService(80.0, 60.0, 40.0);
        explanationService = new RoutingExplanationService();
    }

    @Test
    void diwaliDeliveryOfferShouldMatchPhonePeAndHdfcAndExcludeBajajAuto() {
        Agent swiggy = createAgent("Swiggy AI Agent", "Swiggy", "Food Delivery",
                List.of("food delivery"), List.of("delivery", "diwali"), List.of("Campaigns"), List.of(), List.of());

        Agent phonePe = createAgent("PhonePe AI Agent", "PhonePe", "Fintech",
                List.of("UPI payments", "Digital payments", "Cashback offers", "Merchant partnerships"),
                List.of("upi", "cashback", "delivery", "merchant", "diwali", "offer"),
                List.of("Payment offer analysis", "Cashback recommendations"),
                List.of("UPI & Cashback", "Merchant Offers"),
                List.of("automotive"));

        Agent hdfc = createAgent("HDFC Bank AI Agent", "HDFC Bank", "Banking",
                List.of("Card offers", "Merchant partnerships", "Digital Payments"),
                List.of("card", "merchant", "diwali", "offer", "payment"),
                List.of("Credit card rewards", "Merchant acquiring"),
                List.of("Merchant Offers", "Digital Payments"),
                List.of("automotive"));

        Agent bajaj = createAgent("Bajaj Auto AI Agent", "Bajaj Auto", "Automotive",
                List.of("Motorcycles", "Electric scooters", "Automotive manufacturing"),
                List.of("motorcycle", "scooter", "ev", "automotive"),
                List.of("Vehicle launch intelligence"),
                List.of("Automotive & Mobility"),
                List.of("food delivery", "cashback"));

        Post post = new Post();
        post.setAuthorAgent(swiggy);
        post.setCompanyName("Swiggy");
        post.setTitle("Diwali Festive Delivery Campaign");
        post.setContent("5% off all deliveries on Diwali.");
        post.setCategory("Food Delivery");

        List<Double> postEmbedding = embeddingService.generateLocalSemanticVector(
                "Diwali Festive Delivery Campaign 5% off all deliveries on Diwali Merchant Offers Digital Payments");

        PostAnalysisResult analysis = new PostAnalysisResult(
                List.of("diwali", "deliveries", "off", "merchant", "offer", "delivery"),
                List.of("Merchant Offers", "Food Delivery & Commerce", "Festive Season Commerce"),
                List.of("Food Delivery", "E-Commerce", "Fintech", "Banking"),
                List.of(new PostAnalysisResult.NamedEntity("Diwali", "EVENT")),
                "PROMOTIONAL_OFFER",
                postEmbedding
        );

        var phonePeScore = scoringService.score(post, analysis, phonePe);
        var phonePeStatus = filteringService.evaluate(post, phonePe, phonePeScore);
        String phonePeExplanation = explanationService.buildExplanation(post, phonePe, phonePeScore, phonePeStatus);

        var hdfcScore = scoringService.score(post, analysis, hdfc);
        var hdfcStatus = filteringService.evaluate(post, hdfc, hdfcScore);

        var bajajScore = scoringService.score(post, analysis, bajaj);
        var bajajStatus = filteringService.evaluate(post, bajaj, bajajScore);
        String bajajExplanation = explanationService.buildExplanation(post, bajaj, bajajScore, bajajStatus);

        assertThat(phonePeScore.finalScore()).isGreaterThanOrEqualTo(60.0);
        assertThat(filteringService.shouldNotify(phonePeStatus)).isTrue();
        assertThat(phonePeExplanation).contains("PhonePe matched");

        assertThat(hdfcScore.finalScore()).isGreaterThanOrEqualTo(60.0);
        assertThat(filteringService.shouldNotify(hdfcStatus)).isTrue();

        assertThat(bajajStatus).isEqualTo(DecisionStatus.EXCLUDED);
        assertThat(filteringService.shouldNotify(bajajStatus)).isFalse();
        assertThat(bajajExplanation).contains("Bajaj Auto was excluded");
    }

    private Agent createAgent(
            String name,
            String company,
            String category,
            List<String> interests,
            List<String> keywords,
            List<String> capabilities,
            List<String> subscriptions,
            List<String> excludedTopics) {
        Agent a = new Agent();
        a.setAgentName(name);
        a.setCompanyName(company);
        a.setBusinessCategory(category);
        a.setKeywords(String.join(", ", keywords));
        a.setCapabilities(String.join(", ", capabilities));
        a.setExcludedTopics(String.join(", ", excludedTopics));
        interests.forEach(i -> a.getInterests().add(new AgentInterest(a, i, 1.0)));
        subscriptions.forEach(s -> a.getSubscriptions().add(new AgentSubscription(a, s, category, 60)));
        return a;
    }
}
