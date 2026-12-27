#!/usr/bin/env bash
set -euo pipefail

fixture="$(cd "$1" && pwd)"
scripts="$(cd "$(dirname "$0")" && pwd)"
umask 077

cat > "$fixture/root.cnf" <<'CONFIG'
[req]
prompt = no
distinguished_name = subject
x509_extensions = certificate
[subject]
CN = Zhinsound Simulator Test CA
[certificate]
basicConstraints = critical,CA:TRUE
keyUsage = critical,keyCertSign,cRLSign
subjectKeyIdentifier = hash
CONFIG
cat > "$fixture/server.cnf" <<'CONFIG'
basicConstraints = critical,CA:FALSE
keyUsage = critical,digitalSignature,keyEncipherment
extendedKeyUsage = serverAuth
subjectAltName = IP:127.0.0.1,DNS:localhost
CONFIG
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -sha256 \
    -config "$fixture/root.cnf" -keyout "$fixture/root.key" -out "$fixture/root.pem" \
    > "$fixture/tls.log" 2>&1
openssl req -newkey rsa:2048 -nodes -subj '/CN=localhost' \
    -keyout "$fixture/server.key" -out "$fixture/server.csr" >> "$fixture/tls.log" 2>&1
openssl x509 -req -days 1 -sha256 -set_serial 1 -in "$fixture/server.csr" \
    -CA "$fixture/root.pem" -CAkey "$fixture/root.key" -extfile "$fixture/server.cnf" \
    -out "$fixture/server.pem" >> "$fixture/tls.log" 2>&1
openssl x509 -in "$fixture/root.pem" -outform DER -out "$fixture/root.cer"

python3 -u "$scripts/jellyfin_fixture.py" "$fixture/server.pem" "$fixture/server.key" \
    "$scripts/../App/Media/neon-rain.mp3" > "$fixture/requests.log" 2>&1 &
pid=$!
printf '%s\n' "$pid" > "$fixture/pid"

for attempt in {1..40}; do
    if curl --silent --fail --noproxy '*' --connect-timeout 1 --max-time 3 \
        --cacert "$fixture/root.pem" https://127.0.0.1:18443/health >/dev/null; then
        exit 0
    fi
    if ! kill -0 "$pid" 2>/dev/null; then break; fi
    sleep 1
done
printf 'Jellyfin test server did not become ready.\n' >&2
cat "$fixture/requests.log" >&2
exit 1
