# GdxStudio

IDE para libGDX sobre IntelliJ IDEA: editor visual de Scene2D.UI, vista previa
en proceso aparte, recarga en caliente y empaquetado, sin reimplementar editor,
depurador ni Git.

- Diseño y especificaciones (fuente de verdad): [`docs/DESIGN.md`](docs/DESIGN.md)
- **Guía de usuario completa**: [`docs/USER_GUIDE.md`](docs/USER_GUIDE.md)
- Plan de ejecución por fases: [`PLAN.md`](PLAN.md)
- Decisiones y entorno: [`DECISIONS.md`](DECISIONS.md)
- Versiones fijadas: [`gradle/libs.versions.toml`](gradle/libs.versions.toml)

Estado: fases 0–2 compiladas y validadas bajo Xvfb (canal renderer,
runtime con 11 tests, editor `.ui.json` con 8 tests de plugin); pendiente
de validación en Fedora 45 e IDEA real.

## Desarrollo

```bash
export JAVA_HOME=~/.hermes/tools/jdk25   # Temurin 25 (sin JDK de sistema)
export ANDROID_HOME=~/Android/Sdk
./gradlew build
```

Entorno del agente: Ubuntu Server sin escritorio (pruebas gráficas con
`xvfb-run`); validación en Fedora 45 y dispositivo Android por el usuario.
