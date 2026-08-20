FROM python:3.13-slim

WORKDIR /app

COPY requirements.txt .

RUN pip install --no-cache-dir -r requirements.txt && \
    python -m spacy download da_core_news_sm && \
    python -m spacy download de_core_news_sm && \
    python -m spacy download en_core_web_sm && \
    python -m spacy download es_core_news_sm && \
    python -m spacy download fr_core_news_sm && \
    python -m spacy download it_core_news_sm && \
    python -m spacy download pt_core_news_sm && \
    python -m spacy download sv_core_news_sm

RUN useradd --system --uid 10001 --create-home appuser

COPY --chown=10001:10001 app ./app

USER 10001

EXPOSE 8000

CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
