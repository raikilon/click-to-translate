package ch.clicktotranslate.lemmatizer.infrastructure;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.client.RestClientException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

class HttpLemmatizerTest {

	@Test
	void givenWordAndLanguage_whenLemmatize_thenReturnsLemma() {
		TestContext context = new TestContext();
		context.givenLemmatizerResponse();

		String result = context.underTest.lemmatize(context.text, context.language);

		assertThat(result).isEqualTo(context.expectedLemma);
		context.verifyLemmatizerCall();
	}

	@Test
	void givenBlankText_whenLemmatize_thenReturnsBlankTextWithoutCallingClient() {
		TestContext context = new TestContext();

		String result = context.underTest.lemmatize(context.blankText, context.language);

		assertThat(result).isEqualTo("");
		verifyNoInteractions(context.lemmatizerHttpClient);
	}

	@Test
	void givenNullText_whenLemmatize_thenReturnsNullWithoutCallingClient() {
		TestContext context = new TestContext();

		String result = context.underTest.lemmatize(null, context.language);

		assertThat(result).isNull();
		verifyNoInteractions(context.lemmatizerHttpClient);
	}

	@Test
	void givenMissingResult_whenLemmatize_thenThrowsException() {
		TestContext context = new TestContext();
		context.givenMissingResult();

		assertThatThrownBy(() -> context.underTest.lemmatize(context.text, context.language))
			.isInstanceOf(IllegalStateException.class)
			.hasMessage("Lemmatizer service returned no result.");
	}

	@Test
	void givenHttpFailure_whenLemmatize_thenThrowsException() {
		TestContext context = new TestContext();
		context.givenHttpFailure();

		assertThatThrownBy(() -> context.underTest.lemmatize(context.text, context.language))
			.isInstanceOf(IllegalStateException.class)
			.hasMessage("Lemmatizer service call failed.");
	}

	private static final class TestContext {

		private final LemmatizerHttpClient lemmatizerHttpClient = Mockito.mock(LemmatizerHttpClient.class);

		private final HttpLemmatizer underTest = new HttpLemmatizer(lemmatizerHttpClient);

		private final String text = "Haeuser";

		private final String blankText = "   ";

		private final String language = "DE";

		private final String expectedLemma = "Haus";

		private void givenLemmatizerResponse() {
			given(lemmatizerHttpClient.lemmatize(new LemmatizationRequest(language, text)))
				.willReturn(new LemmatizationResponse(expectedLemma));
		}

		private void givenMissingResult() {
			given(lemmatizerHttpClient.lemmatize(new LemmatizationRequest(language, text)))
				.willReturn(new LemmatizationResponse(" "));
		}

		private void givenHttpFailure() {
			given(lemmatizerHttpClient.lemmatize(new LemmatizationRequest(language, text)))
				.willThrow(new RestClientException("failed"));
		}

		private void verifyLemmatizerCall() {
			Mockito.verify(lemmatizerHttpClient).lemmatize(new LemmatizationRequest(language, text));
		}

	}

}
