package com.google.firebase.console.appshop.model;

import java.util.List;

public class Voucher {
    private String id;
    private String title;
    private int discountPercentage;
    private List<String> productIds;

    public Voucher() {}

    public Voucher(String id, String title, int discountPercentage, List<String> productIds) {
        this.id = id;
        this.title = title;
        this.discountPercentage = discountPercentage;
        this.productIds = productIds;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(int discountPercentage) {
        this.discountPercentage = discountPercentage;
    }

    public List<String> getProductIds() {
        return productIds;
    }

    public void setProductIds(List<String> productIds) {
        this.productIds = productIds;
    }
}
