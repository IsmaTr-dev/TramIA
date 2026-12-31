import pytest
from fastapi.testclient import TestClient

from ia_service.db import base_de_datos_disponible, motor, url_bd
from ia_service.main import app


@pytest.fixture
def cliente():
    yield TestClient(app)
    app.dependency_overrides.clear()


@pytest.mark.parametrize(
    ("disponible", "codigo", "estado"), [(True, 200, "UP"), (False, 503, "DOWN")]
)
def test_salud_segun_la_base_de_datos(cliente, disponible, codigo, estado):
    app.dependency_overrides[base_de_datos_disponible] = lambda: disponible

    respuesta = cliente.get("/health")

    assert respuesta.status_code == codigo
    assert respuesta.json() == {"status": estado}


def test_una_base_de_datos_inaccesible_no_lanza_error(monkeypatch):
    monkeypatch.setenv("IA_DB_PASSWORD", "da-igual")
    monkeypatch.setenv("DB_PORT", "1")
    motor.cache_clear()

    assert base_de_datos_disponible() is False

    motor.cache_clear()


def test_sin_contrasena_falla_con_un_mensaje_claro(monkeypatch):
    monkeypatch.delenv("IA_DB_PASSWORD", raising=False)

    with pytest.raises(RuntimeError, match="IA_DB_PASSWORD"):
        url_bd()
