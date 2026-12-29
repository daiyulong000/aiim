package com.example.aiim.demo;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

/**
 * 本地演示模型：无有效 API Key 时让全部 Spring AI 链路（ChatClient、Advisor、Memory、RAG、流式）可运行。
 * 切换到真实模型只需设置 OPENAI_API_KEY 并令 aiim.demo-mode=false。
 */
public class LocalDemoChatModel implements ChatModel {

    @Override
    public ChatResponse call(Prompt prompt) {
        List<Message> instructions = prompt.getInstructions();
        String lastUser = "";
        StringBuilder allText = new StringBuilder();
        for (Message message : instructions) {
            String content = message.getText() == null ? "" : message.getText();
            allText.append(content).append('\n');
            if ("user".equalsIgnoreCase(message.getMessageType().getValue())) {
                lastUser = content;
            }
        }
        String answer = generate(lastUser, allText.toString(), instructions.size());
        return new ChatResponse(List.of(new Generation(new AssistantMessage(answer))));
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        String text = call(prompt).getResult().getOutput().getText();
        List<ChatResponse> chunks = new ArrayList<>();
        for (int i = 0; i < text.length(); i += 3) {
            String piece = text.substring(i, Math.min(i + 3, text.length()));
            chunks.add(new ChatResponse(List.of(new Generation(new AssistantMessage(piece)))));
        }
        return Flux.fromIterable(chunks);
    }

    private String generate(String user, String allText, int messageCount) {
        if (allText.contains("只返回 JSON") || (allText.contains("JSON") && allText.contains("推荐房型"))) {
            return """
                    {"roomType":"豪华江景大床房","budget":880,"guests":2,
                     "reason":"安静高楼层、含双早、步行 5 分钟到江边，适合休闲入住",
                     "score":95}
                    """.trim();
        }
        if (allText.contains("入住欢迎词") || allText.contains("欢迎词模板")) {
            return "尊敬的贵宾，欢迎入住云栖酒店！已为您备好安静客房与早餐礼遇，祝旅途愉快。";
        }
        if (allText.contains("知识库资料") || allText.contains("Context") || allText.contains(" Retrieved Documents")) {
            return "根据酒店知识库：入住时间为 14:00 后、退房时间为 12:00 前；早餐 07:00-10:00 位于 2 层云景餐厅；"
                    + "酒店提供免费停车、健身房与洗衣服务。您问的是：" + user + "（演示模式回复，配置真实 API Key 后可获得模型自由组织答案）";
        }
        if (messageCount > 2) {
            return "已记住我们前面的对话（共 " + messageCount + " 条消息）。关于「" + user
                    + "」：建议选择含双早的豪华江景房，前台可协助安排延迟退房。";
        }
        if (user.contains("预订") || user.contains("订单") || user.contains("房态") || user.contains("价格")) {
            return "云栖酒店当前可预订房型包括标准大床房(¥480)、豪华江景房(¥880)、亲子套房(¥1280)。"
                    + "您可通过「工具调用」标签让 AI 查询实时房态并完成预订。";
        }
        return "您好，我是云栖酒店 AI 顾问（本地演示模式）。关于「" + user
                + "」：我们提供标准大床房、豪华江景房与亲子套房，含免费 WiFi 与停车。"
                + "设置真实 OPENAI_API_KEY 并关闭 aiim.demo-mode 后即可切换到真实大模型。";
    }
}
