package by.aprelteam.fossgram.plugins;

import java.util.Collections;
import java.util.List;

/**
 * A FOSSGRAM plugin.
 *
 * <p>Implement this interface in a class with a public no-arg constructor,
 * package it (JAR/dex) inside a plugin package, and declare the class name
 * as {@code entry} in the plugin manifest ({@code plugin.json}).</p>
 */
public interface Plugin {

    /** Lifecycle: called once after the package is loaded. */
    default void onPluginLoad(PluginContext context) {}

    /** Lifecycle: called before the plugin is unloaded/uninstalled. */
    default void onPluginUnload(PluginContext context) {}

    /** App fully started. */
    default void onAppStart(PluginContext context) {}

    /** App stopping. */
    default void onAppStop(PluginContext context) {}

    default void onAppPause(PluginContext context) {}
    default void onAppResume(PluginContext context) {}

    /** Generic app event (forwarded to hook {@link PluginConstants#ON_APP_EVENT}). */
    default void onAppEvent(PluginContext context, String event, Object... args) {}

    /** Optional per-plugin settings entries. */
    default List<PluginSettingsBuilder.Item> createSettings(PluginContext context) { return Collections.emptyList(); }

    /** Named hooks this plugin registers. */
    default List<PluginHook> getHooks() { return Collections.emptyList(); }

    /**
     * Convenience: intercept outgoing messages.
     * Return {@link HookResult#DEFAULT}, {@link HookResult#CANCEL},
     * {@link HookResult#modify(Object)} or {@link HookResult#modifyFinal(Object)}.
     */
    default HookResult onSendMessage(PluginContext context, SendMessageParams params) { return HookResult.DEFAULT; }
}
