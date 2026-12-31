"""API de ia-service."""

from typing import Annotated

from fastapi import Depends, FastAPI
from fastapi.responses import JSONResponse

from ia_service.db import base_de_datos_disponible

app = FastAPI(title="TramIA ia-service")


@app.get("/health")
def health(disponible: Annotated[bool, Depends(base_de_datos_disponible)]) -> JSONResponse:
    # Mismo formato que Actuator, para que el frontend trate igual los dos servicios
    if disponible:
        return JSONResponse({"status": "UP"})
    return JSONResponse({"status": "DOWN"}, status_code=503)
