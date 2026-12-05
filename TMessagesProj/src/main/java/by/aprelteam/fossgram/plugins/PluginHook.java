package by.aprelteam.fossgram.plugins;

/** A named hook a plugin can register. */
public interface PluginHook {

    /** Hook name, e.g. {@link PluginConstants#SEND_MESSAGE_HOOK}. */
    String name();

    /**
     * Called when the host fires {@link #name()}.
     *
     * @param args event-specific arguments
     * @return a {@link HookResult}; never return null (return {@link HookResult#DEFAULT}).
     */
    HookResult onHook(PluginContext context, Object... args);
}
