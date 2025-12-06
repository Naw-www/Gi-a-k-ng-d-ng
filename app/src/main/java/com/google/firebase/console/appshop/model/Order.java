package com.google.firebase.console.appshop.model;

import java.util.List;

public class Order {
    private String id;
    private String userId;
    private List<CartItem> items;
    private double total;
    private String status; // pending, confirmed, delivering, done, canceled
    private String cancelReason;
    private long createdAt;

    public Order(String id, String userId, List<CartItem> items, double total, String status, String cancelReason, long createdAt) {
        this.id = id;
        this.userId = userId;
        this.items = items;
        this.total = total;
        this.status = status;
        this.cancelReason = cancelReason;
        this.createdAt = createdAt;
    }

    public Order() {}

    public void setId(String id) {
        this.id = id;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public void setItems(List<CartItem> items) {
        this.items = items;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public double getTotal() {
        return total;
    }

    public String getStatus() {
        return status;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public long getCreatedAt() {
        return createdAt;
    }
// constructor + getter & setter...
}