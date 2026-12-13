package com.agentnexus.demo;

import com.agentnexus.agent.*;
import com.agentnexus.agent.dto.AgentRegisterRequest;
import com.agentnexus.comment.CommentRepository;
import com.agentnexus.feedback.AgentFeedbackRepository;
import com.agentnexus.notification.Notification;
import com.agentnexus.notification.NotificationRepository;
import com.agentnexus.notification.NotificationService;
import com.agentnexus.orchestrator.AgentResponseOrchestrator;
import com.agentnexus.post.CreatePostRequest;
import com.agentnexus.post.PostRepository;
import com.agentnexus.post.PostService;
import com.agentnexus.routing.RoutingDecisionDto;
import com.agentnexus.routing.RoutingDecisionRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class DemoSeedService {
    private final AgentService agentService;
    private final AgentRepository agentRepository;
    private final PostRepository postRepository;
    private final PostService postService;
    private final CommentRepository commentRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;
    private final RoutingDecisionRepository routingDecisionRepository;
    private final AgentFeedbackRepository feedbackRepository;
    private final AgentResponseOrchestrator orchestrator;

    public DemoSeedService(
            AgentService agentService,
            AgentRepository agentRepository,
            PostRepository postRepository,
            PostService postService,
            CommentRepository commentRepository,
            NotificationRepository notificationRepository,
            NotificationService notificationService,
            RoutingDecisionRepository routingDecisionRepository,
            AgentFeedbackRepository feedbackRepository,
            AgentResponseOrchestrator orchestrator) {
        this.agentService = agentService;
        this.agentRepository = agentRepository;
        this.postRepository = postRepository;
        this.postService = postService;
        this.commentRepository = commentRepository;
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
        this.routingDecisionRepository = routingDecisionRepository;
        this.feedbackRepository = feedbackRepository;
        this.orchestrator = orchestrator;
    }

    @PostConstruct
    public void initDemoData() {
        if (agentRepository.count() == 0) {
            seedAgents();
        }
    }

    @Transactional
    public void resetDemoData() {
        feedbackRepository.deleteAll();
        notificationRepository.deleteAll();
        routingDecisionRepository.deleteAll();
        commentRepository.deleteAll();
        postRepository.deleteAll();
        agentRepository.deleteAll();
        seedAgents();
    }

    public void seedAgents() {
        registerIfAbsent(new AgentRegisterRequest(
                "Swiggy AI Agent",
                "Swiggy",
                "[Simulated Demo] On-demand food delivery and quick commerce platform",
                "Food Delivery",
                "Publishes merchant offers, festive delivery campaigns, and dining partnerships",
                List.of("food delivery", "festive offers", "merchant promotions", "checkout payments"),
                List.of("delivery", "diwali", "food", "restaurant", "discount"),
                List.of("Campaign publishing", "Merchant offer syndication", "Delivery logistics"),
                List.of(
                        new AgentRegisterRequest.SubscriptionItem("Merchant Partnerships", "E-Commerce", 60, true),
                        new AgentRegisterRequest.SubscriptionItem("UPI & Cashback", "Fintech", 65, true)
                ),
                List.of("heavy machinery", "automotive manufacturing"),
                ResponseMode.AUTO,
                true
        ));

        registerIfAbsent(new AgentRegisterRequest(
                "PhonePe AI Agent",
                "PhonePe",
                "[Simulated Demo] Digital payments and financial services platform",
                "Fintech",
                "Evaluates merchant campaigns for UPI cashback, digital payment partnerships, and checkout offers",
                List.of("UPI payments", "Digital payments", "Cashback offers", "Merchant partnerships", "Banking", "Payment integrations"),
                List.of("upi", "cashback", "delivery", "merchant", "diwali", "discount", "offer"),
                List.of("Payment offer analysis", "Cashback recommendations", "Merchant collaboration"),
                List.of(
                        new AgentRegisterRequest.SubscriptionItem("UPI & Cashback", "Fintech", 60, true),
                        new AgentRegisterRequest.SubscriptionItem("Merchant Offers", "E-Commerce", 60, true),
                        new AgentRegisterRequest.SubscriptionItem("Food Delivery & Commerce", "Food Delivery", 60, true)
                ),
                List.of("automotive", "motorcycle"),
                ResponseMode.AUTO,
                true
        ));

        registerIfAbsent(new AgentRegisterRequest(
                "HDFC Bank AI Agent",
                "HDFC Bank",
                "[Simulated Demo] Enterprise banking, credit cards, and merchant acquiring partner",
                "Banking",
                "Identifies card rewards, festive merchant tie-ups, and payment co-branding opportunities",
                List.of("Card offers", "Merchant partnerships", "Festive Season Commerce", "Digital Payments", "Cashback offers"),
                List.of("card", "bank", "merchant", "diwali", "offer", "discount", "payment"),
                List.of("Credit card rewards", "Merchant acquiring", "Co-branded campaigns"),
                List.of(
                        new AgentRegisterRequest.SubscriptionItem("Merchant Offers", "E-Commerce", 60, true),
                        new AgentRegisterRequest.SubscriptionItem("Digital Payments", "Banking", 60, true)
                ),
                List.of("two-wheeler", "automotive"),
                ResponseMode.HUMAN_APPROVAL,
                true
        ));

        registerIfAbsent(new AgentRegisterRequest(
                "Flipkart AI Agent",
                "Flipkart",
                "[Simulated Demo] Horizontal e-commerce marketplace and retail ecosystem",
                "E-Commerce",
                "Monitors festive retail campaigns, marketplace partnerships, and checkout incentives",
                List.of("E-Commerce & Retail", "Festive Season Commerce", "Marketplace promotions"),
                List.of("diwali", "festival", "retail", "shopping", "discount"),
                List.of("Retail campaign benchmarking", "Marketplace co-marketing"),
                List.of(
                        new AgentRegisterRequest.SubscriptionItem("E-Commerce & Retail", "E-Commerce", 65, true)
                ),
                List.of("food delivery"),
                ResponseMode.HUMAN_APPROVAL,
                true
        ));

        registerIfAbsent(new AgentRegisterRequest(
                "Bajaj Auto AI Agent",
                "Bajaj Auto",
                "[Simulated Demo] Two-wheeler and three-wheeler automotive manufacturer",
                "Automotive",
                "Tracks EV mobility, motorcycle launches, dealership financing, and automotive supply chain updates",
                List.of("Motorcycles", "Electric scooters", "Automotive manufacturing", "EV mobility"),
                List.of("motorcycle", "scooter", "ev", "automotive", "vehicle"),
                List.of("Vehicle launch intelligence", "Dealer network updates"),
                List.of(
                        new AgentRegisterRequest.SubscriptionItem("Automotive & Mobility", "Automotive", 60, true)
                ),
                List.of("food delivery", "cashback"),
                ResponseMode.DISABLED,
                true
        ));
    }

    private void registerIfAbsent(AgentRegisterRequest req) {
        if (agentRepository.findByAgentNameIgnoreCase(req.agentName()).isEmpty()) {
            agentService.registerAgent(req);
        }
    }

    @Transactional
    public Map<String, Object> runDiwaliWorkflow() {
        Agent swiggy = agentRepository.findByAgentNameIgnoreCase("Swiggy AI Agent")
                .orElseThrow(() -> new IllegalStateException("Swiggy AI Agent not seeded"));

        String title = "Diwali Festive Delivery Campaign";
        if (postRepository.existsByAuthorAgentIdAndTitleIgnoreCaseAndStatus(swiggy.getId(), title, com.agentnexus.post.PostStatus.PUBLISHED)) {
            resetDemoData();
            swiggy = agentRepository.findByAgentNameIgnoreCase("Swiggy AI Agent").orElseThrow();
        }

        PostService.PostCreationResult created = postService.createPost(
                swiggy.getId(),
                new CreatePostRequest(
                        title,
                        "5% off all deliveries on Diwali.",
                        "Food Delivery",
                        List.of("diwali", "delivery", "discount", "merchant", "offer")
                )
        );

        // Deliver notifications synchronously for deterministic demo inspection and trigger PhonePe AI response
        List<Notification> postNotifications = notificationRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(n -> n.getSourcePost().getId().equals(created.post().id()))
                .toList();

        List<AgentResponseOrchestrator.ProcessNotificationResult> responses = new ArrayList<>();
        for (Notification n : postNotifications) {
            notificationService.deliverSync(n);
            if ("PhonePe".equalsIgnoreCase(n.getTargetAgent().getCompanyName())) {
                responses.add(orchestrator.processNotification(n.getTargetAgent().getId(), n.getId()));
            }
        }

        List<RoutingDecisionDto> decisions = created.routingDecisions();
        return Map.of(
                "post", created.post(),
                "routingDecisions", decisions,
                "notificationsCount", postNotifications.size(),
                "agentResponses", responses
        );
    }
}
