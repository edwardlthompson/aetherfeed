package org.aetherfeed.desktop.remote

/** Tiny embedded HTML control page served at GET /. Loops back to this server. */
internal fun controlPageHtml(port: Int): String {
    val base = "http://127.0.0.1:$port"
    fun navBtn(label: String, target: String) =
        "<button onclick=\"post('/nav?target=$target')\">$label</button>"
    fun actionBtn(label: String, cmd: String) =
        "<button class=\"alt\" onclick=\"post('/action?cmd=$cmd')\">$label</button>"
    return """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width, initial-scale=1">
          <title>AetherFeed Remote</title>
          <style>
            body { font-family: system-ui, sans-serif; background: #101418; color: #e7ecf1;
                   margin: 0; padding: 1.2rem; }
            h1 { font-size: 1.2rem; margin: 0 0 .2rem; }
            p.hint { color: #93a1af; margin: 0 0 1rem; font-size: .9rem; }
            button { display: block; width: 100%; margin: .4rem 0; padding: .9rem;
                     font-size: 1.05rem; border: 0; border-radius: 10px;
                     background: #2f81f7; color: #fff; }
            button.alt { background: #2b3340; }
            button:active { opacity: .8; }
            #state { margin-top: 1rem; padding: .7rem; background: #1a2029;
                     border-radius: 8px; font-family: ui-monospace, monospace;
                     font-size: .85rem; white-space: pre-wrap; }
          </style>
        </head>
        <body>
          <h1>AetherFeed Remote</h1>
          <p class="hint">Loopback control panel (127.0.0.1 only).</p>
          ${navBtn("News", "news")}
          ${navBtn("Podcasts", "podcasts")}
          ${navBtn("Booru", "booru")}
          ${navBtn("Settings", "settings")}
          ${navBtn("About", "about")}
          ${actionBtn("Play / Pause", "play_pause")}
          ${actionBtn("Next", "next")}
          ${actionBtn("Prev", "prev")}
          ${actionBtn("Back", "back")}
          ${actionBtn("Reload", "reload")}
          ${actionBtn("Save", "save")}
          ${actionBtn("Add feed", "add_feed")}
          ${actionBtn("Quit app", "quit")}
          <div id="state">loading…</div>
          <h2>API endpoints</h2>
          <p class="hint"><code>POST /add-feed</code> or <code>POST /action?cmd=add_feed</code> – open Add-feed dialog<br><code>POST /import?url=…</code> – add feed<br><code>GET /feeds</code> – list sample feeds<br><code>GET /health</code> – server status</p>
          <script>
            const BASE = '$base';
            async function refresh() {
              try {
                const r = await fetch(BASE + '/state');
                document.getElementById('state').textContent = await r.text();
              } catch (e) {
                document.getElementById('state').textContent = 'unreachable: ' + e;
              }
            }
            async function post(path) {
              await fetch(BASE + path, { method: 'POST' });
              setTimeout(refresh, 150);
            }
            refresh();
            setInterval(refresh, 5000);
          </script>
        </body>
        </html>
    """.trimIndent()
}