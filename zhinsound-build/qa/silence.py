# SPDX-License-Identifier: AGPL-3.0-or-later
"""Local-only delayed WAV for the iOS simulator. No access to other files."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from io import BytesIO
from pathlib import Path
import sys
import time
import wave

with BytesIO() as buf:
    with wave.open(buf, "wb") as sound:
        sound.setparams((1, 2, 16000, 0, "NONE", "NONE"))
        sound.writeframes(bytes(60 * 32000))
    body = buf.getvalue()


class Audio(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path != "/stream/silence.wav":
            self.send_error(404)
            return
        time.sleep(.15)
        self.send_response(200)
        self.send_header("Content-Type", "audio/wav")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        print("served", flush=True)
        try:
            self.wfile.write(body)
        except (ConnectionResetError, BrokenPipeError):
            pass


with ThreadingHTTPServer(("127.0.0.1", 0), Audio) as server:
    (Path(sys.argv[1]) / "zhin-test-port.txt").write_text(str(server.server_port))
    server.serve_forever()
