package dio.budgeting.application.port;

/**
 * Steps 3 to 6 of the voice flow: understand the intent, call the application tools that create
 * or query transactions, and produce the final answer for the user.
 *
 * <p>Which tools are reachable is an infrastructure decision made when the chat client is
 * assembled, not something the calling use case needs to know.
 */
public interface BudgetingAssistantPort {
    String reply(String userMessage);
}
