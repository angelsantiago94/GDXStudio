# GdxStudio

IDE para libGDX sobre IntelliJ IDEA: editor visual de Scene2D.UI, vista previa
en proceso aparte, recarga en caliente y empaquetado, sin reimplementar editor,
depurador ni Git.

- Diseño y especificaciones (fuente de verdad): [`docs/DESIGN.md`](docs/DESIGN.md)
- Plan de ejecución por fases: [`PLAN.md`](PLAN.md)
- Decisiones y entorno: [`DECISIONS.md`](DECISIONS.md)
- Versiones fijadas: [`gradle/libs.versions.toml`](gradle/libs.versions.toml)

Estado: fase 0 (prueba técnica) compilada y con smoke test bajo Xvfb;
pendiente de validación en Fedora 45 (clic con zoom y escalado fraccional).

## Desarrollo

```bash
export JAVA_HOME=~/.hermes/tools/jdk25   # Temurin 25 (sin JDK de sistema)
export ANDROID_HOME=~/Android/Sdk
./gradlew build
```

Entorno del agente: Ubuntu Server sin escritorio (pruebas gráficas con
`xvfb-run`); validación en Fedora 45 y dispositivo Android por el usuario.
