package io.github.frantica.paneui.catalog.gallery

import java.io.File

/** What was drawn for one shot: its light and dark pictures. */
internal class Drawn(val shot: Shot, val light: Picture, val dark: Picture)

/**
 * Writes the website's pages: index.html and components/<id>.html. The style sheet and script are
 * kept by hand in docs/ (site.css, site.js); these pages only link them.
 */
internal object Site {
    private const val Repo = "https://github.com/Frantica/PaneUI"
    private const val Version = "0.1.0"

    fun write(dir: File, pages: List<Pair<Entry, List<Drawn>>>, stage: Pair<String, String>) {
        File(dir, "components").mkdirs()
        File(dir, "index.html").writeText(index(pages, stage))
        pages.forEachIndexed { i, (entry, drawn) ->
            val before = pages.getOrNull(i - 1)?.first
            val after = pages.getOrNull(i + 1)?.first
            File(dir, "components/${entry.id}.html").writeText(page(entry, drawn, before, after, pages.map { it.first }, stage))
        }
    }

    private fun index(pages: List<Pair<Entry, List<Drawn>>>, stage: Pair<String, String>) = shell(
        title = "PaneUI components",
        root = "",
        stage = stage,
        nav = pages.map { it.first },
        current = null,
        description = "Every PaneUI component for Compose Multiplatform, with its variants, states and the Kotlin that makes it.",
    ) {
        append(
            """
            <section class="hero">
              <h1>Components</h1>
              <p class="lead">PaneUI is a Compose Multiplatform UI library for Android and iOS, with two materials over one API: Matte and Glass. Every component handles pressed, focused and disabled states, large text, right-to-left layouts, screen readers and a keyboard, with touch targets of at least 48 dp.</p>
              <pre class="code install"><code>${highlight("implementation(\"io.github.frantica.paneui:paneui:$Version\")")}</code></pre>
              <p class="note">The pictures are drawn by the library itself, from the gallery tests in the demo app. They use the Indigo accent and the Frost glass tier: the Lens tier needs a GPU shader that the JVM renderer can't compile, so phones draw these surfaces with more refraction than shown.</p>
            </section>
            """.trimIndent(),
        )
        for (group in Groups) {
            val inGroup = pages.filter { it.first.group == group }
            if (inGroup.isEmpty()) continue
            append("\n<section class=\"group\" id=\"${slug(group)}\">\n<h2>${esc(group)}</h2>\n<ul class=\"cards\">\n")
            for ((entry, drawn) in inGroup) {
                val first = drawn.first()
                append(
                    """
                    <li><a class="card" href="components/${entry.id}.html">
                      <span class="thumb">${pictures(first, "gallery/", card = true)}</span>
                      <span class="card-name">${esc(entry.name)}</span>
                      <span class="card-text">${esc(entry.summary.substringBefore(". ") + if (entry.summary.contains(". ")) "." else "")}</span>
                    </a></li>
                    """.trimIndent(),
                )
                append('\n')
            }
            append("</ul>\n</section>\n")
        }
    }

    private fun page(entry: Entry, drawn: List<Drawn>, before: Entry?, after: Entry?, all: List<Entry>, stage: Pair<String, String>) = shell(
        title = "${entry.name} · PaneUI",
        root = "../",
        stage = stage,
        nav = all,
        current = entry,
        description = entry.summary,
    ) {
        append(
            """
            <p class="eyebrow"><a href="../index.html#${slug(entry.group)}">${esc(entry.group)}</a></p>
            <h1>${esc(entry.name)}</h1>
            <p class="call"><code>${esc(entry.call)}</code></p>
            <p class="lead">${esc(entry.summary)}</p>
            <section class="shots">
            """.trimIndent(),
        )
        append('\n')
        for (d in drawn) {
            append(
                """
                <figure class="shot${if (d.light.widthDp > 300) " wide" else ""}">
                  <div class="stage">${pictures(d, "../gallery/", card = false)}</div>
                  <figcaption>${esc(d.shot.caption)}${if (d.shot.motion) " <span class=\"tag\">Motion</span>" else ""}</figcaption>
                </figure>
                """.trimIndent(),
            )
            append('\n')
        }
        append("</section>\n")
        append("<section><h2>Usage</h2>\n<pre class=\"code\"><code>${highlight(entry.code.trimIndent())}</code></pre></section>\n")
        append("<section><h2>Main parameters</h2>\n<table class=\"params\"><tbody>\n")
        for ((name, text) in entry.params) {
            append("<tr><th scope=\"row\"><code>${esc(name)}</code></th><td>${esc(text)}</td></tr>\n")
        }
        append("</tbody></table></section>\n<nav class=\"pager\" aria-label=\"More components\">")
        append(before?.let { "<a class=\"prev\" href=\"${it.id}.html\"><span>Previous</span>${esc(it.name)}</a>" } ?: "<span></span>")
        append(after?.let { "<a class=\"next\" href=\"${it.id}.html\"><span>Next</span>${esc(it.name)}</a>" } ?: "<span></span>")
        append("</nav>\n")
    }

    /** Both themes' pictures; CSS shows the one that matches. On a card the name says it all, so no alt text. */
    private fun pictures(d: Drawn, folder: String, card: Boolean): String {
        val alt = if (card) "" else esc(d.shot.caption)
        val darkAlt = if (card) "" else "$alt, dark theme"
        val loading = if (card) " loading=\"lazy\"" else ""
        return "<img class=\"light\" src=\"$folder${d.light.file}\" width=\"${d.light.widthDp}\" height=\"${d.light.heightDp}\" alt=\"$alt\"$loading>" +
            "<img class=\"dark\" src=\"$folder${d.dark.file}\" width=\"${d.dark.widthDp}\" height=\"${d.dark.heightDp}\" alt=\"$darkAlt\"$loading>"
    }

    private fun shell(
        title: String,
        root: String,
        stage: Pair<String, String>,
        nav: List<Entry>,
        current: Entry?,
        description: String,
        body: StringBuilder.() -> Unit,
    ): String = buildString {
        append(
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>${esc(title)}</title>
            <meta name="description" content="${esc(description)}">
            <link rel="stylesheet" href="${root}site.css">
            <style>:root { --stage-light: ${stage.first}; --stage-dark: ${stage.second}; }</style>
            <script src="${root}site.js"></script>
            </head>
            <body>
            <a class="skip" href="#main">Skip to content</a>
            <header class="top">
              <a class="brand" href="${root}index.html">PaneUI</a>
              <nav class="links" aria-label="Site">
                <a href="${root}index.html">Components</a>
                <a href="$Repo/blob/main/docs/principles.md">Principles</a>
                <a href="$Repo">GitHub</a>
              </nav>
              <button class="theme" type="button" aria-label="Switch between light and dark">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3a9 9 0 1 0 0 18z" /><circle cx="12" cy="12" r="9" /></svg>
              </button>
            </header>
            <div class="layout">
            <nav class="side" aria-label="Components">
            """.trimIndent(),
        )
        append('\n')
        for (group in Groups) {
            val inGroup = nav.filter { it.group == group }
            if (inGroup.isEmpty()) continue
            append("<p class=\"side-group\">${esc(group)}</p>\n<ul>\n")
            for (e in inGroup) {
                val here = if (e === current) " aria-current=\"page\"" else ""
                append("<li><a href=\"${root}components/${e.id}.html\"$here>${esc(e.name)}</a></li>\n")
            }
            append("</ul>\n")
        }
        append("</nav>\n<main id=\"main\">\n")
        body()
        append("\n</main>\n</div>\n<footer class=\"foot\">PaneUI $Version · Apache 2.0 · <a href=\"$Repo\">Source on GitHub</a></footer>\n</body>\n</html>\n")
    }

    private fun slug(text: String) = text.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

    private fun esc(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** Strings, comments and a few keywords get a class each; everything else stays plain. */
    private fun highlight(code: String): String {
        val token = Regex("(//[^\n]*)|(\"(?:[^\"\\\\]|\\\\.)*\")|\\b(val|var|fun|if|else|true|false|null|by)\\b")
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
}
