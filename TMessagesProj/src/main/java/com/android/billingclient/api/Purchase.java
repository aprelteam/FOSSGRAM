package com.android.billingclient.api;

import java.util.ArrayList;
import java.util.List;

public final class Purchase {
    public enum PurchaseState {
        UNSPECIFIED,
        PURCHASED,
        PENDING
    }

    private final List<String> products = new ArrayList<>();
    private final String purchaseToken = "";
    private final String orderId = "";
    private final String originalJson = "";

    public List<String> getProducts() {
        return products;
    }

    public String getPurchaseToken() {
        return purchaseToken;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getOriginalJson() {
        return originalJson;
    }

    public PurchaseState getPurchaseState() {
        return PurchaseState.UNSPECIFIED;
    }

    public boolean isAcknowledged() {
        return false;
    }

    public AccountIdentifiers getAccountIdentifiers() {
        return null;
    }
}
