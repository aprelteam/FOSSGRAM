package org.telegram.messenger;

import org.telegram.messenger.regular.BuildConfig;

public class ApplicationLoaderImpl extends ApplicationLoader {
    @Override
    public void onCreate() {
        // Compile-time reference keeps BuildConfig.PLUGINS_ENABLED from R8 stripping; no package change.
        by.aprelteam.fossgram.plugins.Plugins.setPluginSupportCompiledIn(BuildConfig.PLUGINS_ENABLED);
        super.onCreate();
    }

    @Override
    protected String onGetApplicationId() {
        return BuildConfig.APPLICATION_ID;
    }
}
