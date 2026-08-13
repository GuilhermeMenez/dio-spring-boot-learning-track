package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SummarizeSpendingUseCase;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Assembles the chat client: system instructions plus the use cases exposed as tools.
 *
 * <p>Registering the tools here — instead of inside a controller — keeps the wiring in one place
 * and lets any caller reuse the same configured assistant.
 */
@Configuration
public class BudgetingAiConfiguration {

    @Bean
    ChatClient budgetingChatClient(ChatClient.Builder chatClientBuilder,
                                   @Value("classpath:prompts/system-message.st") Resource systemPrompt,
                                   PersistTransactionUseCase persistTransactionUseCase,
                                   ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase,
                                   SummarizeSpendingUseCase summarizeSpendingUseCase) throws IOException {
        return chatClientBuilder
                // UTF-8 explicitly: the prompt is written in Portuguese and must not depend on the
                // platform default charset.
                .defaultSystem(systemPrompt.getContentAsString(StandardCharsets.UTF_8))
                .defaultTools(persistTransactionUseCase,
                        listTransactionsByCategoryUseCase,
                        summarizeSpendingUseCase)
                .build();
    }
}
