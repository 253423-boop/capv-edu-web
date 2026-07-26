import { navigation } from "../router/routes.js";
import { el, icon } from "../utils/dom.js";
import { endSession } from "../auth/session.js";
import { upgradeMaterialControls } from "../components/material-adapter.js";

export async function renderPublic(app, content) {
  app.replaceChildren(content);
  upgradeMaterialControls(app);
  document.title = "CAPV EDU Web";
}

export async function renderPrivate(app, content, session, currentHash) {
  applySavedTheme();
  const shell = el("div", { className: "app-shell", id: "app-shell" });
  const drawer = navigationDrawerFor(session.user, currentHash);
  shell.append(drawer);

  const mainArea = el("div", { className: "main-area" });
  const topbar = el("header", { className: "topbar" });
  const menuButton = el("md-icon-button", { className: "mobile-menu", type: "button", "aria-label": "Abrir menú", "aria-controls": "navigation-drawer", "aria-expanded": "false" }, icon("menu-2"));
  const themeButton = el("md-icon-button", { type: "button", id: "theme-toggle", title: "Cambiar tema", "aria-label": "Cambiar tema" }, icon(currentTheme() === "dark" ? "sun" : "moon"));
  const profileMenu = profileMenuFor(session.user);
  topbar.append(el("span", { className: "topbar-spacer", "aria-hidden": "true" }), el("div", { className: "cluster topbar-actions" }, [menuButton, themeButton, profileMenu]));

  const main = el("main", { id: "main-content", className: "page-content", tabindex: "-1", "data-programmatic-focus": "true" });
  main.append(content);
  mainArea.append(topbar, main);
  shell.append(mainArea);

  app.replaceChildren(shell);
  upgradeMaterialControls(app);

  const drawerElement = document.getElementById("navigation-drawer");
  const mobileQuery = window.matchMedia("(max-width: 700px)");
  const isMobile = () => mobileQuery.matches;
  const setMenuOpen = open => {
    shell.classList.toggle("menu-open", open);
    menuButton.setAttribute("aria-expanded", String(open));
    if (!drawerElement) return;
    if (isMobile()) {
      drawerElement.opened = open;
      drawerElement.toggleAttribute("opened", open);
      drawerElement.inert = !open;
      drawerElement.setAttribute("aria-hidden", String(!open));
    } else {
      drawerElement.opened = true;
      drawerElement.setAttribute("opened", "");
      drawerElement.inert = false;
      drawerElement.removeAttribute("aria-hidden");
    }
  };
  setMenuOpen(false);
  mobileQuery.addEventListener?.("change", () => setMenuOpen(false));
  menuButton.addEventListener("click", () => setMenuOpen(!shell.classList.contains("menu-open")));
  shell.addEventListener("click", event => {
    if (event.target.closest(".navigation-drawer md-list-item") && shell.classList.contains("menu-open")) {
      setMenuOpen(false);
    }
  });
  shell.addEventListener("keydown", event => {
    if (event.key === "Escape" && shell.classList.contains("menu-open")) {
      setMenuOpen(false);
      menuButton.focus();
    }
  });
  document.getElementById("profile-logout-button")?.addEventListener("click", () => {
    endSession();
    location.hash = "#/login";
  });
  themeButton.addEventListener("click", () => {
    const next = currentTheme() === "dark" ? "light" : "dark";
    localStorage.setItem("capv:theme", next);
    applyTheme(next);
    themeButton.replaceChildren(icon(next === "dark" ? "sun" : "moon"));
  });
}

function navigationDrawerFor(user, currentHash) {
  const navList = el("md-list", { className: "navigation-list", id: "role-navigation" });
  for (const [label, href, iconName] of navigation[user.rol] ?? []) {
    const itemIcon = icon(iconName);
    itemIcon.setAttribute("slot", "start");
    const item = el("md-list-item", { className: `navigation-item${href === currentHash ? " is-active" : ""}`, href }, [
      itemIcon,
      el("div", { slot: "headline", text: label })
    ]);
    if (href === currentHash) item.setAttribute("aria-current", "page");
    navList.append(item);
  }

  const drawer = el("md-navigation-drawer", { className: "navigation-drawer", id: "navigation-drawer", pivot: "start", "aria-label": "Navegación principal" },
    el("div", { className: "drawer-content" }, [
      el("a", { className: "app-brand", href: "#/" }, [
        el("img", {
          src: "./assets/images/logo.jpg",
          alt: "CAPV EDU",
          className: "app-brand-logo"
        }),
        el("span", { className: "app-brand-copy" }, [
          el("strong", { text: "Capv Edu" }),
          el("small", { text: "Asesorías en línea" })
        ])
      ]),
      el("nav", { "aria-label": "Secciones" }, navList)
    ])
  );
  return drawer;
}

function labelForRole(role) {
  return ({ administrador: "Administración", estudiante: "Portal del estudiante", docente: "Portal del docente" })[role] ?? role;
}

function profileMenuFor(user) {
  const roleLabel = labelForRole(user.rol);
  const summary = el("summary", { className: "profile-trigger", "aria-label": "Abrir perfil" }, [
    avatarForRole(user.rol)
  ]);
  const content = el("md-outlined-card", { className: "card stack-sm profile-menu" }, [
    el("div", { className: "cluster" }, [
      avatarForRole(user.rol, "large"),
      el("span", { className: "profile-copy" }, [el("strong", { text: user.nombre }), el("small", { text: roleLabel })])
    ]),
    el("md-filled-button", { className: "danger-action full-width", id: "profile-logout-button", type: "button" }, "Cerrar sesión")
  ]);
  return el("details", {}, [summary, content]);
}

function avatarForRole(role) {
  const labels = { administrador: "AD", estudiante: "ES", docente: "DO" };
  return el("span", { className: `profile-avatar profile-avatar-${role}`, text: labels[role] ?? "US", "aria-hidden": "true" });
}

function currentTheme() {
  return localStorage.getItem("capv:theme") === "dark" ? "dark" : "light";
}

function applySavedTheme() {
  applyTheme(currentTheme());
}

function applyTheme(theme) {
  const root = document.documentElement;
  if (theme === "dark") {
    root.style.setProperty("--color-app-bg", "#0F172A");
    root.style.setProperty("--color-surface", "#111827");
    root.style.setProperty("--color-text", "#E5E7EB");
    root.style.setProperty("--color-text-secondary", "#CBD5E1");
    root.style.setProperty("--color-border", "#334155");
    root.style.setProperty("--color-logo", "#F8FAFC");
    root.style.setProperty("--color-active", "#1E293B");
    root.style.setProperty("--md-sys-color-background", "#0F172A");
    root.style.setProperty("--md-sys-color-surface", "#111827");
    root.style.setProperty("--md-sys-color-on-surface", "#E5E7EB");
    root.style.setProperty("--md-sys-color-on-background", "#E5E7EB");
    root.style.setProperty("--md-sys-color-on-surface-variant", "#CBD5E1");
    root.style.setProperty("--md-sys-color-outline", "#334155");
    root.style.setProperty("--md-sys-color-surface-container", "#1E293B");
    root.style.setProperty("--md-sys-color-surface-container-high", "#1E293B");
    return;
  }
  for (const name of [
    "--color-app-bg", "--color-surface", "--color-text", "--color-text-secondary", "--color-border", "--color-logo", "--color-active",
    "--md-sys-color-background", "--md-sys-color-surface", "--md-sys-color-on-surface", "--md-sys-color-on-background",
    "--md-sys-color-on-surface-variant", "--md-sys-color-outline", "--md-sys-color-surface-container", "--md-sys-color-surface-container-high"
  ]) {
    root.style.removeProperty(name);
  }
}
