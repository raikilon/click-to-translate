package ch.clicktotranslate.lemmatizer.infrastructure;

import ch.clicktotranslate.lemmatizer.application.Lemmatizer;
import org.springframework.web.client.RestClientException;

public class HttpLemmatizer implements Lemmatizer {

	private final LemmatizerHttpClient lemmatizerHttpClient;

	public HttpLemmatizer(LemmatizerHttpClient lemmatizerHttpClient) {
		this.lemmatizerHttpClient = lemmatizerHttpClient;
	}

	@Override
	public String lemmatize(String text, String language) {
		if (text == null) {
			return null;
		}

		String normalizedText = text.trim();
		if (normalizedText.isEmpty()) {
			return normalizedText;
		}

		try {
			LemmatizationResponse response = lemmatizerHttpClient
				.lemmatize(new LemmatizationRequest(language, normalizedText));

			if (response == null || response.result() == null || response.result().isBlank()) {
				throw new IllegalStateException("Lemmatizer service returned no result.");
			}

			return response.result();
		}
		catch (RestClientException exception) {
			throw new IllegalStateException("Lemmatizer service call failed.", exception);
		}
	}

}
