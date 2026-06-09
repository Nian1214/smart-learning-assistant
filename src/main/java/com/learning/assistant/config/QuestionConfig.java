package com.learning.assistant.config;

public class QuestionConfig {
    private int choiceCount;
    private int shortCount;
    private int tfCount;
    private int fillCount;
    
    public QuestionConfig(int choiceCount, int shortCount, int tfCount, int fillCount) {
        this.choiceCount = choiceCount;
        this.shortCount = shortCount;
        this.tfCount = tfCount;
        this.fillCount = fillCount;
    }
    
    // Getter方法
    public int getChoiceCount() { return choiceCount; }
    public int getShortCount() { return shortCount; }
    public int getTfCount() { return tfCount; }
    public int getFillCount() { return fillCount; }
    public int getTotalCount() { return choiceCount + shortCount + tfCount + fillCount; }
    
    // 检查是否有题目
    public boolean hasQuestions() {
        return getTotalCount() > 0;
    }
    
    // 获取题目类型分布描述
    public String getDistributionDesc() {
        StringBuilder sb = new StringBuilder();
        if (choiceCount > 0) sb.append("选择题").append(choiceCount).append("题");
        if (shortCount > 0) {
            if (sb.length() > 0) sb.append("、");
            sb.append("简答题").append(shortCount).append("题");
        }
        if (tfCount > 0) {
            if (sb.length() > 0) sb.append("、");
            sb.append("判断题").append(tfCount).append("题");
        }
        if (fillCount > 0) {
            if (sb.length() > 0) sb.append("、");
            sb.append("填空题").append(fillCount).append("题");
        }
        return sb.toString();
    }
}