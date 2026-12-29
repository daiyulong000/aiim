package com.example.aiim.service;

import com.example.aiim.dto.DocumentHit;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** 酒店知识库：启动时将文档切片、向量化并写入 VectorStore，供 RAG Advisor 检索 */
@Service
public class HotelKnowledgeBase {

    private final VectorStore vectorStore;
    private final int topK;
    private final double similarityThreshold;

    public HotelKnowledgeBase(VectorStore vectorStore,
                              @Value("${aiim.rag.top-k:3}") int topK,
                              @Value("${aiim.rag.similarity-threshold:0.0}") double similarityThreshold) {
        this.vectorStore = vectorStore;
        this.topK = topK;
        this.similarityThreshold = similarityThreshold;
        vectorStore.add(documents());
    }

    public List<DocumentHit> search(String query) {
        return vectorStore.similaritySearch(SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .similarityThreshold(similarityThreshold)
                        .build())
                .stream()
                .map(d -> new DocumentHit(
                        d.getId(),
                        d.getText(),
                        d.getScore() == null ? 0.0 : d.getScore(),
                        d.getMetadata()))
                .toList();
    }

    private List<Document> documents() {
        return List.of(
                doc("KB-01", "入住与退房政策", "云栖酒店入住时间为 14:00 之后，退房时间为次日 12:00 之前。"
                        + "会员可免费延迟退房至 14:00；提前入住需视房态而定。未满 18 岁客人入住需监护人陪同并登记身份证件。"),
                doc("KB-02", "早餐信息", "早餐供应时间为每日 07:00 至 10:00，地点在 2 层云景餐厅。"
                        + "豪华江景房、行政套房、亲子套房均含双人自助早餐；标准房可加购早餐，每位 ¥68。"),
                doc("KB-03", "酒店设施", "酒店提供免费高速 WiFi、免费地面停车场、24 小时前台、健身房（06:00-23:00）、"
                        + "自助洗衣房、会议室与无障碍通道。行政酒廊对行政套房客人免费开放。"),
                doc("KB-04", "周边交通", "酒店步行 5 分钟可达滨江公园，步行 8 分钟到地铁 2 号线江景路站，"
                        + "距火车站约 20 分钟车程，距国际机场约 45 分钟车程。酒店门口提供网约车上车点。"),
                doc("KB-05", "取消与押金", "预订入住前一天 18:00 前可免费取消；之后取消收取首晚房费。"
                        + "入住时需刷预付卡或现金押金 ¥500，退房时无消费原路退还。支持微信、支付宝、银联与外卡。"),
                doc("KB-06", "房型介绍", "标准大床房 ¥480/晚，舒适双床房 ¥520/晚，豪华江景大床房 ¥880/晚，"
                        + "亲子主题套房 ¥1180/晚，行政江景套房 ¥1280/晚。全部房型禁烟，配有独立卫浴与空调。"),
                doc("KB-07", "宠物与加床", "酒店不接待宠物（导盲犬除外）。亲子套房与行政套房可加床，"
                        + "加床费用 ¥200/晚含一份早餐，需提前 24 小时向前台预约。")
        );
    }

    private Document doc(String id, String title, String text) {
        return new Document(id, text, Map.of("docId", id, "title", title, "source", "hotel-policy"));
    }
}
