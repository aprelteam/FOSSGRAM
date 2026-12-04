package com.android.billingclient.api;

import java.util.ArrayList;
import java.util.List;

public final class ProductDetailsResult {
    private final List<ProductDetails> productDetailsList;

    public ProductDetailsResult(List<ProductDetails> productDetailsList) {
        this.productDetailsList = productDetailsList == null ? new ArrayList<>() : productDetailsList;
    }

    public List<ProductDetails> getProductDetailsList() {
        return productDetailsList;
    }
}
