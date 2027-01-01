// The site's few moving parts: theme, accent, copy, the wall's height and the live demo.
(() => {
  const root = document.documentElement;
  const store = (key, value) => { try { value ? localStorage.setItem(key, value) : localStorage.removeItem(key); } catch (e) {} };

  // Theme: follows the system, then light, then dark.
  const theme = document.getElementById("theme-button");
  const themeLabel = () => {
    const t = root.dataset.theme;
    theme.setAttribute("aria-label", t ? `Theme: ${t}` : "Theme: follows the system");
    theme.title = theme.getAttribute("aria-label");
  };
  if (theme) {
    themeLabel();
    theme.addEventListener("click", () => {
      const next = { "": "light", light: "dark", dark: "" }[root.dataset.theme || ""];
      if (next) root.dataset.theme = next; else delete root.dataset.theme;
      store("paneui-theme", next);
      themeLabel();
    });
  }

  // Accent: one of PaneAccents, for the whole site and the live demo.
  const button = document.getElementById("accent-button");
  const menu = document.getElementById("accent-menu");
  const swatches = menu ? [...menu.querySelectorAll(".swatch")] : [];
  const mark = () => swatches.forEach(s => s.setAttribute("aria-checked", String(s.dataset.accent === root.dataset.accent)));
  const close = (focus) => {
    if (!menu || menu.hidden) return;
    menu.hidden = true;
    button.setAttribute("aria-expanded", "false");
    if (focus) button.focus();
  };
  if (button && menu) {
    mark();
    button.addEventListener("click", () => {
      const open = menu.hidden;
      menu.hidden = !open;
      button.setAttribute("aria-expanded", String(open));
      if (open) (swatches.find(s => s.getAttribute("aria-checked") === "true") || swatches[0]).focus();
    });
    swatches.forEach((s, i) => {
      s.addEventListener("click", () => {
        root.dataset.accent = s.dataset.accent;
        store("paneui-accent", s.dataset.accent === "Indigo" ? "" : s.dataset.accent);
        mark();
        close(true);
      });
      s.addEventListener("keydown", e => {
        const step = { ArrowRight: 1, ArrowDown: 4, ArrowLeft: -1, ArrowUp: -4 }[e.key];
        if (step) { e.preventDefault(); swatches[(i + step + swatches.length) % swatches.length].focus(); }
      });
    });
    document.addEventListener("click", e => { if (!e.target.closest(".accent-picker")) close(false); });
    document.addEventListener("keydown", e => { if (e.key === "Escape") close(true); });
  }

  // Copy buttons say so for a moment, then go back.
  document.querySelectorAll("[data-copy]").forEach(b => b.addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(b.dataset.copy);
      b.textContent = "Copied";
      setTimeout(() => { b.textContent = "Copy"; }, 1600);
    } catch (e) {}
  }));

  // The wall lays out its tiles the way Showcase.kt does, so its frame is as tall as they are.
  const wall = document.querySelector(".wall");
  if (wall) {
    const size = () => {
      const width = wall.clientWidth;
      const columns = width >= 1000 ? 4 : width >= 720 ? 3 : width >= 480 ? 2 : 1;
      const tiles = columns === 1 ? 6 : 12;
      const rows = Math.ceil(tiles / columns);
      wall.style.setProperty("--wall-height", `${rows * 204 + (rows - 1) * 12}px`);
      wall.classList.toggle("posterless", columns !== 4);
    };
    size();
    new ResizeObserver(size).observe(wall);
  }

  // The live demo loads after the page has drawn. Browsers without WebAssembly GC say why it's missing.
  if (document.getElementById("catalog")) {
    const fail = () => {
      const note = document.querySelector(".loading");
      if (note) note.textContent = "This browser can't run the live demo. Recent Chrome, Edge, Firefox and Safari can.";
    };
    const start = () => import("./live/catalog.mjs").catch(fail);
    if (document.readyState === "complete") setTimeout(start, 0); else addEventListener("load", start);
  }
  // The components table: words and groups narrow it, the headers sort it, and the URL keeps the groups.
  const sheet = document.querySelector(".sheet");
  if (sheet) {
    const search = document.getElementById("sheet-search");
    const count = document.getElementById("sheet-count");
    const empty = document.getElementById("sheet-empty");
    const chips = [...document.querySelectorAll(".chip[data-group]")];
    const body = sheet.tBodies[0];
    const rows = [...body.rows];
    const total = rows.length;
    const chosen = () => chips.filter(c => c.getAttribute("aria-pressed") === "true").map(c => c.dataset.group);

    const apply = () => {
      const words = search.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
      const groups = chosen();
      let shown = 0;
      rows.forEach(r => {
        const show = (!groups.length || groups.includes(r.dataset.group)) && words.every(w => r.dataset.words.includes(w));
        r.hidden = !show;
        if (show) shown++;
      });
      count.textContent = shown === total ? `${total} components` : `${shown} of ${total} components`;
      empty.hidden = shown > 0;
      sheet.parentElement.hidden = shown === 0;
      const hash = groups.join(",");
      history.replaceState(null, "", hash ? `#${hash}` : location.pathname + location.search);
    };

    const fromHash = () => {
      const wanted = decodeURIComponent(location.hash.slice(1)).split(",");
      chips.forEach(c => c.setAttribute("aria-pressed", String(wanted.includes(c.dataset.group))));
    };
    fromHash();

    search.addEventListener("input", apply);
    chips.forEach(c => c.addEventListener("click", () => {
      c.setAttribute("aria-pressed", String(c.getAttribute("aria-pressed") !== "true"));
      apply();
    }));
    document.getElementById("sheet-clear").addEventListener("click", () => {
      search.value = "";
      chips.forEach(c => c.setAttribute("aria-pressed", "false"));
      apply();
      search.focus();
    });

    // "/" goes to the search from anywhere on the page; Escape clears it.
    document.addEventListener("keydown", e => {
      if (e.key === "/" && document.activeElement !== search && !e.target.closest("input, textarea")) {
        e.preventDefault();
        search.focus();
      }
    });
    search.addEventListener("keydown", e => {
      if (e.key === "Escape" && search.value) { e.stopPropagation(); search.value = ""; apply(); }
    });

    // A click anywhere on a row opens its page; the name stays the link for keyboards and screen readers.
    body.addEventListener("click", e => {
      const row = e.target.closest("tr");
      if (row && !e.target.closest("a")) row.querySelector("a").click();
    });

    // Sorting by name or group; the same header again reverses it.
    const sorts = [...sheet.querySelectorAll(".sort")];
    sorts.forEach(b => b.addEventListener("click", () => {
      const th = b.closest("th");
      const up = th.getAttribute("aria-sort") !== "ascending";
      sorts.forEach(o => o.closest("th").setAttribute("aria-sort", "none"));
      th.setAttribute("aria-sort", up ? "ascending" : "descending");
      const key = b.dataset.sort === "group"
        ? r => `${r.dataset.group} ${r.dataset.name}`
        : r => r.dataset.name;
      rows.sort((a, c) => key(a).localeCompare(key(c)) * (up ? 1 : -1)).forEach(r => body.appendChild(r));
    }));

    apply();
  }
})();
