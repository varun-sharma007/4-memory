import os
from functools import lru_cache
from typing import List

from fastapi import FastAPI
from pydantic import BaseModel, Field
from sentence_transformers import SentenceTransformer


MODEL_NAME = os.getenv(
    "MODEL_NAME",
    "sentence-transformers/all-mpnet-base-v2"
)

app = FastAPI(
    title="Four-Memory Embedding Service",
    version="1.0.0"
)


class EmbeddingRequest(BaseModel):
    texts: List[str] = Field(min_length=1, max_length=100)


class EmbeddingResponse(BaseModel):
    model: str
    dimensions: int
    vectors: List[List[float]]


@lru_cache(maxsize=1)
def model() -> SentenceTransformer:
    return SentenceTransformer(MODEL_NAME)


@app.get("/health")
def health():
    return {
        "status": "UP",
        "model": MODEL_NAME
    }


@app.post("/v1/embeddings", response_model=EmbeddingResponse)
def embeddings(request: EmbeddingRequest):
    encoded = model().encode(
        request.texts,
        normalize_embeddings=True,
        convert_to_numpy=True
    )

    vectors = encoded.tolist()

    return EmbeddingResponse(
        model=MODEL_NAME,
        dimensions=len(vectors[0]),
        vectors=vectors
    )