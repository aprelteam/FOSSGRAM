package by.aprelteam.fossgram.plugins;

/** Minimal, stable description of a message about to be sent. */
public final class SendMessageParams {
    public String dialogId;        // peer id as string
    public String message = "";    // text body
    public String replyToMessageId;
    public String scheduleDate;
    public boolean silent;
    public boolean noWebpage;
    /** Free-form extra fields set by the host app. */
    public java.util.Map<String, Object> extras = new java.util.HashMap<>();

    public SendMessageParams copy() {
        SendMessageParams c = new SendMessageParams();
        c.dialogId = dialogId; c.message = message; c.replyToMessageId = replyToMessageId;
        c.scheduleDate = scheduleDate; c.silent = silent; c.noWebpage = noWebpage;
        c.extras = new java.util.HashMap<>(extras);
        return c;
    }
}
