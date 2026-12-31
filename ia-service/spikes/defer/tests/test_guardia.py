import pytest

from guardia import ESCRITURA, LECTURA, Presupuesto, decidir

ENTRADA = {"numero": "EXP-1", "texto": "hola"}


def reservas():
    hechas = set()

    def reservar(tool_use_id):
        if tool_use_id in hechas:
            return False
        hechas.add(tool_use_id)
        return True

    return reservar


def aprobada(entrada=ENTRADA):
    return {"aprobada": True, "entrada": entrada}


def test_la_lectura_se_permite():
    assert decidir(LECTURA, {}, "t1", None, reservas())[0] == "allow"


def test_la_escritura_sin_decision_se_difiere():
    assert decidir(ESCRITURA, ENTRADA, "t1", None, reservas())[0] == "defer"


def test_la_escritura_aprobada_se_permite():
    assert decidir(ESCRITURA, ENTRADA, "t1", aprobada(), reservas())[0] == "allow"


def test_la_escritura_rechazada_se_deniega_y_lo_explica():
    decision, motivo = decidir(
        ESCRITURA, ENTRADA, "t1", {"aprobada": False, "entrada": ENTRADA}, reservas()
    )
    assert decision == "deny"
    assert "rechazado" in motivo


@pytest.mark.parametrize("herramienta", ["Bash", "Read", "ToolSearch", "mcp__otro__borrar"])
def test_lo_desconocido_se_deniega(herramienta):
    assert decidir(herramienta, {}, "t1", None, reservas())[0] == "deny"


def test_argumentos_distintos_de_los_aprobados_se_deniegan():
    otra = {"numero": "EXP-1", "texto": "otra cosa"}
    assert decidir(ESCRITURA, otra, "t1", aprobada(), reservas())[0] == "deny"


def test_una_aprobacion_solo_se_usa_una_vez():
    reservar = reservas()
    assert decidir(ESCRITURA, ENTRADA, "t1", aprobada(), reservar)[0] == "allow"
    assert decidir(ESCRITURA, ENTRADA, "t1", aprobada(), reservar)[0] == "deny"


def test_el_presupuesto_no_suma_dos_veces_una_sesion_reanudada(tmp_path):
    presupuesto = Presupuesto(tmp_path / "coste.json", tope=1.0)
    presupuesto.registrar("s1", 0.02)
    presupuesto.registrar("s1", 0.03)
    presupuesto.registrar("s2", 0.01)
    assert presupuesto.total() == pytest.approx(0.04)


def test_el_presupuesto_se_niega_a_seguir_cerca_del_tope(tmp_path):
    presupuesto = Presupuesto(tmp_path / "coste.json", tope=0.10)
    presupuesto.comprobar(margen=0.05)
    presupuesto.registrar("s1", 0.06)
    with pytest.raises(RuntimeError):
        presupuesto.comprobar(margen=0.05)
