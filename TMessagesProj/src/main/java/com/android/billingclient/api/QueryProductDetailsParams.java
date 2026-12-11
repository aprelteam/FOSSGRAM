package com.android.billingclient.api;

import java.util.ArrayList;
import java.util.List;

public final class QueryProductDetailsParams {
    private final List<Product> productList;

    private QueryProductDetailsParams(List<Product> productList) {
        this.productList = productList == null ? new ArrayList<>() : productList;
    }

    public List<Product> getProductList() {
        return productList;
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public static final class Builder {
        private List<Product> productList = new ArrayList<>();

        public Builder setProductList(List<Product> productList) {
            this.productList = productList;
            return this;
        }

        public QueryProductDetailsParams build() {
            return new QueryProductDetailsParams(productList);
        }
    }

    public static final class Product {
        private final String productType;
        private final String productId;

        private Product(String productType, String productId) {
            this.productType = productType;
            this.productId = productId;
        }

        public String getProductType() {
            return productType;
        }

        public String getProductId() {
            return productId;
        }

        public static Builder newBuilder() {
            return new Builder();
        }

        public static final class Builder {
            private String productType = BillingClient.ProductType.INAPP;
            private String productId = "";

            public Builder setProductType(String productType) {
                this.productType = productType;
                return this;
            }

            public Builder setProductId(String productId) {
                this.productId = productId;
                return this;
            }

            public Product build() {
                return new Product(productType, productId);
            }
        }
    }
}
