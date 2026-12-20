# Entwicklung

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

Konzept und Entscheidungen: [KONZEPT.md](KONZEPT.md)

## Bauen und testen

Voraussetzungen: JDK 17, Android SDK (Platform 35). Android Studio funktioniert direkt.

```bash
./gradlew testDebugUnitTest   # Unit-Tests (Sequencer, Renderer, Klänge, JSON)
./gradlew lintDebug
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

Die CI (`.github/workflows/ci.yml`) führt das bei jedem Push auf `main` und für Pull Requests aus
und hängt die Debug-APK an den Lauf.

Eine signierte Release-APK lokal bauen:

```bash
export CLIKR_KEYSTORE_FILE=/pfad/zu/clikr.jks CLIKR_KEYSTORE_PASSWORD=… CLIKR_KEY_ALIAS=clikr
./gradlew assembleRelease -PappVersion=0.1.0
```

## Repositories

| | `schrodt/clikr-dev` (Entwicklung, privat) | `schrodt/clikr` (öffentlich) |
|---|---|---|
| Inhalt | alle Branches, laufende Arbeit | `main` mit dem Stand der letzten Version |
| Workflows | CI, „Veröffentlichen“ | CI, „Release“ (APK bauen und anhängen) |
| Secrets | `PUBLIC_REPO_TOKEN` | Signaturschlüssel (`CLIKR_KEYSTORE_…`) |

Pull Requests im öffentlichen Repository werden dort angenommen und vor der nächsten Version ins
Entwicklungs-Repository geholt, sonst bricht „Veröffentlichen“ ab, statt sie zu überschreiben:

```bash
git remote add public https://github.com/schrodt/clikr.git   # einmalig
git pull public main && git push origin main
```

## Neue Version veröffentlichen

0. Versionshinweise für die App: in `app/src/main/res/values/strings.xml` ein Array `whats_new_X_Y_Z` mit ein paar
   kurzen Punkten anlegen und in `WhatsNew.notes` (`ui/WhatsNew.kt`) eintragen. Nach dem Update erscheinen sie
   einmal beim ersten Start, nach einer Neuinstallation nicht. Ohne Eintrag erscheint nichts.
1. In `schrodt/clikr-dev`: *Releases → Draft a new release*, Tag eintippen (z. B. `v0.1.0`, Ziel `main`),
   Release Notes einfügen, „Publish release“.
2. `.github/workflows/publish.yml` schiebt den Commit des Tags als `main` nach `schrodt/clikr` und legt dort
   das Release mit derselben Beschreibung an.
3. In `schrodt/clikr` baut `.github/workflows/release.yml` die signierte APK mit dieser Versionsnummer und
   hängt `clikr-0.1.0.apk` samt Prüfsumme und Installationshinweis an.

Tags mit Bindestrich (`v0.2.0-beta.1`) werden als Vorabversion markiert. „Veröffentlichen“ lässt sich auch von
Hand unter *Actions → Veröffentlichen → Run workflow* für einen vorhandenen Tag starten.

### Einmalig einrichten

**In `schrodt/clikr-dev`** (*Settings → Secrets and variables → Actions*): Secret `PUBLIC_REPO_TOKEN`. Dafür unter
*Settings → Developer settings → Personal access tokens → Fine-grained tokens* ein Token anlegen: Resource owner
`schrodt`, nur Repository `schrodt/clikr`, Berechtigungen **Contents: Read and write** und **Workflows: Read and
write** (nötig, weil mit dem Code auch Workflow-Dateien übertragen werden).

**In `schrodt/clikr`** (*Settings → Secrets and variables → Actions*):

| Secret | Inhalt |
|---|---|
| `CLIKR_KEYSTORE_BASE64` | Signatur-Keystore als Base64 (siehe unten) |
| `CLIKR_KEYSTORE_PASSWORD` | Passwort des Keystores |
| `CLIKR_KEY_ALIAS` | Alias des Schlüssels (hier `clikr`) |
| `CLIKR_KEY_PASSWORD` | Passwort des Schlüssels (optional, sonst wie oben) |

Keystore erzeugen (`keytool` gehört zum JDK):

```bash
keytool -genkeypair -keystore clikr.jks -alias clikr -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 clikr.jks   # Ausgabe als Secret CLIKR_KEYSTORE_BASE64
```

Ohne Keystore wird mit einem Wegwerf-Schlüssel signiert; spätere Updates lassen sich dann nicht darüber
installieren. Den Keystore sicher aufbewahren und nie einchecken: ohne ihn lassen sich keine Updates mehr signieren.
