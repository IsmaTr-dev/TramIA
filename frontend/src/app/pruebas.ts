/** Ayudas de las pruebas de pantalla para los controles de Material. */
type Estable = () => Promise<unknown>;

/** Abre un mat-select y devuelve los textos de sus opciones. La lista vive fuera del componente. */
export async function abrirLista(lista: Element, estable: Estable): Promise<HTMLElement[]> {
  lista.querySelector<HTMLElement>('.mat-mdc-select-trigger')!.click();
  await estable();
  return [...document.querySelectorAll<HTMLElement>('mat-option')];
}

export async function elegir(lista: Element, etiqueta: string, estable: Estable): Promise<void> {
  const opciones = await abrirLista(lista, estable);
  opciones.find((o) => o.textContent!.trim() === etiqueta)!.click();
  await estable();
}
