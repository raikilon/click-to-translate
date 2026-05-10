package ch.clicktotranslate.lemmatizer.infrastructure;

import java.time.Duration;

import ch.clicktotranslate.lemmatizer.application.Lemmatizer;
import ch.clicktotranslate.lemmatizer.application.SegmentBundleCreatedController;
import ch.clicktotranslate.lemmatizer.application.SegmentBundleLemmatizedEventPublisher;
import ch.clicktotranslate.lemmatizer.application.TextTranslator;
import ch.clicktotranslate.lemmatizer.application.WordLemmatizer;
import ch.clicktotranslate.translation.infrastructure.TextTranslationFacade;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.ClientCredentialsOAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.support.OAuth2RestClientHttpServiceGroupConfigurer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@ImportHttpServices(group = "lemmatizer", types = LemmatizerHttpClient.class)
public class LemmatizerConfiguration {

	@Bean
	public RestClient.Builder restClientBuilder(@Value("${lemmatizer.connect-timeout:2s}") Duration connectTimeout,
			@Value("${lemmatizer.read-timeout:5s}") Duration readTimeout) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout((int) connectTimeout.toMillis());
		requestFactory.setReadTimeout((int) readTimeout.toMillis());
		return RestClient.builder().requestFactory(requestFactory);
	}

	@Bean
	public OAuth2AuthorizedClientManager oAuth2AuthorizedClientManager(
			ClientRegistrationRepository clientRegistrationRepository,
			OAuth2AuthorizedClientService authorizedClientService) {
		AuthorizedClientServiceOAuth2AuthorizedClientManager authorizedClientManager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
				clientRegistrationRepository, authorizedClientService);
		authorizedClientManager.setAuthorizedClientProvider(new ClientCredentialsOAuth2AuthorizedClientProvider());
		return authorizedClientManager;
	}

	@Bean
	public RestClientHttpServiceGroupConfigurer lemmatizerRestClientHttpServiceGroupConfigurer(
			OAuth2AuthorizedClientManager authorizedClientManager) {
		return OAuth2RestClientHttpServiceGroupConfigurer.from(authorizedClientManager);
	}

	@Bean
	public Lemmatizer lemmatizer(LemmatizerHttpClient lemmatizerHttpClient) {
		return new HttpLemmatizer(lemmatizerHttpClient);
	}

	@Bean
	public TextTranslator lemmatizerTextTranslator(TextTranslationFacade textTranslationFacade) {
		return new TextTranslatorClient(textTranslationFacade);
	}

	@Bean
	public SegmentBundleTranslatedEventMapper translatedSegmentBundleEventInputMapper() {
		return new SegmentBundleTranslatedEventMapper();
	}

	@Bean
	public SegmentBundleLemmatizedEventPublisher lemmatizerEventPublisher(
			ApplicationEventPublisher applicationEventPublisher) {
		return new SpringSegmentBundleLemmatizedEventPublisher(applicationEventPublisher);
	}

	@Bean
	public WordLemmatizer lemmatizedSegmentBundleTranslation(Lemmatizer lemmatizer, TextTranslator textTranslator,
			SegmentBundleLemmatizedEventPublisher segmentBundleLemmatizedEventPublisher) {
		return new WordLemmatizer(lemmatizer, textTranslator, segmentBundleLemmatizedEventPublisher);
	}

	@Bean
	public SegmentBundleCreatedController lemmatizeTranslatedSegmentBundle(WordLemmatizer wordLemmatizer) {
		return new SegmentBundleCreatedController(wordLemmatizer);
	}

	@Bean
	public SpringSegmentBundleCreatedEventListener translatedSegmentBundleEventListener(
			SegmentBundleCreatedController segmentBundleCreatedController,
			SegmentBundleTranslatedEventMapper eventMapper) {
		return new SpringSegmentBundleCreatedEventListener(segmentBundleCreatedController, eventMapper);
	}

}
