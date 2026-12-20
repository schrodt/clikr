# clikr

Ein Metronom für Android, das ganze Songs kennt: schnell als einfaches Metronom, und für Songs mit
Tempo- und Taktwechseln ein Song-Programmierer aus wiederverwendbaren Teilen (Intro, Strophe,
Refrain, Bridge …), die in einem Ablauf beliebig oft aufeinander folgen.

Dies ist das **Entwicklungs-Repository**. Veröffentlichte Versionen erscheinen in einem separaten
Release-Repository (siehe [Veröffentlichen](#veröffentlichen)).

## Funktionen (Stand MVP)

- **Metronom**: 20–300 BPM, Tap-Tempo, frei wählbare Taktart, Unterteilung (Zweier, Triolen, Vierer),
  Betonung je Schlag (betont · leicht betont · normal · stumm)
- **Songs**: Teile mit Takten, Taktart, Tempo, Betonung, Unterteilung und optionalem Tempo-Übergang;
  Ablauf aus Teilen mit Wiederholungen (A-B-A), Vorzähler
- **Wiedergabe**: aktueller Abschnitt, Takt x von y, was als Nächstes kommt, Springen, Abschnitt loopen
- **Klänge**: „Klick“ und „Beep“, je in den Stufen betont, leicht betont, normal (plus leise Unterteilung)
- Läuft bei gesperrtem Bildschirm weiter (Vordergrund-Dienst mit Stopp in der Benachrichtigung)
- Kostenlos, ohne Werbung; Oberfläche zunächst auf Deutsch

Konzept und Entscheidungen: [docs/KONZEPT.md](docs/KONZEPT.md)

## Aufbau

| Paket | Inhalt |
|---|---|
| `app.clikr.domain` | Modell (Song, Teil, Ablauf, Taktart, Betonung), Sequencer, Tap-Tempo – reines Kotlin |
| `app.clikr.audio` | Klangsynthese, sample-genauer Renderer, AudioTrack-Engine, Player, Wiedergabe-Dienst |
| `app.clikr.data` | Room-Datenbank (Songs als JSON), Einstellungen |
| `app.clikr.ui` | Jetpack Compose: Metronom, Songs, Song-Editor, Wiedergabe, Einstellungen |

**Timing:** Klicks werden nicht per Timer ausgelöst. Der Sequencer berechnet für jeden Klick seine
Zeit, der `ClickRenderer` mischt das Sample an genau dieser Stelle in den Audiopuffer. Dadurch gibt es
keine Drift, auch nicht bei Tempo- und Taktwechseln. Die Anzeige folgt der tatsächlichen
Abspielposition des AudioTracks.

**Tempo:** BPM zählt immer Viertelnoten (♩ = BPM). Ein Schlag ist so lang wie der Notenwert der
Taktart, in 7/8 also eine Achtel.

## Entwickeln

Voraussetzungen: JDK 17, Android SDK (Platform 35). Android Studio funktioniert direkt.

```bash
./gradlew testDebugUnitTest   # Unit-Tests (Sequencer, Renderer, Klänge, JSON)
./gradlew lintDebug
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

Die CI (`.github/workflows/ci.yml`) führt das bei jedem Push auf `main` und für Pull Requests aus
und hängt die Debug-APK an den Lauf.

## Veröffentlichen

Ein Tag `vX.Y.Z` startet `.github/workflows/release.yml`: Tests, signierte Release-APK und -AAB,
dann ein GitHub-Release im **separaten Release-Repository**. Die Versionsnummer kommt aus dem Tag.

Einmalig einzurichten (in diesem Repo unter *Settings → Secrets and variables → Actions*):

| Name | Art | Inhalt |
|---|---|---|
| `RELEASE_REPO` | Variable | z. B. `schrodt/clikr` |
| `RELEASE_REPO_TOKEN` | Secret | Fine-grained Token, nur für das Release-Repo, Recht „Contents: Read and write“ |
| `CLIKR_KEYSTORE_BASE64` | Secret | Signatur-Keystore, `base64 -w0 clikr.jks` |
| `CLIKR_KEYSTORE_PASSWORD`, `CLIKR_KEY_ALIAS`, `CLIKR_KEY_PASSWORD` | Secrets | Zugangsdaten zum Keystore |

Das Release-Repo braucht mindestens einen Commit (z. B. eine README), damit Tags angelegt werden
können. Den Keystore sicher aufbewahren: ohne ihn lassen sich keine Updates mehr signieren.
