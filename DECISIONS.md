# Decisiones — GdxStudio

Fuente de verdad: `docs/DESIGN.md`. Este archivo registra entorno y decisiones
tomadas antes de la fase 0 (requisito §9/§10 del diseño).

## Entorno del agente (verificado 2026-12-27)

- Ubuntu 26.04.1 LTS (Resolute Raccoon), x86_64, kernel 7.0.0-56-generic.
- RAM: 29 GiB. Disco libre en `/`: 391 G.
- JDK: Temurin 25.0.5.1 LTS en `~/.hermes/tools/jdk25` (no hay JDK de sistema;
  exportar `JAVA_HOME` antes de `./gradlew`).
- Git 2.53.0. Android SDK en `~/Android/Sdk` (platform-tools, build-tools,
  cmdline-tools, plataformas). `ANDROID_HOME` no exportado por defecto.
- Red saliente OK, pero el DNS del sistema está roto por Tailscale: el
  MagicDNS (100.100.100.100) devuelve `SERVFAIL` para nombres públicos y
  `/etc/resolv.conf` lo pone primero. Verificado 2026-12-27: `dig @1.1.1.1`
  y `dig @127.0.0.1` (systemd-resolved, con 1.1.1.1 en enp2s0) sí resuelven.
  Fix global (requiere sudo del usuario): `sudo tailscale set --accept-dns=false`.
  Workaround sin sudo, verificado: `scripts/resolve-hosts.sh` genera un
  hosts-file vía `dig @1.1.1.1` para `-Djdk.net.hosts.file` de Gradle, y
  `curl --resolve host:443:<ip>` para peticiones sueltas. `web_search` no se
  arregla con esto (resuelve desde su propio backend).
  Las pruebas gráficas aún no tienen Xvfb instalado; no validan Wayland/GPU.
- Gradle 9.9.2 y libGDX 1.14.2 ya están en la caché local de Gradle.

## Decisiones

- **D-01 · Versiones verificables offline fijadas ya** en
  `gradle/libs.versions.toml`: gdx 1.14.2, Gradle 9.9.2, Java 25 (confirmados
  en caché/`java -version`).
- **D-02 · IntelliJ Platform Gradle Plugin 2.x e IDEA 2026.3 sin fijar aún**:
  no están en caché ni hay red para consultar el build exacto (p. ej. `263.x`).
  shortcut: se deja como placeholder comentado en `libs.versions.toml`; fijar
  al primer build en línea y anotar aquí el build usado. No inventar APIs ni
  números de build.
- **D-03 · Nombre del directorio**: el proyecto vive en `GdxSutdio`
  (typo del usuario al crear la carpeta). No se renombra: el nombre del
  artefacto/plugin es `GdxStudio`. Revisar si se quiere renombrar la carpeta.
- **D-04 · Documento de diseño copiado** a `docs/DESIGN.md` como fuente de
  verdad versionada; el adjunto original queda fuera del repo.
- **D-05 · Sin scaffold de módulos todavía**: la fase 0 (prueba técnica,
  eliminatoria) se ejecuta tras aprobación del plan; crear `runtime/plugin/
  renderer/export/sample` sin validar primero el canal renderer↔IDE sería
  construir sobre una hipótesis.
