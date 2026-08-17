import os
from contextlib import asynccontextmanager
from functools import lru_cache
from typing import List

from fastapi import FastAPI
from pydantic import BaseModel, Field
from sentence_transformers import SentenceTransformer


MODEL_NAME = os.getenv(
    "MODEL_NAME",
    "sentence-transformers/all-mpnet-base-v2"
)


@lru_cache(maxsize=1)
def model() -> SentenceTransformer:
    return SentenceTransformer(MODEL_NAME)


@asynccontextmanager
async def lifespan(application: FastAPI):
    # Download and load the model before reporting readiness.
    model()
    yield


app = FastAPI(
    title="Four-Memory Embedding Service",
    version="1.0.0",
    lifespan=lifespan
)


class EmbeddingRequest(BaseModel):
    texts: List[str] = Field(
        min_length=1,
        max_length=100
    )


class EmbeddingResponse(BaseModel):
    model: str
    dimensions: int
    vectors: List[List[float]]


@app.get("/health")
def health():
    return {
        "status": "UP",
        "model": MODEL_NAME,
        "loaded": model.cache_info().currsize > 0
    }


@app.post(
    "/v1/embeddings",
    response_model=EmbeddingResponse
)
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