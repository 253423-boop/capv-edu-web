export async function loadTemplate(path) {
  const url = new URL(`../../views/${path}`, import.meta.url);
  url.searchParams.set("v", Date.now());
  const response = await fetch(url, { cache: "no-store" });
  if (!response.ok) throw new Error(`No se pudo cargar la plantilla ${path}.`);
  const text = await response.text();
  const documentNode = new DOMParser().parseFromString(text, "text/html");
  const fragment = document.createDocumentFragment();
  for (const child of [...documentNode.body.childNodes]) fragment.append(child);
  return fragment;
}

export async function loadComponent(path) {
  const url = new URL(`../../components/${path}`, import.meta.url);
  const response = await fetch(url);
  if (!response.ok) throw new Error(`No se pudo cargar el componente ${path}.`);
  const text = await response.text();
  const documentNode = new DOMParser().parseFromString(text, "text/html");
  const fragment = document.createDocumentFragment();
  for (const child of [...documentNode.body.childNodes]) fragment.append(child);
  return fragment;
}
