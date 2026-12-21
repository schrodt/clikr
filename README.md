<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/brand/clikr-lockup-on-dark.svg">
  <img src="docs/brand/clikr-lockup.svg" alt="clikr" height="48">
</picture>

# clikr

**Ein Metronom für Android, das ganze Songs kennt.**

[![Neueste Version](https://img.shields.io/github/v/release/schrodt/clikr?include_prereleases&label=Version&color=5FFF00&labelColor=141414)](https://github.com/schrodt/clikr/releases/latest)
[![Lizenz: Apache 2.0](https://img.shields.io/badge/Lizenz-Apache%202.0-5FFF00?labelColor=141414)](LICENSE)
[![Sponsor](https://img.shields.io/badge/Sponsor-%E2%9D%A4-5FFF00?logo=githubsponsors&logoColor=white&labelColor=141414)](https://github.com/sponsors/schrodt)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-%E2%98%95-5FFF00?logo=kofi&logoColor=white&labelColor=141414)](https://ko-fi.com/schrodt)

clikr ist ein schnelles, einfaches Metronom zum Üben. Für Stücke mit Tempo- und Taktwechseln programmierst du
den ganzen Song: Intro, Strophe, Refrain, Bridge … Jeder Teil bekommt Takte, Taktart und Tempo, und clikr spielt
den Ablauf Takt für Takt durch. Du zählst nicht mehr mit, du spielst.

## Funktionen

- **Metronom:** 20–300 BPM, Tap-Tempo, beliebige Taktart (4/4, 6/8, 7/8, 5/4 …), Unterteilung in Zweier,
  Triolen oder Vierer, Betonung je Schlag per Antippen: betont, leicht betont, normal oder stumm
- **Songs aus Teilen:** Jeder Teil hat eigene Takte, Taktart, Tempo, Betonung und Unterteilung, auf Wunsch mit
  allmählichem Tempo-Übergang (accelerando, ritardando)
- **Taktwechsel innerhalb eines Teils:** eine Taktfolge wie 6/8 · 6/8 · 5/8 · 6/8 · 5/8 · 5/8, jeder Takt mit eigener
  Betonung; die Folge wiederholt sich über den ganzen Teil
- **Ablauf wie im echten Song:** Teile beliebig oft aneinanderreihen, z. B. Strophe · Refrain · Strophe ·
  Refrain · Bridge · Refrain ×2. Änderst du einen Teil, gilt das überall im Song. Die Reihenfolge änderst du per
  Drag & Drop.
- **Vorzähler** vor dem Song, Länge in Takten frei wählbar
- **Wiedergabe:** aktueller Teil, Takt x von y, was als Nächstes kommt, zum vorigen oder nächsten Teil springen,
  einen Teil in Schleife üben
- **Hoch- und Querformat, Handy und Tablet:** Quer sitzt die Navigation links; auf dem Tablet stehen Song-Liste,
  Ablauf und Teile nebeneinander, beim Abspielen ist der ganze Ablauf zu sehen
- **Songs exportieren und importieren:** einzelne oder alle Songs als Datei sichern oder mit anderen teilen; eine
  geteilte Datei öffnet sich direkt in clikr
- **Hell und dunkel:** folgt der Einstellung des Handys oder fest hell bzw. dunkel; dunkel ist für die Bühne gedacht
- **Klänge:** „Klick“ und „Beep“, jeweils mit eigenem Klang für betonte, leicht betonte und normale Schläge
- **Genaues Timing:** Die Klicks werden sample-genau berechnet statt per Timer ausgelöst, so läuft auch bei
  Tempo- und Taktwechseln nichts aus dem Takt
- **Läuft im Hintergrund** weiter, auch bei gesperrtem Bildschirm; Stopp direkt in der Benachrichtigung
- **Gemacht für die Bühne:** dunkles Design, große Ziffern und Tasten
- **Privat:** keine Anmeldung, keine Werbung, kein Tracking. clikr braucht nicht einmal Internetzugriff;
  deine Songs bleiben auf dem Handy.

## Installieren

1. Unter [Releases](https://github.com/schrodt/clikr/releases/latest) die Datei `clikr-<version>.apk` auf dem
   Handy herunterladen.
2. Öffnen und die Installation erlauben. Android fragt dabei, ob der Browser oder Dateimanager Apps installieren
   darf.
3. clikr starten. Ein Beispielsong zeigt, wie Teile und Ablauf zusammenspielen.

Voraussetzung ist Android 8.0 oder neuer.

**Updates:** Die neue APK einfach über die alte installieren, deine Songs und Einstellungen bleiben erhalten.

**Download prüfen (optional):** Zu jedem Release gibt es eine Datei `SHA256SUMS.txt`. Nach dem Download im selben Ordner:
`sha256sum -c SHA256SUMS.txt`

## So funktionieren Songs

1. Unter **Songs** einen neuen Song anlegen.
2. **Teile** anlegen, z. B. „Strophe: 8 Takte, 4/4, 96 BPM“ und „Refrain: 8 Takte, 6/8, 120 BPM“.
   Wechselt die Taktart innerhalb eines Teils, unter **Taktfolge** mit „+ Takt“ weitere Takte anlegen.
3. Im Reiter **Ablauf** die Teile in der gewünschten Reihenfolge hinzufügen. Über **⋮** lässt sich ein Eintrag
   wiederholen, direkt danach nochmal einfügen oder entfernen. Zum Umsortieren einen Eintrag gedrückt halten und ziehen.
4. **Song abspielen** tippen: clikr zählt vor und folgt dem Ablauf bis zum Ende.

Songs werden automatisch gespeichert.

**Gut zu wissen:** Das Tempo zählt immer Viertelnoten. In einem 6/8- oder 7/8-Takt ist ein Schlag eine Achtel;
bei 120 BPM klickt es dort also doppelt so schnell wie in 4/4 bei 120 BPM.

## Mitmachen

Fehler und Ideen gerne als [Issue](https://github.com/schrodt/clikr/issues), Verbesserungen gerne als Pull
Request. Entwickelt wird in einem privaten Repository; angenommene Pull Requests erscheinen hier mit der nächsten
Version. Wie die App gebaut und getestet wird, steht unter [Entwicklung](docs/development.md).

Die App gibt es bisher auf Deutsch; weitere Sprachen sind geplant.

## Unterstützen

clikr ist kostenlos und ohne Werbung. Wenn dir die App gefällt, kannst du die Entwicklung über
[GitHub Sponsors](https://github.com/sponsors/schrodt) oder [Ko-fi](https://ko-fi.com/schrodt) unterstützen.

## Lizenz

clikr steht unter der [Apache License 2.0](LICENSE). Hinweise zum Urheber stehen in [NOTICE](NOTICE).
Die Lizenz erlaubt nicht, Name und Logo „clikr“ als eigene Marke zu verwenden (Abschnitt 6 der Lizenz).
