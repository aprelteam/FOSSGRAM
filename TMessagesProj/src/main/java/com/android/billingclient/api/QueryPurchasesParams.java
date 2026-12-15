package com.android.billingclient.api;

public final class QueryPurchasesParams {
    private final String productType;

    private QueryPurchasesParams(String productType) {
        this.productType = productType;
    }

    public String getProductType() {
        return productType;
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public static final class Builder {
        private String productType = BillingClient.ProductType.INAPP;

        public Builder setProductType(String productType) {
            this.productType = productType;
            return this;
        }

        public QueryPurchasesParams build() {
            return new QueryPurchasesParams(productType);
        }
    }
}
