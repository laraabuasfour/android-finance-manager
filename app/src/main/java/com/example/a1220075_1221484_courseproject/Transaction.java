package com.example.a1220075_1221484_courseproject;
public class Transaction {

    private int id;
    private double amount;
    private String date;
    private String description;

    public Transaction(int id, double amount, String date, String description) {
        this.id = id;
        this.amount = amount;
        this.date = date;
        this.description = description;
    }

    public int getId() {
        return id;
    }
    public double getAmount() {
        return amount;
    }
    public String getDate() {
        return date;
    }
    public String getDescription() {
        return description;
    }
}
