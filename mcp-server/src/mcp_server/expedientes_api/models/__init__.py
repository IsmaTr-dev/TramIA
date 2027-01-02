"""Contains all the data models used in inputs/outputs"""

from .alta_peticion import AltaPeticion
from .alta_peticion_datos import AltaPeticionDatos
from .crear_expediente_body import CrearExpedienteBody
from .datos_interesado import DatosInteresado
from .datos_interesado_sexo import DatosInteresadoSexo
from .definicion_fase import DefinicionFase
from .definicion_fase_formulario_type_0 import DefinicionFaseFormularioType0
from .definicion_procedimiento import DefinicionProcedimiento
from .definicion_tipo_documento import DefinicionTipoDocumento
from .definicion_transicion import DefinicionTransicion
from .detalle_expediente import DetalleExpediente
from .documento_aportado import DocumentoAportado
from .documento_peticion import DocumentoPeticion
from .evento_consulta import EventoConsulta
from .evento_consulta_accion import EventoConsultaAccion
from .evento_consulta_antes_type_0 import EventoConsultaAntesType0
from .evento_consulta_despues_type_0 import EventoConsultaDespuesType0
from .evento_consulta_origen import EventoConsultaOrigen
from .fallo import Fallo
from .fase_recorrida import FaseRecorrida
from .fase_recorrida_datos import FaseRecorridaDatos
from .formulario_peticion import FormularioPeticion
from .formulario_peticion_datos import FormularioPeticionDatos
from .interesado_peticion import InteresadoPeticion
from .pagina_expedientes import PaginaExpedientes
from .problema import Problema
from .problema_codigo import ProblemaCodigo
from .provincia_catalogo import ProvinciaCatalogo
from .requisitos_transicion import RequisitosTransicion
from .resultado_operacion import ResultadoOperacion
from .resumen_expediente import ResumenExpediente
from .tipo_aportado import TipoAportado
from .transicion_peticion import TransicionPeticion

__all__ = (
    "AltaPeticion",
    "AltaPeticionDatos",
    "CrearExpedienteBody",
    "DatosInteresado",
    "DatosInteresadoSexo",
    "DefinicionFase",
    "DefinicionFaseFormularioType0",
    "DefinicionProcedimiento",
    "DefinicionTipoDocumento",
    "DefinicionTransicion",
    "DetalleExpediente",
    "DocumentoAportado",
    "DocumentoPeticion",
    "EventoConsulta",
    "EventoConsultaAccion",
    "EventoConsultaAntesType0",
    "EventoConsultaDespuesType0",
    "EventoConsultaOrigen",
    "Fallo",
    "FaseRecorrida",
    "FaseRecorridaDatos",
    "FormularioPeticion",
    "FormularioPeticionDatos",
    "InteresadoPeticion",
    "PaginaExpedientes",
    "Problema",
    "ProblemaCodigo",
    "ProvinciaCatalogo",
    "RequisitosTransicion",
    "ResultadoOperacion",
    "ResumenExpediente",
    "TipoAportado",
    "TransicionPeticion",
)
