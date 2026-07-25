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

    public Question() {}

    // ── getters / setters ──────────────────────────────────────────────
    public int    getId()           { return id; }
    public int    getExamId()       { return examId; }
    public String getQuestionText() { return questionText; }
    public String getOptionA()      { return optionA; }
    public String getOptionB()      { return optionB; }
    public String getOptionC()      { return optionC; }
    public String getOptionD()      { return optionD; }
    public char   getCorrectAnswer(){ return correctAnswer; }
    public int    getMarks()        { return marks; }

    public void setId(int id)                     { this.id = id; }
    public void setExamId(int examId)             { this.examId = examId; }
    public void setQuestionText(String qt)        { this.questionText = qt; }
    public void setOptionA(String o)              { this.optionA = o; }
    public void setOptionB(String o)              { this.optionB = o; }
    public void setOptionC(String o)              { this.optionC = o; }
    public void setOptionD(String o)              { this.optionD = o; }
    public void setCorrectAnswer(char c)          { this.correctAnswer = Character.toUpperCase(c); }
    public void setMarks(int marks)               { this.marks = marks; }

    public void display(int index) {
        System.out.printf("%n  Q%d. %s%n", index, questionText);
        System.out.printf("      A) %s%n", optionA);
        System.out.printf("      B) %s%n", optionB);
        System.out.printf("      C) %s%n", optionC);
        System.out.printf("      D) %s%n", optionD);
    }
}
