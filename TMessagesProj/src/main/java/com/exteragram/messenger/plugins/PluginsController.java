package com.exteragram.messenger.plugins;

/**
 * Compatibility shim for exteraGram-style plugins running on FOSSGRAM.
 */
public class PluginsController {

    public static PluginsController getInstance() {
        return new PluginsController();
    }

    public String getPluginPath(String id) {
        return by.aprelteam.fossgram.plugins.PluginsController.getInstance().getPluginPath(id);
    }
}
