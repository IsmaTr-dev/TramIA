package dev.tramia.procedimiento.controller;

import dev.tramia.procedimiento.dto.DefinicionProcedimiento;
import dev.tramia.procedimiento.dto.ProvinciaCatalogo;
import dev.tramia.procedimiento.service.CatalogosService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "catalogos")
class CatalogosController {

  private final CatalogosService catalogos;

  CatalogosController(CatalogosService catalogos) {
    this.catalogos = catalogos;
  }

  @GetMapping("/procedimientos/{codigo}")
  DefinicionProcedimiento obtenerProcedimiento(@PathVariable String codigo) {
    return catalogos.vigente(codigo);
  }

  @GetMapping("/procedimiento-versiones/{id}")
  DefinicionProcedimiento obtenerVersionProcedimiento(@PathVariable UUID id) {
    return catalogos.version(id);
  }

  @GetMapping("/provincias")
  List<ProvinciaCatalogo> listarProvincias() {
    return catalogos.provincias();
  }
}
