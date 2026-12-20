# clikr – Konzept

## Idee
Ein Metronom, das ganze Songs kennt. Zwei Modi:

1. **Metronom**: Tempo, Taktart, Unterteilung, Betonung je Schlag, Tap-Tempo.
2. **Songs**: Ein Song hat **Teile** (Intro, Strophe, Refrain, Bridge …) mit Takten, Taktart,
   Tempo, Betonung, Unterteilung und optionalem Tempo-Übergang. Der **Ablauf** reiht Teile beliebig
   oft aneinander, z. B. Intro · Strophe · Refrain · Strophe · Refrain · Bridge · Refrain ×2 · Outro.
   Einen Teil ändern heißt: überall im Ablauf geändert.

## Entscheidungen
| Thema | Entscheidung |
|---|---|
| Klänge | „Klick“ und „Beep“, jeweils mit Varianten für betont, leicht betont, normal |
| Preis | Kostenlos, evtl. später Premium-Funktionen (Setlists, mehr Klänge, Backup, Pedal, MIDI) |
| Sprache | Zunächst Deutsch; alle Texte als String-Ressourcen, damit Übersetzungen leicht nachkommen |
| Song-Struktur | Teile mehrfach im Ablauf (A-B-A), Wiederholung je Ablauf-Eintrag |
| Design | Dunkles Thema in Schwarz-Grün (Farbbasis von tikr), große Ziffern und Touch-Flächen |
| Repositories | `schrodt/clikr-dev` für die Entwicklung, `schrodt/clikr` öffentlich mit Releases (wie bei tikr) |
| Lizenz | Apache 2.0 |
| Tempo | BPM zählt Viertelnoten; ein Schlag hat den Notenwert der Taktart |
| Taktwechsel im Teil | Taktfolge je Teil (erster Takt in `sig`/`accents`, weitere in `moreMeters`), wiederholt über alle Takte des Teils; ältere Songs bleiben gültig |

## Datenmodell
```
Song            id, name, countInBars, parts, arrangement
Part            id, name, bars, sig, bpm, targetBpm?, accents, subdivision, moreMeters
Meter           sig, accents                (weitere Takte der Taktfolge eines Teils)
ArrangementItem id, partId, repeats
```
Songs werden als JSON in Room gespeichert (gleiches Format eignet sich für Export/Import).

## Roadmap
- **MVP**: Metronom, Klick & Beep, Song-Editor mit Teilen und Ablauf, Wiedergabe, lokales Speichern
- **v0.2**: Export/Import, Englisch, Vibration
- **v0.3**: Setlists, Bluetooth-Fußpedal, Bildschirm-Blitz, Tablet-Layout
- **Später**: Premium-Funktionen, MIDI-Clock, Cloud-Backup
