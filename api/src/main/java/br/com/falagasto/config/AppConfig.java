package br.com.falagasto.config;

import br.com.falagasto.domain.AmountParser;
import br.com.falagasto.domain.CategoryMatcher;
import br.com.falagasto.domain.DateParser;
import br.com.falagasto.domain.DraftFactory;
import br.com.falagasto.domain.RuleBasedExtractor;
import br.com.falagasto.draft.AiExtractor;
import br.com.falagasto.draft.SpringAiExtractor;
import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import java.time.Clock;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
class AppConfig implements WebMvcConfigurer {

    private final AppProperties properties;

    AppConfig(AppProperties properties) {
        this.properties = properties;
    }

    @Bean
    Clock clock() {
        return Clock.system(properties.zone());
    }

    @Bean
    AmountParser amountParser() {
        return new AmountParser();
    }

    @Bean
    DraftFactory draftFactory(AmountParser amounts) {
        return new DraftFactory(amounts);
    }

    @Bean
    RuleBasedExtractor ruleBasedExtractor(AmountParser amounts) {
        return new RuleBasedExtractor(amounts, new DateParser(), new CategoryMatcher());
    }

    /** Without a model there is no such bean, and the app runs on rules alone. */
    @Bean
    @ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "google-genai")
    AiExtractor aiExtractor(ChatModel chatModel) {
        return new SpringAiExtractor(ChatClient.create(chatModel));
    }

    /**
     * The SDK retries five times with growing pauses by default. Someone is waiting for this answer,
     * so give up early: text falls back to the rules and audio asks the person to try again.
     */
    @Bean
    @ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "google-genai")
    Client googleGenAiClient(@Value("${spring.ai.google.genai.api-key}") String apiKey) {
        return Client.builder()
                .apiKey(apiKey)
                .httpOptions(HttpOptions.builder()
                        .timeout(20_000)
                        .retryOptions(HttpRetryOptions.builder().attempts(2).build())
                        .build())
                .build();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(properties.allowedOrigins().toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "DELETE");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RateLimitInterceptor(properties.draftsPerMinute(), Clock.systemUTC()))
                .addPathPatterns("/api/drafts/**");
    }
}
