package com.exam.model;

public class Question {
    private int id;
    private int examId;
    private String questionText;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private char correctAnswer;
    private int marks;
    private String topic;

    public Question() {}

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getExamId() { return examId; }
    public void setExamId(int examId) { this.examId = examId; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getOptionA() { return optionA; }
    public void setOptionA(String optionA) { this.optionA = optionA; }
    public String getOptionB() { return optionB; }
    public void setOptionB(String optionB) { this.optionB = optionB; }
    public String getOptionC() { return optionC; }
    public void setOptionC(String optionC) { this.optionC = optionC; }
    public String getOptionD() { return optionD; }
    public void setOptionD(String optionD) { this.optionD = optionD; }
    public char getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(char correctAnswer) { this.correctAnswer = Character.toUpperCase(correctAnswer); }
    public int getMarks() { return marks; }
    public void setMarks(int marks) { this.marks = marks; }

    public void display(int index) {
        System.out.printf("%n  Q%d. %s%n", index, questionText);
        System.out.printf("      A) %s%n", optionA);
        System.out.printf("      B) %s%n", optionB);
        System.out.printf("      C) %s%n", optionC);
        System.out.printf("      D) %s%n", optionD);
    }
}
