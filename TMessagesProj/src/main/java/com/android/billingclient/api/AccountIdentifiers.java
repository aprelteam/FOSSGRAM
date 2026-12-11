package com.android.billingclient.api;

public final class AccountIdentifiers {
    private final String obfuscatedAccountId;
    private final String obfuscatedProfileId;

    public AccountIdentifiers(String obfuscatedAccountId, String obfuscatedProfileId) {
        this.obfuscatedAccountId = obfuscatedAccountId;
        this.obfuscatedProfileId = obfuscatedProfileId;
    }

    public String getObfuscatedAccountId() {
        return obfuscatedAccountId;
    }

    public String getObfuscatedProfileId() {
        return obfuscatedProfileId;
    }
}
