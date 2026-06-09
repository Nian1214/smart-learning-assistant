package com.learning.assistant.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

@Service
public class AIService {
    
    private static final Logger logger = LoggerFactory.getLogger(AIService.class);
    
    @Autowired
    private com.learning.assistant.config.ApiConfig apiConfig;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // 原有的处理方法
    public Map<String, Object> processContent(String content, String taskType) throws Exception {
        logger.info("开始处理任务类型: {}", taskType);
        
        // 检查API Key是否配置
        if (apiConfig.getApiKey() == null || apiConfig.getApiKey().trim().isEmpty()) {
            // 如果没有配置API Key，使用模拟数据
            return generateMockData(taskType, content);
        }
        
        try {
            String aiResponse = callAI(content, taskType);
            logger.info("AI响应接收完成");
            return parseAIResponse(aiResponse, taskType);
        } catch (Exception e) {
            logger.error("调用AI API失败，使用模拟数据", e);
            return generateMockData(taskType, content);
        }
    }
    
    // 新增：支持题目配置的处理方法
    public Map<String, Object> processContent(String content, String taskType, 
                                            int choiceCount, int shortCount, 
                                            int tfCount, int fillCount) throws Exception {
        logger.info("开始处理题目生成任务，配置: 选择{}题, 简答{}题, 判断{}题, 填空{}题", 
                   choiceCount, shortCount, tfCount, fillCount);
        
        if (choiceCount + shortCount + tfCount + fillCount == 0) {
            throw new IllegalArgumentException("题目数量不能为0");
        }
        
        // 检查API Key是否配置
        if (apiConfig.getApiKey() == null || apiConfig.getApiKey().trim().isEmpty()) {
            // 如果没有配置API Key，使用模拟数据
            return generateMockQuestionsWithConfig(content, choiceCount, shortCount, tfCount, fillCount);
        }
        
        try {
            String aiResponse = callAIWithQuestionConfig(content, choiceCount, shortCount, tfCount, fillCount);
            logger.info("AI响应接收完成");
            return parseAIResponse(aiResponse, taskType);
        } catch (Exception e) {
            logger.error("调用AI API失败，使用模拟数据", e);
            return generateMockQuestionsWithConfig(content, choiceCount, shortCount, tfCount, fillCount);
        }
    }
    
    private String callAI(String content, String taskType) throws Exception {
        String prompt = buildPrompt(content, taskType);
        logger.debug("构建的提示词: {}", prompt);
        
        Map<String, Object> requestBody = new HashMap<>();

        requestBody.put("model", apiConfig.getModelName());
        requestBody.put("temperature", 0.3);
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(apiConfig.getApiUrl());
            post.setHeader("Authorization", "Bearer " + apiConfig.getApiKey()); // 火山方舟的 API-KEY
            post.setHeader("X-Volc-Access-Key", apiConfig.getVolcAccessKey()); // 添加火山 Access Key

            String jsonBody = objectMapper.writeValueAsString(requestBody);
            post.setEntity(new StringEntity(jsonBody, "UTF-8"));
            
            try (CloseableHttpResponse response = client.execute(post)) {
                int statusCode = response.getStatusLine().getStatusCode();
                if (statusCode != 200) {
                    throw new RuntimeException("AI API请求失败，状态码: " + statusCode);
                }
                
                String responseBody = EntityUtils.toString(response.getEntity());
                logger.debug("AI响应: {}", responseBody);
                return extractContentFromResponse(responseBody);
            }
        }
    }
    
    // 新增：支持题目配置的API调用
    private String callAIWithQuestionConfig(String content, int choiceCount, int shortCount, 
                                          int tfCount, int fillCount) throws Exception {
        String prompt = buildQuestionPromptWithConfig(content, choiceCount, shortCount, tfCount, fillCount);
        logger.debug("构建的提示词: {}", prompt);
        
        Map<String, Object> requestBody = new HashMap<>();

        requestBody.put("model", apiConfig.getModelName());
        requestBody.put("temperature", 0.3);
        
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(apiConfig.getApiUrl());
            post.setHeader("Authorization", "Bearer " + apiConfig.getApiKey()); // 火山方舟的 API-KEY
            post.setHeader("X-Volc-Access-Key", apiConfig.getVolcAccessKey()); // 添加火山 Access Key

            String jsonBody = objectMapper.writeValueAsString(requestBody);
            post.setEntity(new StringEntity(jsonBody, "UTF-8"));
            
            try (CloseableHttpResponse response = client.execute(post)) {
                int statusCode = response.getStatusLine().getStatusCode();
                if (statusCode != 200) {
                    throw new RuntimeException("AI API请求失败，状态码: " + statusCode);
                }
                
                String responseBody = EntityUtils.toString(response.getEntity());
                logger.debug("AI响应: {}", responseBody);
                return extractContentFromResponse(responseBody);
            }
        }
    }
    
    // 生成模拟数据的方法
    private Map<String, Object> generateMockData(String taskType, String content) {
        Map<String, Object> result = new HashMap<>();
        
        // 根据内容生成一些基础信息
        String sampleText = content.length() > 100 ? content.substring(0, 100) + "..." : content;
        
        switch (taskType) {
            case "knowledge":
                result.put("knowledgePoints", generateMockKnowledgePoints(sampleText));
                break;
            case "framework":
                result.put("frameworkPoints", generateMockFrameworkPoints(sampleText));
                break;
            case "questions":
                result.put("questions", generateMockQuestions(sampleText));
                break;
        }
        
        return result;
    }
    
    // 新增：支持题目配置的模拟数据生成
    private Map<String, Object> generateMockQuestionsWithConfig(String content, int choiceCount, int shortCount, 
                                                              int tfCount, int fillCount) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> questions = new ArrayList<>();
        
        String sampleText = content.length() > 100 ? content.substring(0, 100) + "..." : content;
        
        // 生成选择题
        for (int i = 0; i < choiceCount; i++) {
            Map<String, Object> question = new HashMap<>();
            question.put("question", "选择题示例 " + (i + 1) + ": 文档主要讨论什么？");
            question.put("options", Arrays.asList("A.选项A", "B.选项B", "C.选项C", "D.选项D"));
            question.put("answer", "C.选项C");
            question.put("explanation", "这是基于文档内容的模拟解析。文档包含: " + sampleText);
            question.put("type", "choice");
            questions.add(question);
        }
        
        // 生成简答题
        for (int i = 0; i < shortCount; i++) {
            Map<String, Object> question = new HashMap<>();
            question.put("question", "简答题示例 " + (i + 1) + ": 请简述文档的主要内容");
            question.put("answer", "文档主要讨论了相关领域的基础理论和实践应用。具体内容涉及: " + sampleText);
            question.put("explanation", "评分要点：内容完整、表述准确、逻辑清晰");
            question.put("type", "short");
            questions.add(question);
        }
        
        // 生成判断题
        for (int i = 0; i < tfCount; i++) {
            Map<String, Object> question = new HashMap<>();
            question.put("question", "判断题示例 " + (i + 1) + ": 文档中提到的主要观点是否正确？");
            question.put("options", Arrays.asList("A.正确", "B.错误"));
            question.put("answer", i % 2 == 0 ? "A.正确" : "B.错误");
            question.put("explanation", "基于文档内容的判断分析");
            question.put("type", "true_false");
            questions.add(question);
        }
        
        // 生成填空题
        for (int i = 0; i < fillCount; i++) {
            Map<String, Object> question = new HashMap<>();
            question.put("question", "填空题示例 " + (i + 1) + ": 文档的核心概念是______");
            question.put("answer", "核心概念" + (i + 1));
            question.put("explanation", "文档中明确提到的核心概念");
            question.put("type", "fill_blank");
            questions.add(question);
        }
        
        result.put("questions", questions);
        return result;
    }
    private List<Map<String, Object>> generateMockKnowledgePoints(String sampleText) {
        List<Map<String, Object>> knowledgePoints = new ArrayList<>();

        // 模块1：基本类型的封装类
        Map<String, Object> module1 = new HashMap<>();
        module1.put("module", "一、基本类型的封装类");
        module1.put("points", Arrays.asList(
                "8个基本类型均有对应封装类：byte→Byte、short→Short、int→Integer、long→Long、char→Character、float→Float、double→Double、boolean→Boolean",
                "封装类作用：将基本类型值封装为对象，支持对象级操作（如集合存储）",
                "自动装箱：基本类型自动转封装类对象（如 Integer obj = 10;）",
                "自动拆箱：封装类对象自动转基本类型（如 int a = obj;）",
                "基本类型转字符串：String.valueOf(123)、Integer.toString(123)、123 + \"\"",
                "字符串转基本类型：Integer.parseInt(\"456\")、new Integer(\"456\")"
        ));
        module1.put("keyConcepts", Arrays.asList("自动装箱拆箱", "类型转换", "8种对应关系"));
        module1.put("memoryTips", "记忆口诀：8种类型对应8个封装类，JDK1.5支持自动装箱拆箱");
        knowledgePoints.add(module1);

        // 模块2：Object类
        Map<String, Object> module2 = new HashMap<>();
        module2.put("module", "二、Object类");
        module2.put("points", Arrays.asList(
                "Object是所有Java类的顶级父类，所有类直接/间接继承它",
                "equals(Object obj)：默认比较对象地址，子类可重写（如Integer、String重写后比较内容）",
                "toString()：默认返回\"类名@哈希码\"，子类可重写以自定义对象描述",
                "hashCode()：返回对象哈希码，用于哈希集合（如HashMap）的存储逻辑",
                "clone()：创建对象副本（需实现Cloneable接口）"
        ));
        module2.put("keyConcepts", Arrays.asList("顶级父类", "equals方法", "toString方法", "hashCode方法"));
        module2.put("memoryTips", "重点掌握equals、toString、hashCode三个核心方法的作用和重写规则");
        knowledgePoints.add(module2);

        // 模块3：字符串类
        Map<String, Object> module3 = new HashMap<>();
        module3.put("module", "三、字符串类");
        module3.put("points", Arrays.asList(
                "String类：不可变字符串，创建后内容不可修改，修改时生成新字符串对象",
                "适用场景：字符串不频繁修改（如常量定义、配置项）",
                "StringBuffer：线程安全，性能稍低，适用于多线程环境（如日志拼接）",
                "StringBuilder：非线程安全，性能更优，适用于单线程环境（如普通业务逻辑拼接）",
                "核心方法：append()（追加）、insert()（插入）、reverse()（反转）、substring()（截取）"
        ));
        module3.put("keyConcepts", Arrays.asList("String不可变", "StringBuffer线程安全", "StringBuilder高性能"));
        module3.put("memoryTips", "StringBuilder单线程用，StringBuffer多线程用，String不修改用");
        knowledgePoints.add(module3);

        return knowledgePoints;
    }

    private List<Map<String, Object>> generateMockFrameworkPoints(String sampleText) {
        List<Map<String, Object>> frameworkPoints = new ArrayList<>();

        Map<String, Object> point1 = new HashMap<>();
        point1.put("topic", "主要概念");
        point1.put("subtopics", Arrays.asList("基础理论", "应用场景"));
        point1.put("keyConcepts", Arrays.asList("核心概念1", "核心概念2"));
        point1.put("details", "这是基于文档内容提取的主要知识点。文档内容包含: " + sampleText);
        frameworkPoints.add(point1);

        Map<String, Object> point2 = new HashMap<>();
        point2.put("topic", "关键技术");
        point2.put("subtopics", Arrays.asList("实现方法", "优化策略"));
        point2.put("keyConcepts", Arrays.asList("技术要点1", "技术要点2"));
        point2.put("details", "文档中涉及的关键技术和方法。");
        frameworkPoints.add(point2);

        return frameworkPoints;
    }
    
    private List<Map<String, Object>> generateMockQuestions(String sampleText) {
        List<Map<String, Object>> questions = new ArrayList<>();
        
        // 选择题
        Map<String, Object> q1 = new HashMap<>();
        q1.put("question", "文档主要讨论的核心内容是什么？");
        q1.put("options", Arrays.asList("A.技术实现", "B.理论分析", "C.应用案例", "D.综合讨论"));
        q1.put("answer", "D.综合讨论");
        q1.put("explanation", "文档内容涉及多个方面的综合讨论");
        q1.put("type", "choice");
        questions.add(q1);
        
        Map<String, Object> q2 = new HashMap<>();
        q2.put("question", "以下哪项是文档中提到的关键技术？");
        q2.put("options", Arrays.asList("A.机器学习", "B.区块链", "C.云计算", "D.大数据"));
        q2.put("answer", "A.机器学习");
        q2.put("explanation", "文档中重点讨论了机器学习相关技术");
        q2.put("type", "choice");
        questions.add(q2);
        
        // 简答题
        Map<String, Object> q3 = new HashMap<>();
        q3.put("question", "请简述文档的主要观点");
        q3.put("answer", "文档主要讨论了相关领域的基础理论和实践应用");
        q3.put("explanation", "需要结合文档具体内容进行回答");
        q3.put("type", "short");
        questions.add(q3);
        
        return questions;
    }
    
    private String buildPrompt(String content, String taskType) {
        String fullContent = content;

        switch (taskType) {
            case "knowledge":
                return "请严格按以下JSON格式从学习资料中提取可直接背诵的知识点：\n\n" +
                        "{\n" +
                        "  \"knowledgePoints\": [\n" +
                        "    {\n" +
                        "      \"module\": \"模块名称\",\n" +
                        "      \"points\": [\n" +
                        "        \"知识点1的具体描述\",\n" +
                        "        \"知识点2的具体描述\",\n" +
                        "        \"知识点3的具体描述\"\n" +
                        "      ],\n" +
                        "      \"keyConcepts\": [\"核心概念1\", \"核心概念2\"],\n" +
                        "      \"memoryTips\": \"记忆技巧或重点提示\"\n" +
                        "    }\n" +
                        "  ]\n" +
                        "}\n\n" +
                        "要求：\n" +
                        "1. 必须是有效的JSON格式\n" +
                        "2. 不要包含任何其他文字\n" +
                        "3. 知识点要具体、可直接背诵，不要抽象框架\n" +
                        "4. 按模块分类组织知识点\n" +
                        "5. 每个知识点用简洁明确的语句描述\n" +
                        "6. 提供核心概念和记忆技巧\n" +
                        "7. 基于以下内容分析：\n\n" + fullContent;

            case "framework":
                return "请严格按以下JSON格式从学习资料中提取主要知识点：\n\n" +
                        "{\n" +
                        "  \"frameworkPoints\": [\n" +
                        "    {\n" +
                        "      \"topic\": \"主题名称\",\n" +
                        "      \"subtopics\": [\"子主题1\", \"子主题2\"],\n" +
                        "      \"keyConcepts\": [\"关键概念1\", \"关键概念2\"],\n" +
                        "      \"details\": \"详细说明文字\"\n" +
                        "    }\n" +
                        "  ]\n" +
                        "}\n\n" +
                        "要求：\n" +
                        "1. 必须是有效的JSON格式\n" +
                        "2. 不要包含任何其他文字\n" +
                        "3. 基于以下内容分析：\n\n" + fullContent;

            case "questions":
                return "你是一个专业的出题专家。请严格按照以下要求生成测试题目：\n\n" +
                        "JSON格式必须严格遵循：\n" +
                        "{\n" +
                        "  \"questions\": [\n" +
                        "    {\n" +
                        "      \"question\": \"选择题问题1\",\n" +
                        "      \"options\": [\"选项A\", \"选项B\", \"选项C\", \"选项D\"],\n" +
                        "      \"answer\": \"正确选项\",\n" +
                        "      \"explanation\": \"详细的解析说明\",\n" +
                        "      \"type\": \"choice\"\n" +
                        "    }\n" +
                        "  ]\n" +
                        "}\n\n" +
                        "严格要求：\n" +
                        "1. 必须生成3个选择题和2个简答题，共5道题目\n" +
                        "2. 每个选择题必须有4个选项和明确的答案\n" +
                        "3. 每个简答题必须有详细的参考答案\n" +
                        "4. 所有题目必须基于提供的文档内容\n" +
                        "5. 只返回JSON格式，不要任何其他文字\n\n" +
                        "文档内容：\n" + fullContent;

            default:
                throw new IllegalArgumentException("未知的任务类型: " + taskType);
        }
    }
    
 // 在 AIService 中修改 buildQuestionPromptWithConfig 方法
    private String buildQuestionPromptWithConfig(String content, int choiceCount, int shortCount, 
            int tfCount, int fillCount) {
String limitedContent = content.length() > 8000 ? content.substring(0, 8000) + "..." : content;

StringBuilder prompt = new StringBuilder();
prompt.append("你是一个经验丰富的教育专家和出题专家。请基于以下文档内容生成高质量的测试题目。\n\n");

// 题目数量配置
prompt.append("## 题目数量要求：\n");
if (choiceCount > 0) prompt.append("- 选择题：").append(choiceCount).append("题\n");
if (shortCount > 0) prompt.append("- 简答题：").append(shortCount).append("题\n");
if (tfCount > 0) prompt.append("- 判断题：").append(tfCount).append("题\n");
if (fillCount > 0) prompt.append("- 填空题：").append(fillCount).append("题\n");

prompt.append("\n## 题目质量要求：\n\n");

// 认知层次分布
prompt.append("### 1. 认知层次分布（布鲁姆分类法）：\n");
prompt.append("- 记忆层次（25%）：基础概念、术语、事实性知识\n");
prompt.append("- 理解层次（35%）：解释、举例、比较、总结\n");
prompt.append("- 应用层次（25%）：在新情境中运用知识解决问题\n");
prompt.append("- 分析层次（10%）：分析关系、组织结构、推理判断\n");
prompt.append("- 评价层次（5%）：判断价值、评价优劣、批判思考\n\n");

// 题目设计原则
prompt.append("### 2. 题目设计原则：\n\n");

prompt.append("#### 选择题设计：\n");
prompt.append("- 题干表述清晰明确，问题聚焦\n");
prompt.append("- 正确选项唯一且准确，有充分依据\n");
prompt.append("- 干扰项具有合理迷惑性，反映常见误解\n");
prompt.append("- 选项长度和语法结构相似，避免暗示\n");
prompt.append("- 避免使用\"以上都对\"、\"以上都不对\"等模糊选项\n");
prompt.append("- 考察不同层次的理解：概念识别、原理应用、情境分析\n\n");

prompt.append("#### 简答题设计：\n");
prompt.append("- 问题具有开放性，鼓励深度思考和综合运用\n");
prompt.append("- 考察知识点的内在联系和实际应用\n");
prompt.append("- 参考答案要详细、结构化、有层次\n");
prompt.append("- 提供明确的评分要点和标准\n");
prompt.append("- 鼓励批判性思维和创新性回答\n\n");

prompt.append("#### 判断题设计：\n");
prompt.append("- 陈述明确具体，避免模糊表述\n");
prompt.append("- 正确陈述要准确无误，有充分依据\n");
prompt.append("- 错误陈述要反映典型误解或常见错误\n");
prompt.append("- 避免绝对化表述（如\"总是\"、\"从不\"）\n");
prompt.append("- 考察对概念理解的准确性\n\n");

prompt.append("#### 填空题设计：\n");
prompt.append("- 填空位置是关键概念、核心术语或重要数据\n");
prompt.append("- 上下文提供足够线索但不过于明显\n");
prompt.append("- 答案要唯一确定，避免歧义\n");
prompt.append("- 考察对关键信息的记忆和理解\n\n");

// 难度梯度
prompt.append("### 3. 题目难度梯度：\n");
prompt.append("- 简单题（40%）：直接考察基础知识和概念\n");
prompt.append("- 中等题（40%）：需要理解和简单应用\n");
prompt.append("- 难题（20%）：需要分析、综合和评价能力\n\n");

// 解析要求
prompt.append("### 4. 解析要求：\n");
prompt.append("- 选择题解析：说明正确选项的理由 + 分析每个错误选项的原因 + 相关知识点扩展\n");
prompt.append("- 简答题解析：提供参考答案 + 评分要点 + 答题思路指导\n");
prompt.append("- 判断题解析：明确判断依据 + 相关原理说明 + 常见误解分析\n");
prompt.append("- 填空题解析：解释填空内容的重要性 + 相关背景知识\n\n");

// JSON格式模板
prompt.append("## 输出格式要求：\n");
prompt.append("必须严格遵循以下JSON格式，不要包含任何其他文字：\n\n");

prompt.append("{\n");
prompt.append("  \"questions\": [\n");

List<String> questionTemplates = new ArrayList<>();

// 选择题模板
for (int i = 0; i < choiceCount; i++) {
questionTemplates.add("    {\n" +
"      \"question\": \"明确具体的问题表述\",\n" +
"      \"options\": [\"合理选项A\", \"合理选项B\", \"合理选项C\", \"合理选项D\"],\n" +
"      \"answer\": \"正确选项\",\n" +
"      \"explanation\": \"1) 正确答案的理由和依据；2) 每个错误选项的分析；3) 相关知识点扩展\",\n" +
"      \"type\": \"choice\",\n" +
"      \"difficulty\": \"easy/medium/hard\",\n" +
"      \"cognitive_level\": \"记忆/理解/应用/分析/评价\"\n" +
"    }");
}
//填空题模板
for (int i = 0; i < fillCount; i++) {
questionTemplates.add("    {\n" +
"      \"question\": \"包含关键空白的完整句子，用______表示填空位置\",\n" +
"      \"answer\": \"准确的填空内容\",\n" +
"      \"explanation\": \"1) 填空内容的重要性；2) 相关背景知识；3) 实际应用场景\",\n" +
"      \"type\": \"fill_blank\",\n" +
"      \"difficulty\": \"easy/medium\",\n" +
"      \"cognitive_level\": \"记忆/理解\"\n" +
"    }");
}

// 判断题模板
for (int i = 0; i < tfCount; i++) {
questionTemplates.add("    {\n" +
"      \"question\": \"明确具体的陈述（正确或错误）\",\n" +
"      \"options\": [\"正确\", \"错误\"],\n" +
"      \"answer\": \"正确/错误\",\n" +
"      \"explanation\": \"判断依据：1) 相关原理说明；2) 常见误解分析；3) 实际应用意义\",\n" +
"      \"type\": \"true_false\",\n" +
"      \"difficulty\": \"easy/medium\",\n" +
"      \"cognitive_level\": \"记忆/理解\"\n" +
"    }");
}

//简答题模板
for (int i = 0; i < shortCount; i++) {
questionTemplates.add("    {\n" +
"      \"question\": \"具有深度和启发性的问题\",\n" +
"      \"answer\": \"详细、结构化的参考答案，包含主要观点和支持论据\",\n" +
"      \"explanation\": \"评分要点：1) 关键内容要点；2) 逻辑结构要求；3) 深度思考要求\",\n" +
"      \"type\": \"short\",\n" +
"      \"difficulty\": \"easy/medium/hard\",\n" +
"      \"cognitive_level\": \"理解/应用/分析/评价\"\n" +
"    }");
}
prompt.append(String.join(",\n", questionTemplates));
prompt.append("\n  ]\n");
prompt.append("}\n\n");

// 特别要求
prompt.append("## 特别要求：\n");
prompt.append("1. 所有题目必须严格基于提供的文档内容，不能编造文档中不存在的信息\n");
prompt.append("2. 题目要体现文档的教学重点和难点\n");
prompt.append("3. 解析要详细且有教育价值，帮助学生真正理解知识点\n");
prompt.append("4. 题目难度要合理分布，适合不同水平的学习者\n");
prompt.append("5. 避免出现过于简单或过于复杂的不合理题目\n\n");

prompt.append("文档内容：\n").append(limitedContent);

return prompt.toString();
}
    
    @SuppressWarnings("unchecked")
    private String extractContentFromResponse(String responseBody) throws Exception {
        Map<String, Object> responseMap = objectMapper.readValue(responseBody, Map.class);
        
        // 智谱AI的响应格式
        if (responseMap.containsKey("choices")) {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                return (String) message.get("content");
            }
        }
        
        throw new RuntimeException("AI响应格式错误");
    }
    
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseAIResponse(String aiResponse, String taskType) throws Exception {
        // 清理响应内容，提取JSON部分
        String jsonStr = aiResponse.replaceAll("```json\\s*", "").replaceAll("```\\s*", "").trim();
        logger.info("清理后的JSON内容: {}", jsonStr);
        
        try {
            Map<String, Object> response = objectMapper.readValue(jsonStr, Map.class);
            Map<String, Object> result = new HashMap<>();
            
            switch (taskType) {
                case "knowledge":
                    Object knowledgePoints = response.get("knowledgePoints");
                    if (knowledgePoints != null) {
                        result.put("knowledgePoints", knowledgePoints);
                        logger.info("成功解析知识点数据");
                    } else {
                        throw new RuntimeException("AI响应中缺少knowledgePoints字段");
                    }
                    break;
                case "framework":
                    Object frameworkPoints = response.get("frameworkPoints");
                    if (frameworkPoints != null) {
                        result.put("frameworkPoints", frameworkPoints);
                        logger.info("成功解析框架数据");
                    } else {
                        throw new RuntimeException("AI响应中缺少frameworkPoints字段");
                    }
                    break;
                case "questions":
                    Object questions = response.get("questions");
                    if (questions != null) {
                        result.put("questions", questions);
                        logger.info("成功解析题目数据");
                    } else {
                        throw new RuntimeException("AI响应中缺少questions字段");
                    }
                    break;
            }
            
            return result;
            
        } catch (Exception e) {
            logger.error("解析AI响应JSON失败: {}", e.getMessage());
            logger.error("原始JSON内容: {}", jsonStr);
            throw new RuntimeException("AI返回的数据格式不正确: " + e.getMessage());
        }
    }
}