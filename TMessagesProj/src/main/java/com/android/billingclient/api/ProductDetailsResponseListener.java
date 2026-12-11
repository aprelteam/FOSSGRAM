package com.android.billingclient.api;

public interface ProductDetailsResponseListener {
    void onProductDetailsResponse(BillingResult billingResult, ProductDetailsResult productDetailsResult);
}
