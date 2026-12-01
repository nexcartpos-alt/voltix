<p align="center"><img src="branding/logo.svg" width="96" alt="Voltix logo"></p>
<h1 align="center">Voltix</h1>
<p align="center"><b>The open electronic engineering workbench.</b><br>Design circuits. Simulate behavior. Understand electronics.</p>
<p align="center">
  <a href="https://github.com/YOUR_USERNAME/voltix/releases/latest"><b>Download for Windows</b></a> ·
  <a href="https://YOUR_USERNAME.github.io/voltix/">Website</a> ·
  <a href="LICENSE">MIT License</a>
</p>

Voltix is a free desktop app for drawing circuits and watching them behave. It runs a real numerical
simulation (modified nodal analysis) and never shows placeholder numbers.

## Features
- **Schematic editor:** drag parts from a searchable library of 56 components, drag from pin to pin to wire, rotate, undo/redo.
- **Real simulation:** DC operating point and transient analysis (backward Euler), diodes via Newton-Raphson.
- **Waveform viewer:** pick traces, hover for exact values, export CSV. Oscilloscope channels show up automatically.
- **Meters:** voltmeter, ammeter and multimeter readouts appear on the canvas after a run.
- **Honest diagnostics:** missing ground, floating parts and conflicting sources are reported in plain language.
- **Validated:** RC and RL responses are tested against their analytic solutions.

Parts marked "no model" (transistors, op-amps, logic gates, switches...) can be drawn but are ignored by the simulator for now.

## Install
Download the installer (`Voltix-x.y.z.exe`) or the portable zip from the [latest release](https://github.com/YOUR_USERNAME/voltix/releases/latest).
No Java installation needed; the runtime is bundled.

## Run from source
Requires JDK 21+ and Maven.

```bash
mvn test
mvn exec:java -Dexec.mainClass=com.voltix.VoltixApp
```

## Using it
| Action | How |
|---|---|
| Place a part | Drag it from the palette (or click it, then click the canvas) |
| Wire | Drag from one pin to another |
| Pan / zoom | Drag empty space · wheel scrolls · Ctrl+wheel zooms · `F` fits |
| Rotate / delete | `R` / `Del` |
| Undo / redo | Ctrl+Z / Ctrl+Y |
| Simulate | `F5` (Settings sets stop time and steps) |

## Project layout
`model` (circuit document) · `connectivity` (wires to nodes) · `simulation` (MNA solver) · `ui` (Swing + Java2D)

## Releasing
Push a tag and GitHub Actions builds the Windows installer and portable zip:

```bash
git tag v0.1.0 && git push origin v0.1.0
```

## License
MIT. See [LICENSE](LICENSE).
