#!/usr/bin/env python3
"""Serves the Google Cast TV page from this computer for testing, or writes it out for the website.

The page is the phone's own display page with Google's receiver library and cast.js added, put
together here on each request so there is no second copy to keep in step.

Usage: python3 cast-receiver/serve.py [port]
       python3 cast-receiver/serve.py --export <folder>
"""

import socket
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

HERE = Path(__file__).resolve().parent
PAGE = HERE.parent / "live-output/src/commonMain/composeResources/files/present"
LIBRARY = "https://www.gstatic.com/cast/sdk/libs/caf_receiver/v3/cast_receiver_framework.js"
APP_SCRIPT = '<script src="/app.js"></script>'
TITLE = "<title>ChurchPresenter</title>"

# Only these are served: this listens to the whole network.
FILES = {
    "/app.js": (PAGE / "app.js", "text/javascript"),
    "/style.css": (PAGE / "style.css", "text/css"),
    "/cast.js": (HERE / "cast.js", "text/javascript"),
}


def page() -> bytes:
    html = (PAGE / "index.html").read_text(encoding="utf-8")
    if html.count(APP_SCRIPT) != 1:
        raise RuntimeError("index.html no longer loads app.js the way this script expects")
    added = f'<script src="{LIBRARY}"></script>\n  <script src="/cast.js"></script>\n  '
    return html.replace(APP_SCRIPT, added + APP_SCRIPT).encode("utf-8")


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        path = self.path.split("?")[0]
        if path == "/":
            body, kind = page(), "text/html"
        elif path in FILES:
            file, kind = FILES[path]
            body = file.read_bytes()
        else:
            self.send_error(404)
            return
        self.send_response(200)
        self.send_header("Content-Type", f"{kind}; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)


def export(folder: Path) -> None:
    """The same page in a folder of its own, so its files are named beside it and not at the site's root."""
    html = page().decode("utf-8")
    if html.count(TITLE) != 1:
        raise RuntimeError("index.html no longer has the title this script expects")
    html = html.replace(TITLE, TITLE + '\n  <meta name="robots" content="noindex">')
    for path, (file, _) in FILES.items():
        html = html.replace(f'"{path}"', f'"{path[1:]}"')
        folder.mkdir(parents=True, exist_ok=True)
        (folder / path[1:]).write_bytes(file.read_bytes())
    (folder / "index.html").write_text(html, encoding="utf-8")


def lan_address() -> str:
    # Sends nothing: it only asks which of this computer's addresses would be used.
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as probe:
        probe.connect(("192.0.2.1", 9))
        return probe.getsockname()[0]


if __name__ == "__main__":
    if len(sys.argv) == 3 and sys.argv[1] == "--export":
        export(Path(sys.argv[2]))
        sys.exit()
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8770
    print(f"TV page: http://{lan_address()}:{port}/  (Ctrl+C stops it)", flush=True)
    try:
        ThreadingHTTPServer(("", port), Handler).serve_forever()
    except KeyboardInterrupt:
        pass
