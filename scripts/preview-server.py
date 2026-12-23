#!/usr/bin/env python3
"""Static preview server for the Lyndex UI.

Serves `preview/` with the MIME types needed for ES modules and no caching, so
the compiled Lyn output is always fresh.

    python3 scripts/preview-server.py [port]
"""

import http.server
import os
import sys

PORT = int(sys.argv[1] or os.environ.get("PORT", "12000"))
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DIRECTORY = os.environ.get("PREVIEW_DIR", os.path.join(ROOT, "preview"))
CROSS_ORIGIN = os.environ.get("PREVIEW_COOP") == "1"


class Handler(http.server.SimpleHTTPRequestHandler):
    extensions_map = {
        **http.server.SimpleHTTPRequestHandler.extensions_map,
        ".mjs": "text/javascript",
        ".js": "text/javascript",
        ".css": "text/css",
        ".svg": "image/svg+xml",
        ".json": "application/json",
        ".html": "text/html",
        ".apk": "application/vnd.android.package-archive",
        ".wasm": "application/wasm",
    }

    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=DIRECTORY, **kwargs)

    def end_headers(self):
        self.send_header("Cache-Control", "no-store, max-age=0")
        self.send_header("X-Content-Type-Options", "nosniff")
        if CROSS_ORIGIN:
            self.send_header("Cross-Origin-Opener-Policy", "same-origin")
            self.send_header("Cross-Origin-Embedder-Policy", "require-corp")
        super().end_headers()

    def log_message(self, fmt, *args):
        sys.stderr.write("%s - %s\n" % (self.address_string(), fmt % args))


def main():
    os.chdir(DIRECTORY)
    with http.server.ThreadingHTTPServer(("0.0.0.0", PORT), Handler) as server:
        print(f"Lyndex preview on http://0.0.0.0:{PORT} (serving {DIRECTORY})")
        server.serve_forever()


if __name__ == "__main__":
    main()
