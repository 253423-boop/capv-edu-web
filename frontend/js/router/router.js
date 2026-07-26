import { routes } from "./routes.js";
import { getSession, homeForRole } from "../auth/session.js";
import { loadTemplate } from "../core/template-loader.js";
import { renderPublic, renderPrivate } from "../core/shell.js";
import { initializeController } from "../modules/controllers.js?v=20260721.4";

function currentPath() {
  const raw = location.hash.replace(/^#/, "") || "/";
  return raw.startsWith("/") ? raw : `/${raw}`;
}

export async function navigate() {
  const app = document.getElementById("app");
  let path = currentPath();
  const session = getSession();

  if (path === "/") {
    location.replace(session ? homeForRole(session.user.rol) : "#/login");
    return;
  }

  let route = routes.find(item => item.path === path);
  if (!route) route = routes.find(item => item.path === "/404");

  if (!route.public && !session) {
    location.replace("#/login");
    return;
  }
  if (route.role && route.role !== session?.user?.rol) {
    location.replace("#/acceso-denegado");
    return;
  }
  if (route.public && session && ["/login","/registro","/recuperar-contrasena"].includes(route.path)) {
    location.replace(homeForRole(session.user.rol));
    return;
  }

  try {
    const content = await loadTemplate(route.template);
    if (route.role) await renderPrivate(app, content, session, `#${route.path}`);
    else await renderPublic(app, content);
    await initializeController(route.controller, { session, route });
    document.getElementById("main-content")?.focus({ preventScroll: true });
  } catch (error) {
    console.error(error);
    const main = document.createElement("main");
    main.className = "empty-state";
    const title = document.createElement("h1");
    title.textContent = "No fue posible cargar la vista";
    const message = document.createElement("p");
    message.textContent = "Revisa que el proyecto se ejecute mediante un servidor local.";
    main.append(title, message);
    app.replaceChildren(main);
  }
}

export function startRouter() {
  window.addEventListener("hashchange", navigate);
  navigate();
}
