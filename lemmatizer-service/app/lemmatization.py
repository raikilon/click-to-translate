from typing import Dict

import spacy


MODEL_NAMES = {
    "de": "de_core_news_sm",
    "da": "da_core_news_sm",
    "en": "en_core_web_sm",
    "es": "es_core_news_sm",
    "fr": "fr_core_news_sm",
    "it": "it_core_news_sm",
    "pt": "pt_core_news_sm",
    "sv": "sv_core_news_sm",
}


class LemmatizationService:

    def __init__(self) -> None:
        self._loaded_models: Dict[str, spacy.Language] = {}

    def load_models(self) -> None:
        self._loaded_models.clear()
        for language, model_name in MODEL_NAMES.items():
            self._loaded_models[language] = spacy.load(model_name)

    def clear_models(self) -> None:
        self._loaded_models.clear()

    def ready_languages(self) -> list[str]:
        return sorted(self._loaded_models.keys())

    def lemmatize(self, language: str, text: str) -> str:
        normalized_language = self._normalize_language(language)

        if normalized_language is None:
            return text.strip()

        nlp = self._loaded_models.get(normalized_language)

        if nlp is None:
            raise IllegalStateException(f"Model not loaded for language: {language}")

        document = nlp(text.strip())
        return " ".join(token.lemma_ or token.text for token in document)

    def _normalize_language(self, language: str) -> str | None:
        normalized_language = language.strip().lower()
        if normalized_language not in MODEL_NAMES:
            return None
        return normalized_language


class IllegalStateException(Exception):
    pass


lemmatization_service = LemmatizationService()
