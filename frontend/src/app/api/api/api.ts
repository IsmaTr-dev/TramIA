export * from './catalogos.service';
import { CatalogosService } from './catalogos.service';
export * from './expedientes.service';
import { ExpedientesService } from './expedientes.service';
export const APIS = [CatalogosService, ExpedientesService];
