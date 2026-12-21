package org.aetherfeed.app.remote

/** Minimal loopback control page served at GET /. */
internal val REMOTE_CONTROL_HTML: String = """
            <!doctype html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>AetherFeed Remote</title>
            <style>
            body{font-family:sans-serif;background:#111;color:#eee;margin:0;padding:1.5rem}
            h1{font-size:1.2rem}
            h2{font-size:.85rem;color:#999;margin:1.2rem 0 .4rem;text-transform:uppercase}
            button{display:inline-block;margin:.2rem;padding:.7rem 1.1rem;font-size:1rem;
            background:#222;color:#eee;border:1px solid #444;border-radius:8px;cursor:pointer}
            button:active{background:#333}
            pre{background:#1a1a1a;padding:.8rem;border-radius:8px;font-size:.8rem}
            </style>
            </head>
            <body>
            <h1>AetherFeed Remote Control</h1>
            <h2>Navigate</h2>
            <div>
            <button onclick="post('/nav?target=news')">News</button>
            <button onclick="post('/nav?target=podcasts')">Podcasts</button>
            <button onclick="post('/nav?target=booru')">Booru</button>
            <button onclick="post('/nav?target=settings')">Settings</button>
            <button onclick="post('/nav?target=about')">About</button>
            </div>
            <h2>Actions</h2>
            <div>
            <button onclick="post('/action?cmd=play_pause')">Play/Pause</button>
            <button onclick="post('/action?cmd=next')">Next</button>
            <button onclick="post('/action?cmd=prev')">Prev</button>
            <button onclick="post('/action?cmd=reload')">Reload</button>
            <button onclick="post('/action?cmd=back')">Back</button>
            </div>
            <h2>Status</h2>
            <button onclick="refresh()">Refresh</button>
            <pre id="out">-</pre>
            <script>
            function post(url){
            fetch(url,{method:'POST'}).then(function(r){return r.json()})
            .then(function(j){document.getElementById('out').textContent=JSON.stringify(j)})
            .catch(function(e){document.getElementById('out').textContent=e});
            }
            function refresh(){
            fetch('/state').then(function(r){return r.json()})
            .then(function(j){document.getElementById('out').textContent=JSON.stringify(j)});
            }
            </script>
            </body>
            </html>
        """.trimIndent()
