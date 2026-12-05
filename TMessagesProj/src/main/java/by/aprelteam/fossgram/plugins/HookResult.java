package by.aprelteam.fossgram.plugins;

/**
 * Result a hook returns. Mirrors the classic strategy set
 * (DEFAULT / CANCEL / MODIFY / MODIFY_FINAL) under neutral names.
 */
public final class HookResult {

    public enum Strategy {
        /** Let the default behavior run. */
        DEFAULT,
        /** Cancel the original action. */
        CANCEL,
        /** Use modified params; continue other hooks. */
        MODIFY,
        /** Use modified params; stop other hooks. */
        MODIFY_FINAL
    }

    public static final HookResult DEFAULT = new HookResult(Strategy.DEFAULT, null);
    public static final HookResult CANCEL = new HookResult(Strategy.CANCEL, null);

    private final Strategy strategy;
    private final Object value;

    private HookResult(Strategy strategy, Object value) {
        this.strategy = strategy;
        this.value = value;
    }

    public static HookResult modify(Object value) {
        return new HookResult(Strategy.MODIFY, value);
    }

    public static HookResult modifyFinal(Object value) {
        return new HookResult(Strategy.MODIFY_FINAL, value);
    }

    public Strategy getStrategy() {
        return strategy;
    }

    public Object getValue() {
        return value;
    }

    public boolean isCancel() {
        return strategy == Strategy.CANCEL;
    }

    public boolean isModify() {
        return strategy == Strategy.MODIFY || strategy == Strategy.MODIFY_FINAL;
    }

    public boolean isModifyFinal() {
        return strategy == Strategy.MODIFY_FINAL;
    }
}
