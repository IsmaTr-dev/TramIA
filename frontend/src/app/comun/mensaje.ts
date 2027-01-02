import { Pipe, PipeTransform } from '@angular/core';

/** El primer error de un campo, como frase. Los del servidor llegan en minúscula. */
@Pipe({ name: 'mensaje' })
export class MensajePipe implements PipeTransform {
  transform(errores: readonly { message?: string }[]): string {
    const texto = errores[0]?.message ?? '';
    return texto.charAt(0).toUpperCase() + texto.slice(1);
  }
}
