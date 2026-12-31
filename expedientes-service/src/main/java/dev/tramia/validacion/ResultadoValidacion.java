package dev.tramia.validacion;

import dev.tramia.comun.Fallo;
import java.util.List;

/** Se separa lo que falta, admisible en un borrador, de lo que está mal. */
public record ResultadoValidacion(List<Fallo> faltan, List<Fallo> erroneos) {}
