package io.github.frantica.paneui.catalog.gallery

import io.github.frantica.paneui.tokens.PaneAccents
import java.io.File

/** One shot, drawn in both themes. */
internal class Drawn(val shot: Shot, val light: Picture, val dark: Picture)

/** Everything a page needs about one component. */
internal class Page(val entry: Entry, val shots: List<Drawn>, val api: List<Signature>) {
    /** The KDoc, or the entry's own summary where a component has none. */
    val doc: List<String> get() = api.firstOrNull()?.doc?.takeIf { it.isNotEmpty() } ?: listOf(entry.summary)
    val lead: String get() = doc.first().let { it.substringBefore(". ") + if (it.contains(". ")) "." else "" }
}

/**
 * Writes the website: the home page with the live demo and the wall, a page per component and the
 * principles. Colours, spacing, corners, type and motion all come from tokens.css, which
 * [Tokens] writes from PaneUI's own tokens.
 */
internal object Site {
    private const val Version = "0.1.0"
    private const val Repo = "https://github.com/Frantica/PaneUI"
    private const val Home = "https://frantica.github.io/PaneUI/"
    private const val Coordinates = "io.github.frantica.paneui:paneui:$Version"

    /** Components on main that the release on Maven Central doesn't have yet, with the version they come in. */
    private val Upcoming = mapOf("nav-rail" to "0.1.1")

    fun write(dir: File, pages: List<Page>, stage: Pair<String, String>, wall: Drawn?, principles: String) {
        File(dir, "components").mkdirs()
        File(dir, "index.html").writeText(home(pages, stage, wall, principles))
        File(dir, "principles.html").writeText(principlesPage(principles, stage))
        File(dir, "components.html").writeText(sheet(pages, stage))
        val paths = listOf("", "components.html", "principles.html") + pages.map { "components/${it.entry.id}.html" }
        File(dir, "sitemap.xml").writeText(
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n" +
                paths.joinToString("") { "  <url><loc>$Home$it</loc></url>\n" } + "</urlset>\n",
        )
        pages.forEachIndexed { i, page ->
            File(dir, "components/${page.entry.id}.html").writeText(component(pages, i, stage))
        }
    }

    /** Tells search engines what the site is about: a library, its code, where to get it and its licence. */
    private fun jsonLd(count: Int): String =
        "<script type=\"application/ld+json\">" +
            """{"@context":"https://schema.org","@type":"SoftwareSourceCode","name":"PaneUI",""" +
            """"description":"$count Compose Multiplatform components for Android and iOS, in Matte and Glass.",""" +
            """"url":"$Home","codeRepository":"$Repo","programmingLanguage":"Kotlin",""" +
            """"runtimePlatform":["Android","iOS"],"license":"https://www.apache.org/licenses/LICENSE-2.0",""" +
            """"version":"$Version","author":{"@type":"Person","name":"Frantica","url":"https://github.com/Frantica"}}""" +
            "</script>\n"

    // The shell every page shares.

    private fun shell(title: String, description: String, path: String, root: String, current: String, stage: Pair<String, String>, head: String = "", body: String): String = """
        |<!DOCTYPE html>
        |<html lang="en" data-accent="Indigo">
        |<head>
        |<meta charset="utf-8">
        |<meta name="viewport" content="width=device-width, initial-scale=1">
        |<meta name="google-site-verification" content="PgmyOGJTTN-kTZfCsdQrH5boqwoKCDh14ebcdwrgbyo">
        |<title>${esc(title)}</title>
        |<meta name="description" content="${esc(description)}">
        |<link rel="canonical" href="$Home$path">
        |<meta property="og:type" content="website">
        |<meta property="og:site_name" content="PaneUI">
        |<meta property="og:url" content="$Home$path">
        |<meta property="og:title" content="${esc(title)}">
        |<meta property="og:description" content="${esc(description)}">
        |<meta property="og:image" content="${Home}social.png">
        |<meta property="og:image:width" content="1280">
        |<meta property="og:image:height" content="640">
        |<meta name="twitter:card" content="summary_large_image">
        |<script>try{var d=document.documentElement,t=localStorage.getItem("paneui-theme"),a=localStorage.getItem("paneui-accent");if(t)d.dataset.theme=t;if(a)d.dataset.accent=a}catch(e){}</script>
        |<link rel="icon" href="${root}favicon.svg" type="image/svg+xml">
        |<link rel="stylesheet" href="${root}tokens.css">
        |<link rel="stylesheet" href="${root}site.css">
        |<style>:root{--stage-light:${stage.first};--stage-dark:${stage.second}}</style>
        |$head<script defer src="${root}site.js"></script>
        |</head>
        |<body>
        |<a class="skip" href="#main">Skip to content</a>
        |${bar(root, current)}
        |$body
        |<footer class="footer page t-caption muted">
        |  <span>PaneUI $Version</span><span>Apache 2.0</span><a href="$Repo">GitHub</a><a href="$Repo/blob/main/CHANGELOG.md">Changelog</a>
        |</footer>
        |</body>
        |</html>
        |""".trimMargin()

    private fun bar(root: String, current: String): String {
        fun link(name: String, href: String) =
            "<a class=\"pill t-label\" href=\"$href\"${if (name == current) " aria-current=\"page\"" else ""}>$name</a>"
        val swatches = PaneAccents.all.joinToString("") {
            "<button class=\"swatch\" role=\"menuitemradio\" aria-checked=\"false\" data-accent=\"${it.name}\" " +
                "style=\"--swatch-light:${hex(it.light.value)};--swatch-dark:${hex(it.dark.value)}\" aria-label=\"${it.name}\"></button>"
        }
        return """
            |<header class="bar">
            |  <nav class="bar-inner glass" aria-label="Site">
            |    <a class="brand t-title" href="${root}index.html">PaneUI</a>
            |    <div class="bar-links">${link("Components", "${root}components.html")}${link("Principles", "${root}principles.html")}${link("GitHub", Repo)}</div>
            |    <div class="bar-tools">
            |      <div class="accent-picker">
            |        <button class="icon-button" id="accent-button" aria-haspopup="menu" aria-expanded="false" aria-controls="accent-menu" aria-label="Accent colour"><span class="dot"></span></button>
            |        <div class="menu" id="accent-menu" role="menu" aria-label="Accent colour" hidden>$swatches</div>
            |      </div>
            |      <button class="icon-button" id="theme-button" aria-label="Theme: follows the system">$ThemeIcon</button>
            |    </div>
            |  </nav>
            |</header>
            |""".trimMargin()
    }

    // Home.

    private fun home(pages: List<Page>, stage: Pair<String, String>, wall: Drawn?, principles: String): String {
        val groups = Groups.joinToString("\n") { group ->
            val items = pages.filter { it.entry.group == group }
            """
            |<section class="group" id="${slug(group)}" aria-labelledby="g-${slug(group)}">
            |  <h3 class="t-headline" id="g-${slug(group)}">$group</h3>
            |  <ul class="cards">${items.joinToString("") { card(it) }}</ul>
            |</section>
            """.trimMargin()
        }
        val poster = wall?.let {
            "<div class=\"poster\" aria-hidden=\"true\">${pictures(it, "gallery/", alt = false, lazy = false)}</div>"
        }.orEmpty()
        val body = """
            |<main id="main">
            |<section class="hero page">
            |  <div class="hero-text">
            |    <h1 class="t-large-title">Components for Compose Multiplatform, in Matte and Glass.</h1>
            |    <p class="t-body muted">${pages.size} components with one API for Android and iOS. Each handles touch, keyboard, screen readers, large text and right-to-left, and needs nothing beyond Compose Foundation.</p>
            |    <div class="install">
            |      <code class="install-code">implementation("<span class="s">$Coordinates</span>")</code>
            |      <button class="button soft small" data-copy="implementation(&quot;$Coordinates&quot;)">Copy</button>
            |    </div>
            |    <div class="actions">
            |      <a class="button prominent large" href="components.html">Browse components</a>
            |      <a class="button soft large" href="$Repo">Source on GitHub</a>
            |    </div>
            |    <ul class="facts t-caption muted">
            |      <li>$Version on Maven Central</li><li>Android 7 and newer</li><li>iOS, experimental</li><li>Apache 2.0</li>
            |    </ul>
            |  </div>
            |  <figure class="demo">
            |    <div class="phone">
            |      <div id="catalog" class="canvas"></div>
            |      <p class="loading t-caption muted" role="status">Loading the demo, about 13 MB</p>
            |    </div>
            |    <figcaption class="t-caption muted">The demo app, running in your browser. Try the Glass tab.</figcaption>
            |  </figure>
            |</section>
            |<section class="page section" aria-labelledby="wall-title">
            |  <header class="section-head">
            |    <h2 class="t-title" id="wall-title">Built with PaneUI</h2>
            |    <p class="t-body muted">Twelve everyday screens, each made of the components below and running live. With reduced motion they hold still.</p>
            |  </header>
            |  <div class="wall">$poster<div id="showcase" class="canvas" role="img" aria-label="Twelve small screens built with PaneUI: lights, a backup, photos under a glass tab bar, heating, a recipe, steps, an alarm, groceries, a dinner invite, rent, an inbox and a welcome screen."></div></div>
            |</section>
            |<section class="page section" id="components" aria-labelledby="components-title">
            |  <header class="section-head">
            |    <h2 class="t-title" id="components-title">Components</h2>
            |    <p class="t-body muted">Pictures are drawn by the library on Android, in the Frost glass tier. Lens, the refractive tier, needs a GPU; see it in the demo above.</p>
            |    <a class="button soft" href="components.html">Search all ${pages.size}</a>
            |  </header>
            |  $groups
            |</section>
            |<section class="page section" aria-labelledby="principles-title">
            |  <header class="section-head">
            |    <h2 class="t-title" id="principles-title">Principles</h2>
            |    <p class="t-body muted">Ten ideas from design writing, each kept by a token or a test rather than by memory.</p>
            |  </header>
            |  <ol class="principles">${principleList(principles)}</ol>
            |  <a class="button soft" href="principles.html">Read the principles</a>
            |</section>
            |</main>
            |""".trimMargin()
        val head = """
            |<script type="importmap">{ "imports": { "@js-joda/core": "./live/js-joda.mjs" } }</script>
            |<link rel="modulepreload" href="live/catalog.mjs">
            |""".trimMargin() + "\n"
        return shell(
            "PaneUI: Compose Multiplatform components in Matte and Glass",
            "${pages.size} Compose Multiplatform components for Android and iOS, in two materials: Matte and Glass. Live demo, pictures and API.",
            "", "", "", stage, head + jsonLd(pages.size), body,
        )
    }

    private fun card(page: Page): String {
        val first = page.shots.firstOrNull { !it.shot.motion } ?: page.shots.first()
        return "<li><a class=\"card\" href=\"components/${page.entry.id}.html\">" +
            "<span class=\"thumb\">${pictures(first, "gallery/", alt = false, lazy = true)}</span>" +
            "<span class=\"card-name t-headline\">${esc(page.entry.name)}</span>" +
            "<span class=\"card-text t-caption muted\">${inline(page.lead)}</span></a></li>"
    }

    // Every component in one table, to search and filter.

    private fun sheet(pages: List<Page>, stage: Pair<String, String>): String {
        val chips = Groups.joinToString("") { group ->
            "<button class=\"chip t-label\" type=\"button\" aria-pressed=\"false\" data-group=\"${slug(group)}\">$CheckIcon${esc(group)}</button>"
        }
        val rows = pages.joinToString("\n") { page ->
            val entry = page.entry
            val first = page.shots.firstOrNull { !it.shot.motion } ?: page.shots.first()
            val glass = page.api.any { s -> s.params.any { it.name == "backdrop" } }
            val words = listOf(entry.name, entry.call, entry.group, page.lead).joinToString(" ").lowercase()
            """
            |<tr data-group="${slug(entry.group)}" data-words="${esc(words)}" data-name="${esc(entry.name.lowercase())}">
            |  <td class="sheet-thumb"><span class="thumb">${pictures(first, "gallery/", alt = false, lazy = true)}</span></td>
            |  <td><a class="sheet-name t-headline" href="components/${entry.id}.html">${esc(entry.name)}${Upcoming[entry.id]?.let { "<span class=\"new t-small-label\">In $it</span>" }.orEmpty()}</a><code class="sheet-call t-caption">${esc(entry.call)}</code></td>
            |  <td class="sheet-group t-label muted">${esc(entry.group)}</td>
            |  <td class="sheet-lead t-caption">${inline(page.lead)}</td>
            |  <td class="sheet-glass t-caption">${if (glass) "Floats in glass" else "<span class=\"muted\">On the page</span>"}</td>
            |</tr>
            """.trimMargin()
        }
        val floating = pages.count { p -> p.api.any { s -> s.params.any { it.name == "backdrop" } } }
        val body = """
            |<main id="main" class="page sheet-page">
            |  <header class="section-head">
            |    <h1 class="t-large-title">Components</h1>
            |    <p class="t-body muted">All ${pages.size}, $floating of them floating in glass over your content. Search by name, call or what it does.</p>
            |  </header>
            |  <div class="sheet-tools">
            |    <label class="search">
            |      <span class="search-icon" aria-hidden="true">$SearchIcon</span>
            |      <input id="sheet-search" class="t-body" type="search" placeholder="Search components" aria-label="Search components" autocomplete="off" spellcheck="false">
            |      <kbd class="t-caption muted" aria-hidden="true">/</kbd>
            |    </label>
            |    <div class="chips" role="group" aria-label="Groups">$chips</div>
            |  </div>
            |  <p class="sheet-count t-caption muted" id="sheet-count" role="status">${pages.size} components</p>
            |  <div class="table">
            |    <table class="sheet">
            |      <thead><tr>
            |        <th class="sheet-thumb"><span class="visually-hidden">Picture</span></th>
            |        <th aria-sort="none"><button class="sort t-caption" type="button" data-sort="name">Component</button></th>
            |        <th class="sheet-group" aria-sort="none"><button class="sort t-caption" type="button" data-sort="group">Group</button></th>
            |        <th class="sheet-lead t-caption muted">What it does</th>
            |        <th class="sheet-glass t-caption muted">Material</th>
            |      </tr></thead>
            |      <tbody>
            |$rows
            |      </tbody>
            |    </table>
            |  </div>
            |  <div class="sheet-empty" id="sheet-empty" hidden>
            |    <p class="t-headline">No component matches that.</p>
            |    <p class="t-body muted">Try a shorter word, or another group.</p>
            |    <button class="button soft" type="button" id="sheet-clear">Clear the search</button>
            |  </div>
            |</main>
            |""".trimMargin()
        return shell(
            "Components · PaneUI",
            "All ${pages.size} PaneUI components in one table: search by name or what it does, and filter by group.",
            "components.html", "", "Components", stage, body = body,
        )
    }

    // A component.

    private fun component(pages: List<Page>, index: Int, stage: Pair<String, String>): String {
        val page = pages[index]
        val entry = page.entry
        val side = Groups.joinToString("") { group ->
            "<p class=\"side-group t-caption muted\">$group</p><ul>" + pages.filter { it.entry.group == group }.joinToString("") {
                val here = it.entry.id == entry.id
                "<li><a class=\"pill t-label\" href=\"${it.entry.id}.html\"${if (here) " aria-current=\"page\"" else ""}>${esc(it.entry.name)}</a></li>"
            } + "</ul>"
        }
        val shots = page.shots.joinToString("\n") { d ->
            "<figure class=\"shot\"><div class=\"stage\">${pictures(d, "../gallery/", alt = true, lazy = false)}</div>" +
                "<figcaption class=\"t-caption muted\">${esc(d.shot.caption)}</figcaption></figure>"
        }
        val signature = page.api.firstOrNull()
        val described = entry.params.toMap()
        val params = signature?.params.orEmpty().joinToString("") { p ->
            val about = described[p.name]?.let { "<span class=\"param-about t-caption muted\">${inline(it)}</span>" }.orEmpty()
            "<tr><td><code>${esc(p.name)}</code>$about</td><td><code>${esc(p.type)}</code></td>" +
                "<td>${p.default?.let { "<code>${esc(it)}</code>" } ?: "<span class=\"t-caption muted\">Required</span>"}</td></tr>"
        }
        val overloads = page.api.drop(1).joinToString("") { s ->
            val text = "${entry.call}(\n" + s.params.joinToString("") { "    ${it.name}: ${it.type}${it.default?.let { d -> " = $d" }.orEmpty()},\n" } + ")"
            "<pre class=\"code\"><code>${highlight(text)}</code></pre>"
        }
        val previous = pages.getOrNull(index - 1)
        val next = pages.getOrNull(index + 1)
        val table = if (params.isEmpty()) "" else
            "<h2 class=\"t-title\">Parameters</h2><div class=\"table\"><table class=\"params\"><thead><tr>" +
                "<th class=\"t-caption muted\">Name</th><th class=\"t-caption muted\">Type</th><th class=\"t-caption muted\">Default</th>" +
                "</tr></thead><tbody>$params</tbody></table></div>"
        val body = """
            |<div class="doc page">
            |  <aside class="side" aria-label="Components">$side</aside>
            |  <main id="main" class="content">
            |    <p class="t-caption"><a class="crumb muted" href="../components.html#${slug(entry.group)}">${entry.group}</a></p>
            |    <h1 class="t-large-title">${esc(entry.name)}</h1>
            |    <p class="call"><code>${esc(entry.call)}</code></p>
            |    ${Upcoming[entry.id]?.let { "<p class=\"upcoming t-label\">Coming in $it. The $Version release on Maven Central doesn't have it yet.</p>" }.orEmpty()}
            |    <div class="prose t-body">${page.doc.joinToString("") { "<p>${inline(it)}</p>" }}</div>
            |    <div class="shots">$shots</div>
            |    <h2 class="t-title">Usage</h2>
            |    <pre class="code"><code>${highlight(entry.code.trimIndent().trim())}</code></pre>
            |    $table
            |    ${if (overloads.isEmpty()) "" else "<h3 class=\"t-headline\">Also takes</h3>$overloads"}
            |    <nav class="pager" aria-label="Previous and next">
            |      ${previous?.let { "<a class=\"button soft\" href=\"${it.entry.id}.html\" rel=\"prev\">${esc(it.entry.name)}</a>" } ?: "<span></span>"}
            |      ${next?.let { "<a class=\"button soft\" href=\"${it.entry.id}.html\" rel=\"next\">${esc(it.entry.name)}</a>" } ?: "<span></span>"}
            |    </nav>
            |  </main>
            |</div>
            |""".trimMargin()
        return shell("${entry.name} for Compose Multiplatform · PaneUI", page.lead, "components/${entry.id}.html", "../", "Components", stage, body = body)
    }

    // Principles, from docs/principles.md.

    private fun principleList(markdown: String): String =
        Regex("""^## (\d+)\. (.+)\n\n\*([^,*]+)""", RegexOption.MULTILINE).findAll(markdown.replace("\r", "")).joinToString("") {
            val (number, name, source) = it.destructured
            "<li><span class=\"principle-number t-caption muted\">$number</span>" +
                "<a class=\"t-headline\" href=\"principles.html#${slug("$number. $name")}\">${esc(name)}</a>" +
                "<span class=\"t-caption muted\">${esc(source.trim())}</span></li>"
        }

    private fun principlesPage(markdown: String, stage: Pair<String, String>): String {
        val html = StringBuilder()
        var list = false
        fun close() { if (list) { html.append("</ul>"); list = false } }
        markdown.replace("\r", "").lines().forEach { line ->
            when {
                line.startsWith("# ") -> { close(); html.append("<h1 class=\"t-large-title\">${inline(line.drop(2))}</h1>") }
                line.startsWith("## ") -> { close(); html.append("<h2 class=\"t-title\" id=\"${slug(line.drop(3))}\">${inline(line.drop(3))}</h2>") }
                line.startsWith("- ") -> { if (!list) { html.append("<ul>"); list = true }; html.append("<li>${inline(line.drop(2))}</li>") }
                line.isBlank() -> close()
                line.startsWith("*") && line.endsWith("*") && !line.startsWith("**") -> { close(); html.append("<p class=\"source t-caption muted\">${inline(line.trim('*'))}</p>") }
                else -> { close(); html.append("<p>${inline(line)}</p>") }
            }
        }
        close()
        val body = "<main id=\"main\" class=\"page article\"><div class=\"prose t-body\">$html</div></main>"
        return shell("Principles · PaneUI", "The ten design principles behind PaneUI, and how the code keeps each one.", "principles.html", "", "Principles", stage, body = body)
    }

    // Pictures.

    /** Both themes' pictures; the CSS shows the one that matches. On a card the name says it all. */
    private fun pictures(d: Drawn, folder: String, alt: Boolean, lazy: Boolean): String {
        val text = if (alt) esc(d.shot.caption) else ""
        val loading = if (lazy) " loading=\"lazy\"" else ""
        fun img(theme: String, p: Picture) =
            "<img class=\"$theme\" src=\"$folder${p.file}\" width=\"${p.widthDp}\" height=\"${p.heightDp}\" " +
                "alt=\"${if (alt && theme == "dark") "$text, dark theme" else text}\"$loading decoding=\"async\">"
        return img("light", d.light) + img("dark", d.dark)
    }

    // Text.

    private fun esc(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** KDoc and Markdown inline marks: `code`, [references], links, **bold** and *emphasis*. */
    private fun inline(text: String): String = esc(text)
        .replace(Regex("`([^`]+)`"), "<code>$1</code>")
        .replace(Regex("""\[([^\]]+)]\(([^)]+)\)"""), "<a href=\"$2\">$1</a>")
        .replace(Regex("""\[([A-Za-z0-9_.]+)]"""), "<code>$1</code>")
        .replace(Regex("""\*\*([^*]+)\*\*"""), "<strong>$1</strong>")
        .replace(Regex("""(?<![*\w])\*([^*\s][^*]*)\*"""), "<em>$1</em>")

    private fun slug(text: String) = text.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

    /** A Compose colour's packed value as #RRGGBB. */
    private fun hex(value: ULong): String = String.format("#%06X", (value shr 32).toLong() and 0xFFFFFF)

    /** Strings, comments and keywords get a class each; everything else stays plain. */
    private fun highlight(code: String): String {
        val token = Regex("(//[^\n]*)|(\"(?:[^\"\\\\]|\\\\.)*\")|\\b(val|var|fun|if|else|true|false|null|by|when|return)\\b")
        val out = StringBuilder()
        var at = 0
        for (m in token.findAll(code)) {
            out.append(esc(code.substring(at, m.range.first)))
            val kind = when {
                m.groups[1] != null -> "c"
                m.groups[2] != null -> "s"
                else -> "k"
            }
            out.append("<span class=\"$kind\">${esc(m.value)}</span>")
            at = m.range.last + 1
        }
        out.append(esc(code.substring(at)))
        return out.toString()
    }

    /** A magnifier, for the search field. */
    private const val SearchIcon =
        "<svg width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\">" +
            "<path d=\"M11 18a7 7 0 1 0 0-14a7 7 0 0 0 0 14z M20 20l-4-4\"/></svg>"

    /** The tick a chosen chip draws in, as PaneChip does. */
    private const val CheckIcon =
        "<svg class=\"chip-check\" width=\"16\" height=\"16\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.5\" " +
            "stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\"><path pathLength=\"1\" d=\"M5 12.5l4.5 4.5L19 7.5\"/></svg>"

    /** A circle, half filled: light or dark. */
    private const val ThemeIcon =
        "<svg width=\"18\" height=\"18\" viewBox=\"0 0 18 18\" aria-hidden=\"true\"><circle cx=\"9\" cy=\"9\" r=\"7.25\" fill=\"none\" " +
            "stroke=\"currentColor\" stroke-width=\"1.5\"/><path d=\"M9 1.75a7.25 7.25 0 0 1 0 14.5z\" fill=\"currentColor\"/></svg>"
}
