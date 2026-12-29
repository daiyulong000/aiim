package com.example.aiim.service;

import com.example.aiim.dto.AgentResponse;
import com.example.aiim.dto.DocumentHit;
import com.example.aiim.dto.HotelRecommendation;
import com.example.aiim.dto.PromptTemplateRequest;
import com.example.aiim.dto.PromptTemplateResponse;
import com.example.aiim.dto.RecommendationRequest;
import com.example.aiim.model.Booking;
import com.example.aiim.model.Room;
import com.example.aiim.tool.HotelTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.MemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 汇总 Spring AI 各核心能力，围绕酒店业务提供统一服务入口 */
@Service
public class HotelAiService {

    private static final Pattern ROOM_ID = Pattern.compile("R\\d{3}", Pattern.CASE_INSENSITIVE);
    private static final Pattern NIGHTS = Pattern.compile("(\\d+)\\s*晚");

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final QuestionAnswerAdvisor questionAnswerAdvisor;
    private final HotelKnowledgeBase knowledgeBase;
    private final HotelTools hotelTools;
    private final HotelService hotelService;
    private final boolean demoMode;

    public HotelAiService(ChatClient chatClient,
                          ChatMemory chatMemory,
                          QuestionAnswerAdvisor questionAnswerAdvisor,
                          HotelKnowledgeBase knowledgeBase,
                          HotelTools hotelTools,
                          HotelService hotelService,
                          @Value("${aiim.demo-mode:true}") boolean demoMode) {
        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
        this.questionAnswerAdvisor = questionAnswerAdvisor;
        this.knowledgeBase = knowledgeBase;
        this.hotelTools = hotelTools;
        this.hotelService = hotelService;
        this.demoMode = demoMode;
    }

    /** 1. 基础对话：ChatClient + 默认 System Prompt */
    public String chat(String message) {
        return chatClient.prompt().user(message).call().content();
    }

    /** 2. 流式输出：返回 Flux<String>，Controller 以 SSE 逐块推送 */
    public Flux<String> stream(String message) {
        return chatClient.prompt().user(message).stream().content();
    }

    /** 3. PromptTemplate：先渲染模板，再交给 ChatClient */
    public PromptTemplateResponse renderWelcome(PromptTemplateRequest request) {
        String template = """
                你是云栖酒店礼宾部。请为客人 {guestName} 生成一段入住欢迎词，
                房型为 {roomType}，入住 {nights} 晚，入住事由：{occasion}。
                语气温暖专业，控制在 80 字以内。
                """;
        String rendered = PromptTemplate.builder().template(template).build().render(Map.of(
                "guestName", request.guestName() == null ? "贵宾" : request.guestName(),
                "roomType", request.roomType() == null ? "豪华江景大床房" : request.roomType(),
                "nights", request.nights(),
                "occasion", request.occasion() == null ? "休闲度假" : request.occasion()
        ));
        return new PromptTemplateResponse(rendered, chatClient.prompt().user(rendered).call().content());
    }

    /** 4. 结构化输出：.entity() 将模型返回自动绑定为 Java record */
    public HotelRecommendation recommend(RecommendationRequest request) {
        String prompt = """
                请根据客人需求推荐一个最合适的云栖酒店房型。
                入住人数：%d 人，每晚预算不超过 ¥%.0f，需求：%s
                只返回 JSON，不要 Markdown 代码块，字段固定为 roomType、budget、guests、reason、score。
                """.formatted(request.guests(), request.budget(), request.query());
        return chatClient.prompt().user(prompt).call().entity(HotelRecommendation.class);
    }

    /** 5. 对话记忆：MessageChatMemoryAdvisor + conversationId 隔离多轮上下文 */
    public String chatWithMemory(String sessionId, String message) {
        MessageChatMemoryAdvisor advisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        return chatClient.prompt()
                .advisors(spec -> spec.param(MemoryAdvisor.CONVERSATION_ID, sessionId).advisors(advisor))
                .user(message)
                .call()
                .content();
    }

    /** 6. 工具调用：真实模型由 LLM 自主选工具；演示模式按关键词调用同一批 @Tool */
    public AgentResponse agent(String message) {
        if (!demoMode) {
            String answer = chatClient.prompt()
                    .user(message)
                    .toolCallbacks(ToolCallbacks.from(hotelTools))
                    .call()
                    .content();
            return new AgentResponse(answer, List.of("ToolCallbacks.from(hotelTools) -> 模型自主决策调用 @Tool"));
        }
        return demoAgent(message);
    }

    /** 7. RAG 问答：QuestionAnswerAdvisor 自动检索向量库并注入上下文 */
    public String answerWithRag(String question) {
        return chatClient.prompt()
                .advisors(questionAnswerAdvisor)
                .user(question)
                .call()
                .content();
    }

    /** 7b. 直接查看向量检索命中结果，便于理解 RAG 内部机制 */
    public List<DocumentHit> searchKnowledge(String query) {
        return knowledgeBase.search(query);
    }

    private AgentResponse demoAgent(String message) {
        List<String> calls = new ArrayList<>();
        String answer;
        if (message.contains("订单")) {
            String bookingId = message.replaceAll("[^A-Za-z0-9-]", "");
            answer = hotelTools.getBooking(bookingId);
            calls.add("getBooking(bookingId=%s)".formatted(bookingId));
        } else if (message.contains("可订") || message.contains("房态") || message.contains("有哪些房")) {
            List<Room> rooms = hotelTools.listAvailableRooms(2, 2000);
            calls.add("listAvailableRooms(guests=2, maxPrice=2000)");
            answer = "当前可预订房型共 " + rooms.size() + " 间：" + rooms.stream()
                    .map(r -> r.name() + "(¥" + r.pricePerNight() + "/" + r.id() + ")")
                    .reduce((a, b) -> a + "；" + b).orElse("暂无");
        } else if (message.contains("价格") || message.contains("多少钱")) {
            String roomId = extractRoomId(message, "R201");
            answer = hotelTools.getRoomPrice(roomId);
            calls.add("getRoomPrice(roomId=%s)".formatted(roomId));
        } else if (message.contains("预订") || message.contains("下单") || message.contains("订房")) {
            String roomId = extractRoomId(message, "R201");
            if (hotelService.findRoomById(roomId).map(r -> !r.available()).orElse(true)) {
                roomId = hotelService.findAvailableRooms(2, 2000).stream()
                        .findFirst().map(Room::id).orElse(roomId);
            }
            String guest = "演示客人";
            int nights = extractNights(message, 2);
            Booking booking = hotelTools.bookRoom(roomId, guest, nights);
            calls.add("bookRoom(roomId=%s, guestName=%s, nights=%d)".formatted(roomId, guest, nights));
            answer = "已通过 @Tool 完成预订：订单号 " + booking.id() + "，" + booking.roomName()
                    + "，" + booking.nights() + " 晚，总计 ¥" + booking.totalPrice();
        } else {
            answer = "我可调用以下 @Tool：查可订房型、查房价、创建预订、查订单。请试试「查询可订房型」或「预订 R201 2 晚」。";
        }
        return new AgentResponse(answer, calls);
    }

    private String extractRoomId(String message, String fallback) {
        Matcher m = ROOM_ID.matcher(message.toUpperCase());
        return m.find() ? m.group() : fallback;
    }

    private int extractNights(String message, int fallback) {
        Matcher m = NIGHTS.matcher(message);
        return m.find() ? Integer.parseInt(m.group(1)) : fallback;
    }
}
