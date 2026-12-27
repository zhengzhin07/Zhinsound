#!/usr/bin/env python3
"""Serve the app's original demo audio to the provider integration test."""

import argparse
import json
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import re
import ssl
from urllib.parse import parse_qs, urlsplit


PORT = 18443
USER = "Fixture"
PASSWORD = "demo"
TOKEN = "zhinsound-local-test-session"
ITEM_ID = "b" * 32
ARTIST_ID = "c" * 32
ITEM = {
    "Id": ITEM_ID,
    "Name": "Zhin Fixture Audio",
    "Type": "Audio",
    "Artists": ["Zhinsound"],
    "ArtistItems": [{"Name": "Zhinsound", "Id": ARTIST_ID}],
    "RunTimeTicks": 180_240_000,
    "MediaSources": [{
        "Id": ITEM_ID,
        "Container": "mp3",
        "Bitrate": 192_000,
        "MediaStreams": [{"Type": "Audio", "Codec": "mp3", "BitRate": 192_000}],
    }],
}


class JellyfinFixture(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    media: bytes

    def send_payload(self, status, body=b"", kind="application/json", headers=None):
        self.send_response(status)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Content-Type", kind)
        for name, value in (headers or {}).items():
            self.send_header(name, value)
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(body)

    def json_response(self, value, status=HTTPStatus.OK):
        self.send_payload(status, json.dumps(value).encode("utf-8"))

    def has_session(self):
        return f'Token="{TOKEN}"' in self.headers.get("Authorization", "")

    def do_POST(self):
        if self.path == "/Users/AuthenticateByName":
            size = int(self.headers.get("Content-Length", "0"))
            credentials = json.loads(self.rfile.read(size) or "{}")
            if credentials.get("Username") != USER or credentials.get("Pw") != PASSWORD:
                self.json_response({"Error": "Invalid login"}, HTTPStatus.UNAUTHORIZED)
                return
            self.json_response({
                "AccessToken": TOKEN,
                "User": {"Id": "a" * 32, "Name": USER},
            })
        elif self.path == "/Sessions/Logout" and self.has_session():
            self.send_payload(HTTPStatus.NO_CONTENT)
        else:
            self.send_payload(HTTPStatus.NOT_FOUND)

    def do_HEAD(self):
        self.do_GET()

    def do_GET(self):
        request = urlsplit(self.path)
        parameters = parse_qs(request.query)
        if request.path == "/health":
            self.json_response({"Ready": True})
        elif request.path in (f"/Audio/{ITEM_ID}/stream", f"/Audio/{ITEM_ID}/stream.mp3"):
            if parameters.get("ApiKey") == [TOKEN]:
                self.serve_media()
            else:
                self.send_payload(HTTPStatus.UNAUTHORIZED)
        elif not self.has_session():
            self.send_payload(HTTPStatus.UNAUTHORIZED)
        elif request.path in ("/Items", "/Artists", "/Artists/AlbumArtists"):
            self.serve_items(request.path, parameters)
        else:
            self.send_payload(HTTPStatus.NOT_FOUND)

    def serve_items(self, path, parameters):
        hits = []
        if path == "/Items":
            if ITEM_ID in parameters.get("ids", []):
                hits = [ITEM]
            elif parameters.get("includeItemTypes") == ["Audio"]:
                needle = parameters.get("searchTerm", [""])[0].lower()
                if needle in ITEM["Name"].lower():
                    hits = [ITEM]
        self.json_response({"Items": hits, "TotalRecordCount": len(hits)})

    def serve_media(self):
        length = len(self.media)
        headers = {"Accept-Ranges": "bytes"}
        requested = self.headers.get("Range")
        if not requested:
            self.send_payload(HTTPStatus.OK, self.media, "audio/mpeg", headers)
            return
        match = re.fullmatch(r"bytes=(\d*)-(\d*)", requested)
        if match is None or not any(match.groups()):
            self.send_payload(HTTPStatus.REQUESTED_RANGE_NOT_SATISFIABLE,
                              headers={"Content-Range": f"bytes */{length}"})
            return
        start, end = match.groups()
        if start:
            first = int(start)
            last = min(int(end), length - 1) if end else length - 1
        else:
            first = max(0, length - int(end))
            last = length - 1
        if first > last:
            self.send_payload(HTTPStatus.REQUESTED_RANGE_NOT_SATISFIABLE,
                              headers={"Content-Range": f"bytes */{length}"})
            return
        headers["Content-Range"] = f"bytes {first}-{last}/{length}"
        self.send_payload(HTTPStatus.PARTIAL_CONTENT, self.media[first:last + 1], "audio/mpeg", headers)

    def log_request(self, code="-", size="-"):
        print(f"{self.command} {urlsplit(self.path).path} {code}", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("certificate", type=Path)
    parser.add_argument("key", type=Path)
    parser.add_argument("audio", type=Path)
    arguments = parser.parse_args()
    JellyfinFixture.media = arguments.audio.read_bytes()
    context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    context.load_cert_chain(arguments.certificate, arguments.key)
    with ThreadingHTTPServer(("127.0.0.1", PORT), JellyfinFixture) as server:
        server.socket = context.wrap_socket(server.socket, server_side=True)
        server.serve_forever()


if __name__ == "__main__":
    main()
