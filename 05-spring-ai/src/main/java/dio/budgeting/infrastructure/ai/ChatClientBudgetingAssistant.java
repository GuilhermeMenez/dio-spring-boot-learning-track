package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.port.BudgetingAssistantPort;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * Spring AI implementation of the assistant port. The tool calling loop — model picks a tool,
 * Spring AI invokes the use case, model turns the result into prose — runs inside {@code call()}.
 */
@Component
public class ChatClientBudgetingAssistant implements BudgetingAssistantPort {
    private final ChatClient chatClient;

    public ChatClientBudgetingAssistant(ChatClient budgetingChatClient) {
        this.chatClient = budgetingChatClient;
    }

    @Override
    public String reply(String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }
}
