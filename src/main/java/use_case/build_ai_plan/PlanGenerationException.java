package use_case.build_ai_plan;

/** Thrown when the generator can't produce a plan. The use case owns this type, so it never sees HTTP details. */
public class PlanGenerationException extends Exception {
    private final Reason reason;

    public enum Reason {
        /** The service couldn't be reached, refused the request, or didn't answer in time. */
        UNREACHABLE,
        /** The description isn't about training, or the model declined to answer. */
        NOT_ABOUT_TRAINING,
        /** The service answered, but not with a plan that could be read. */
        UNREADABLE
    }

    /**
     * Creates the exception.
     *
     * @param reason  which kind of failure this is
     * @param message what went wrong, for logs and debugging
     * @param cause   the underlying error, or {@code null} if there is none
     */
    public PlanGenerationException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
