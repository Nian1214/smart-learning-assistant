package com.learning.assistant.controller;

import com.learning.assistant.service.FileReaderService;
import com.learning.assistant.config.QuestionConfig;
import com.learning.assistant.service.AIService;
import com.learning.assistant.service.EvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javax.servlet.http.HttpSession;

import java.util.Map;
import java.util.List;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

@Controller
public class MainController {

    private static final Logger logger = LoggerFactory.getLogger(MainController.class);

    @Autowired
    private FileReaderService fileReaderService;

    @Autowired
    private AIService aiService;

    @Autowired
    private EvaluationService evaluationService;

    // 文件内容缓存
    private final Map<String, String> fileContentCache = new ConcurrentHashMap<>();
    // 文件信息缓存
    private final Map<String, String> fileNameCache = new ConcurrentHashMap<>();

    // 用于存储生成的题目，实际应用中可考虑使用数据库
    private Map<String, List<Map<String, Object>>> generatedQuestions = new HashMap<>();

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("title", "智能学习助手");
        return "index";
    }

    @PostMapping("/analyze")
    public String analyzeDocument(@RequestParam("file") MultipartFile file,
                                  @RequestParam("taskType") String taskType,
                                  @RequestParam(value = "choiceCount", defaultValue = "0") int choiceCount,
                                  @RequestParam(value = "shortCount", defaultValue = "0") int shortCount,
                                  @RequestParam(value = "tfCount", defaultValue = "0") int tfCount,
                                  @RequestParam(value = "fillCount", defaultValue = "0") int fillCount,
                                  @RequestParam(value = "cachedFileName", required = false) String cachedFileName,
                                  HttpSession session,
                                  Model model) {

        try {
            String actualFileName;
            String content;

            // 判断是否使用缓存文件
            if (cachedFileName != null && !cachedFileName.isEmpty() && fileContentCache.containsKey(cachedFileName)) {
                // 使用缓存的文件内容
                actualFileName = cachedFileName;
                content = fileContentCache.get(cachedFileName);
                logger.info("使用缓存文件: {}, 任务类型: {}", actualFileName, taskType);
            } else {
                // 处理新上传的文件
                actualFileName = file.getOriginalFilename();
                content = fileReaderService.readFileContent(file);

                // 缓存文件内容
                fileContentCache.put(actualFileName, content);
                fileNameCache.put(actualFileName, actualFileName);
                logger.info("缓存新文件: {}, 大小: {} 字符", actualFileName, content.length());
            }

            logger.info("开始分析文档: {}, 任务类型: {}, 题目设置: 选择{}题, 简答{}题, 判断{}题, 填空{}题",
                    actualFileName, taskType, choiceCount, shortCount, tfCount, fillCount);

            // 构建题目配置
            QuestionConfig questionConfig = new QuestionConfig(choiceCount, shortCount, tfCount, fillCount);

            // 处理内容
            Map<String, Object> result;
            if ("questions".equals(taskType)) {
                result = aiService.processContent(content, taskType, choiceCount, shortCount, tfCount, fillCount);

                // 存储生成的题目
                List<Map<String, Object>> questions = (List<Map<String, Object>>) result.get("questions");
                if (questions != null) {
                    generatedQuestions.put(actualFileName, questions);
                }
            } else {
                result = aiService.processContent(content, taskType);
            }

            // 设置模型属性
            model.addAttribute("fileName", actualFileName);
            model.addAttribute("taskType", taskType);
            model.addAttribute("result", result);
            model.addAttribute("success", true);
            model.addAttribute("questionConfig", questionConfig);

            // 添加缓存信息，供前端使用
            model.addAttribute("cachedFileName", actualFileName);

            logger.info("文档分析完成");

            // 如果是生成题目任务，跳转到答题页面
            if ("questions".equals(taskType) && result.containsKey("questions")) {
                model.addAttribute("questions", result.get("questions"));
                return "answer";
            }

            return "result";

        } catch (Exception e) {
            logger.error("文档分析失败", e);
            model.addAttribute("error", "分析失败: " + e.getMessage());
            model.addAttribute("success", false);
            return "result";
        }
    }

    @PostMapping("/analyze/cached")
    public String analyzeCachedDocument(@RequestParam("fileName") String fileName,
                                        @RequestParam("taskType") String taskType,
                                        @RequestParam(value = "choiceCount", defaultValue = "3") int choiceCount,
                                        @RequestParam(value = "shortCount", defaultValue = "2") int shortCount,
                                        @RequestParam(value = "tfCount", defaultValue = "0") int tfCount,
                                        @RequestParam(value = "fillCount", defaultValue = "0") int fillCount,
                                        HttpSession session,
                                        Model model) {

        logger.info("=== 收到缓存分析请求 ===");
        logger.info("文件名: {}", fileName);
        logger.info("任务类型: {}", taskType);
        logger.info("题目设置: 选择{}题, 简答{}题, 判断{}题, 填空{}题", choiceCount, shortCount, tfCount, fillCount);
        logger.info("当前缓存大小: {}", fileContentCache.size());

        try {
            if (!fileContentCache.containsKey(fileName)) {
                logger.error("文件不存在于缓存中: {}", fileName);
                logger.info("当前缓存中的文件: {}", fileContentCache.keySet());
                model.addAttribute("error", "文件缓存已过期，请重新上传文件");
                model.addAttribute("success", false);
                return "result";
            }

            String content = fileContentCache.get(fileName);
            logger.info("从缓存获取内容成功，内容长度: {}", content.length());

            // 继续原有的处理逻辑...
            Map<String, Object> result;
            if ("questions".equals(taskType)) {
                result = aiService.processContent(content, taskType, choiceCount, shortCount, tfCount, fillCount);

                // 存储生成的题目
                List<Map<String, Object>> questions = (List<Map<String, Object>>) result.get("questions");
                if (questions != null) {
                    generatedQuestions.put(fileName, questions);
                }
            } else {
                result = aiService.processContent(content, taskType);
            }

            model.addAttribute("fileName", fileName);
            model.addAttribute("taskType", taskType);
            model.addAttribute("result", result);
            model.addAttribute("success", true);

            logger.info("缓存文件分析完成");

            // 如果是生成题目任务，跳转到答题页面
            if ("questions".equals(taskType) && result.containsKey("questions")) {
                model.addAttribute("questions", result.get("questions"));
                return "answer";
            }

            return "result";

        } catch (Exception e) {
            logger.error("缓存文件分析失败", e);
            model.addAttribute("error", "分析失败: " + e.getMessage());
            model.addAttribute("success", false);
            return "result";
        }
    }

    // 新增：处理缓存文件并包含题目配置
    @PostMapping("/analyze/cached/questions")
    public String analyzeCachedQuestions(@RequestParam("fileName") String fileName,
                                         @RequestParam("taskType") String taskType,
                                         @RequestParam(value = "choiceCount", defaultValue = "0") int choiceCount,
                                         @RequestParam(value = "shortCount", defaultValue = "0") int shortCount,
                                         @RequestParam(value = "tfCount", defaultValue = "0") int tfCount,
                                         @RequestParam(value = "fillCount", defaultValue = "0") int fillCount,
                                         HttpSession session,
                                         Model model) {

        try {
            if (!fileContentCache.containsKey(fileName)) {
                throw new IllegalArgumentException("文件不存在或已过期，请重新上传");
            }

            String content = fileContentCache.get(fileName);
            logger.info("使用缓存文件生成题目: {}, 题目设置: 选择{}题, 简答{}题, 判断{}题, 填空{}题",
                    fileName, choiceCount, shortCount, tfCount, fillCount);

            // 构建题目配置
            QuestionConfig questionConfig = new QuestionConfig(choiceCount, shortCount, tfCount, fillCount);

            // 处理内容
            Map<String, Object> result = aiService.processContent(content, taskType, choiceCount, shortCount, tfCount, fillCount);

            // 存储生成的题目
            List<Map<String, Object>> questions = (List<Map<String, Object>>) result.get("questions");
            if (questions != null) {
                generatedQuestions.put(fileName, questions);
            }

            // 设置模型属性
            model.addAttribute("fileName", fileName);
            model.addAttribute("taskType", taskType);
            model.addAttribute("result", result);
            model.addAttribute("success", true);
            model.addAttribute("questionConfig", questionConfig);
            model.addAttribute("cachedFileName", fileName);

            logger.info("缓存文件题目生成完成");

            // 跳转到答题页面
            if (questions != null) {
                model.addAttribute("questions", questions);
                return "answer";
            }

            return "result";

        } catch (Exception e) {
            logger.error("缓存文件题目生成失败", e);
            model.addAttribute("error", "题目生成失败: " + e.getMessage());
            model.addAttribute("success", false);
            return "result";
        }
    }

    // 处理文件上传和内容分析（提取知识点或生成题目）
    @PostMapping("/process-content")
    public String processContent(@RequestParam("file") MultipartFile file,
                                 @RequestParam("taskType") String taskType,
                                 @RequestParam(value = "choiceCount", defaultValue = "0") int choiceCount,
                                 @RequestParam(value = "shortCount", defaultValue = "0") int shortCount,
                                 @RequestParam(value = "tfCount", defaultValue = "0") int tfCount,
                                 @RequestParam(value = "fillCount", defaultValue = "0") int fillCount,
                                 Model model, HttpSession session) throws Exception {

        String content = fileReaderService.readFileContent(file);
        String fileName = file.getOriginalFilename();

        // 缓存文件内容
        fileContentCache.put(fileName, content);
        fileNameCache.put(fileName, fileName);

        if ("questions".equals(taskType)) {
            // 生成题目
            Map<String, Object> result = aiService.processContent(
                    content, taskType, choiceCount, shortCount, tfCount, fillCount);
            List<Map<String, Object>> questions = (List<Map<String, Object>>) result.get("questions");

            // 存储题目
            generatedQuestions.put(fileName, questions);

            // 跳转到答题页面
            model.addAttribute("fileName", fileName);
            model.addAttribute("questions", questions);
            return "answer";
        } else {
            // 提取知识点或生成知识框架
            Map<String, Object> result = aiService.processContent(content, taskType);
            model.addAttribute("fileName", fileName);
            model.addAttribute("result", result);
            model.addAttribute("taskType", taskType);
            model.addAttribute("success", true);
            return "result";
        }
    }

    // 处理答题评判
    @PostMapping("/evaluate")
    public String evaluate(@RequestParam("fileName") String fileName,
                           @RequestParam Map<String, String> params,
                           Model model) {

        List<Map<String, Object>> questions = generatedQuestions.get(fileName);
        if (questions == null) {
            model.addAttribute("error", "未找到对应的题目，请重新生成");
            return "error";
        }

        Map<String, Object> evaluation = evaluationService.evaluateAnswers(questions, params);

        model.addAttribute("fileName", fileName);
        model.addAttribute("evaluationResults", evaluation.get("evaluationResults"));
        model.addAttribute("totalScore", evaluation.get("totalScore"));
        model.addAttribute("fullScore", evaluation.get("fullScore"));
        model.addAttribute("correctCount", evaluation.get("correctCount"));
        model.addAttribute("incorrectCount", evaluation.get("incorrectCount"));
        model.addAttribute("correctRate", evaluation.get("correctRate"));
        model.addAttribute("totalQuestionCount", evaluation.get("totalQuestionCount"));
        model.addAttribute("scoredQuestionCount", evaluation.get("scoredQuestionCount"));
        return "evaluation";
    }

    // 处理再次答题
    @GetMapping("/restart-quiz")
    public String restartAnswer(@RequestParam("fileName") String fileName, Model model) {
        List<Map<String, Object>> questions = generatedQuestions.get(fileName);
        if (questions == null) {
            model.addAttribute("error", "未找到对应的题目，请重新生成");
            return "error";
        }

        model.addAttribute("fileName", fileName);
        model.addAttribute("questions", questions);
        return "answer";
    }

    // 获取缓存文件列表（可选，用于调试）
    @GetMapping("/cache/files")
    @ResponseBody
    public Map<String, String> getCachedFiles() {
        return fileNameCache;
    }

    // 清理缓存（可选）
    @PostMapping("/cache/clear")
    @ResponseBody
    public String clearCache() {
        int size = fileContentCache.size();
        fileContentCache.clear();
        fileNameCache.clear();
        generatedQuestions.clear();
        logger.info("清理文件缓存，共清理 {} 个文件", size);
        return "缓存已清理，共清理 " + size + " 个文件";
    }

    // 获取缓存统计信息（可选）
    @GetMapping("/cache/stats")
    @ResponseBody
    public Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("cachedFilesCount", fileContentCache.size());
        stats.put("totalContentSize", fileContentCache.values().stream().mapToInt(String::length).sum());
        stats.put("generatedQuestionsCount", generatedQuestions.size());
        return stats;
    }
}