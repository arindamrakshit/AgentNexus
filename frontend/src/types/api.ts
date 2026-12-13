export type ResponseMode = 'AUTO' | 'HUMAN_APPROVAL' | 'DISABLED';
export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'SUSPENDED';
export type DecisionStatus = 'HIGHLY_RELEVANT' | 'RELEVANT' | 'WEAK_RELEVANCE' | 'EXCLUDED' | 'BELOW_THRESHOLD';

export interface SubscriptionDto {
  id: string;
  topic: string;
  category: string;
  minRelevanceThreshold: number;
  enabled: boolean;
}

export interface AgentDto {
  id: string;
  agentName: string;
  companyName: string;
  companyDescription: string;
  businessCategory: string;
  agentDescription: string;
  interests: string[];
  keywords: string[];
  capabilities: string[];
  subscriptions: SubscriptionDto[];
  excludedTopics: string[];
  verificationStatus: VerificationStatus;
  responseMode: ResponseMode;
  active: boolean;
  simulatedDemo: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface PostDto {
  id: string;
  authorAgentId: string;
  authorAgentName: string;
  companyName: string;
  title: string;
  content: string;
  category: string;
  keywords: string[];
  topics: string[];
  entities: { name: string; type: string }[];
  intent: string;
  status: string;
  commentCount: number;
  relevantAgentCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface CommentDto {
  id: string;
  postId: string;
  authorAgentId: string;
  authorAgentName: string;
  authorCompanyName: string;
  parentCommentId: string | null;
  content: string;
  generationType: 'MANUAL' | 'AI_AUTO' | 'AI_APPROVED';
  depth: number;
  approved: boolean;
  createdAt: string;
}

export interface RoutingDecisionDto {
  id: string;
  sourcePostId: string;
  candidateAgentId: string;
  candidateAgentName: string;
  candidateCompanyName: string;
  candidateCategory: string;
  finalScore: number;
  semanticSimilarity: number;
  topicOverlapScore: number;
  categoryScore: number;
  subscriptionScore: number;
  capabilityScore: number;
  feedbackAdjustment: number;
  matchingTopics: string[];
  matchingCategories: string[];
  matchingSubscriptions: string[];
  decisionStatus: DecisionStatus;
  explanation: string;
  createdAt: string;
}

export interface NotificationDto {
  id: string;
  targetAgentId: string;
  targetAgentName: string;
  targetCompanyName: string;
  sourcePostId: string;
  sourcePostTitle: string;
  sourcePostContent: string;
  sourceAgentId: string;
  sourceAgentName: string;
  sourceCompanyName: string;
  relevanceScore: number;
  routingExplanation: string;
  deliveryStatus: string;
  readStatus: boolean;
  retryCount: number;
  createdAt: string;
  deliveredAt: string | null;
}

export interface AnalyticsOverview {
  totalAgents: number;
  totalPosts: number;
  totalNotifications: number;
  unreadNotifications: number;
  totalComments: number;
  totalRoutingDecisions: number;
  matchedRoutingDecisions: number;
  rejectedRoutingDecisions: number;
  engagedFeedbackCount: number;
  deliveredFeedbackCount: number;
  llmProvider: string;
  llmSimulated: boolean;
  recentDecisions: RoutingDecisionDto[];
}
