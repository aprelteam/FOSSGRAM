package org.telegram.messenger.chromecast;

import android.net.Uri;

/**
 * FOSS stub for a cast media item. Casting is disabled, so this only carries metadata.
 */
public class ChromecastMedia {
    public static final String IMAGE_JPEG = "image/jpeg";
    public static final String IMAGE_PNG = "image/png";
    public static final String VIDEO_MP4 = "video/mp4";
    public static final String APPLICATION_X_MPEG_URL = "application/x-mpegURL";

    public final String mimeType;
    public final Uri internalUri;
    public final String externalPath;
    public final String title;
    public final String subtitle;
    public final int width;
    public final int height;

    private ChromecastMedia(Builder builder) {
        this.mimeType = builder.mimeType;
        this.internalUri = builder.internalUri;
        this.externalPath = builder.externalPath;
        this.title = builder.title;
        this.subtitle = builder.subtitle;
        this.width = builder.width;
        this.height = builder.height;
    }

    public String getExternalUri(String host) {
        return externalPath == null ? null : "http://" + host + externalPath;
    }

    public static class Builder {
        private final Uri internalUri;
        private final String externalPath;
        private final String mimeType;
        private String title;
        private String subtitle;
        private int width;
        private int height;

        private Builder(Uri internalUri, String externalPath, String mimeType) {
            this.internalUri = internalUri;
            this.externalPath = externalPath;
            this.mimeType = mimeType;
        }

        public static Builder fromUri(Uri internalUri, String externalPath, String mimeType) {
            return new Builder(internalUri, externalPath, mimeType);
        }

        public Builder setTitle(String title) {
            this.title = title;
            return this;
        }

        public Builder setSubtitle(String subtitle) {
            this.subtitle = subtitle;
            return this;
        }

        public Builder setSize(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        public ChromecastMedia build() {
            return new ChromecastMedia(this);
        }
    }
}
