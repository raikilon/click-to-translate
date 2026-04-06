package ch.clicktotranslate.lemmatizer.infrastructure;

import org.springframework.security.oauth2.client.annotation.ClientRegistrationId;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange("${lemmatizer.base-url}/api/v1/lemmatizations")
@ClientRegistrationId("lemmatizer")
public interface LemmatizerHttpClient {

	@PostExchange
	LemmatizationResponse lemmatize(@RequestBody LemmatizationRequest request);

}
