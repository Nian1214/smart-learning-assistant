package com.learning.assistant.service;

import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EvaluationService {

    // 每题分值
    private static final int CHOICE_SCORE = 5;
    private static final int TF_SCORE = 5;
    private static final int FILL_SCORE = 5;
    private static final int SHORT_SCORE = 0; // 简答题不计分

    public Map<String, Object> evaluateAnswers(List<Map<String, Object>> questions,
                                               Map<String, String> userAnswers) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> evaluationResults = new ArrayList<>();
        int totalScore = 0;
        int fullScore = 0;
        int correctCount = 0;
        int incorrectCount = 0;
        int scoredQuestionCount = 0; // 计分的题目数量

        for (int i = 0; i < questions.size(); i++) {
            Map<String, Object> question = questions.get(i);
            String questionText = (String) question.get("question");
            String correctAnswer = (String) question.get("answer");
            String userAnswer = userAnswers.get("answer_" + i);
            String type = (String) question.get("type");

            List<String> options = null;
            if (question.get("options") != null) {
                options = (List<String>) question.get("options");
            }

            Map<String, Object> evalResult = new HashMap<>();
            evalResult.put("type", type);
            evalResult.put("options", options);
            evalResult.put("question", questionText);
            evalResult.put("userAnswer", userAnswer != null ? userAnswer : "未作答");
            evalResult.put("correctAnswer", correctAnswer);
            evalResult.put("explanation", question.get("explanation"));

            // 计算每题分值
            int questionScore = 0;
            int questionFullScore = getQuestionFullScore(type);
            boolean isCorrect = false;
            boolean isScored = !"short".equals(type); // 简答题不计分

            if (userAnswer == null || userAnswer.trim().isEmpty()) {
                // 未作答
                isCorrect = false;
            } else if ("choice".equals(type) || "true_false".equals(type)) {
                // 选择题和判断题：完全匹配才正确
                isCorrect = compareChoiceAnswers(userAnswer, correctAnswer);
                questionScore = isCorrect ? questionFullScore : 0;
            } else if ("fill_blank".equals(type)) {
                // 填空题：部分匹配也给分
                String[] correctParts = correctAnswer.split("[,，;；]");
                String[] userParts = userAnswer.split("[,，;；]");

                int matchCount = 0;
                for (String part : userParts) {
                    for (String correct : correctParts) {
                        if (part.trim().equals(correct.trim())) {
                            matchCount++;
                            break;
                        }
                    }
                }

                isCorrect = matchCount == correctParts.length;
                questionScore = (int) (((float) matchCount / correctParts.length) * questionFullScore);
            } else if ("short".equals(type)) {
                // 简答题：只做关键词匹配，不计分
                String[] keywords = correctAnswer.split("[,，;；。. ]");
                int matchCount = 0;

                for (String keyword : keywords) {
                    if (!keyword.isEmpty() && userAnswer.contains(keyword)) {
                        matchCount++;
                    }
                }

                isCorrect = matchCount >= keywords.length * 0.6; // 匹配60%以上关键词视为正确
                questionScore = 0; // 简答题始终为0分
            }

            // 更新统计数据
            evalResult.put("correct", isCorrect);
            evalResult.put("score", questionScore);
            evalResult.put("fullScore", questionFullScore);
            evalResult.put("isScored", isScored); // 标记该题是否计分

            evaluationResults.add(evalResult);
            
            // 只有计分的题目才计入总分
            if (isScored) {
                totalScore += questionScore;
                fullScore += questionFullScore;
                scoredQuestionCount++;
                
                if (isCorrect) {
                    correctCount++;
                } else {
                    incorrectCount++;
                }
            }
        }

        // 计算正确率（只计算计分的题目）
        float correctRate = scoredQuestionCount == 0 ? 0 :
                (float) correctCount / scoredQuestionCount * 100;

        // 组装返回结果
        result.put("evaluationResults", evaluationResults);
        result.put("totalScore", totalScore);
        result.put("fullScore", fullScore);
        result.put("correctCount", correctCount);
        result.put("incorrectCount", incorrectCount);
        result.put("scoredQuestionCount", scoredQuestionCount); // 计分题目总数
        result.put("totalQuestionCount", questions.size()); // 所有题目总数
        result.put("correctRate", Math.round(correctRate));

        return result;
    }

    /**
     * 比较选择题和判断题的答案
     * 支持比较选项字母（A、B、C、D）或完整答案文本
     */
    private boolean compareChoiceAnswers(String userAnswer, String correctAnswer) {
        if (userAnswer == null || correctAnswer == null) {
            return false;
        }

        // 去除前后空格
        userAnswer = userAnswer.trim();
        correctAnswer = correctAnswer.trim();

        // 如果用户只输入了选项字母（如 "B"），而正确答案是完整选项（如 "B.JDK1.5"）
        if (userAnswer.length() == 1 && correctAnswer.length() > 1) {
            // 检查正确答案是否以用户答案开头（如 "B.JDK1.5" 以 "B" 开头）
            return correctAnswer.startsWith(userAnswer + ".");
        }

        // 如果正确答案是选项字母（如 "B"），而用户答案是完整选项（如 "B.JDK1.5"）
        if (correctAnswer.length() == 1 && userAnswer.length() > 1) {
            // 检查用户答案是否以正确答案开头
            return userAnswer.startsWith(correctAnswer + ".");
        }

        // 直接比较（包括完整选项文本的比较）
        return userAnswer.equals(correctAnswer);
    }

    private int getQuestionFullScore(String type) {
        switch (type) {
            case "choice": return CHOICE_SCORE;
            case "true_false": return TF_SCORE;
            case "fill_blank": return FILL_SCORE;
            case "short": return SHORT_SCORE; // 简答题0分
            default: return 0;
        }
    }
}