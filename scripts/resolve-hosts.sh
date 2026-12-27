#!/usr/bin/env bash
# Workaround temporal (sin sudo): el MagicDNS de Tailscale devuelve SERVFAIL
# para nombres públicos, así que /etc/resolv.conf no resuelve. Genera un
# hosts-file para Java (-Djdk.net.hosts.file) consultando 1.1.1.1 con dig.
# Quitar cuando se ejecute: sudo tailscale set --accept-dns=false
# (entonces systemd-resolved, con 1.1.1.1 en enp2s0, resuelve por sí solo).
set -euo pipefail
OUT="${1:-/tmp/gdxstudio-hosts}"
: > "$OUT"
for host in repo1.maven.org repo.maven.apache.org plugins.gradle.org \
            services.gradle.org downloads.gradle.org cache-redirector.jetbrains.com \
            plugins.jetbrains.com packages.jetbrains.team www.jetbrains.com; do
  ip=$(dig +short @1.1.1.1 "$host" A | grep -E '^[0-9]+\.' | head -1 || true)
  [ -n "$ip" ] && printf '%s %s\n' "$ip" "$host" >> "$OUT"
done
cat "$OUT"
