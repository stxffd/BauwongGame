# BauwongGame – Regeln für KI-Assistenten

Diese Regeln gelten immer und ohne Ausnahme.

## Niemals pushen

- Führe **niemals** `git push` aus – in keiner Form (auch nicht `--force`, `git -C … push`,
  `gh repo create --push` o. ä.). Pushen macht ausschließlich der Nutzer selbst.
- Wenn ein Push ansteht, nenne nur den Befehl, führe ihn nicht aus.

## Spielinhalte niemals committen

- Die Spielinhalte in `app/src/main/res/xml/game_content_structured.xml` dürfen nie in Git landen –
  weder die Datei selbst noch einzelne Texte daraus, die in andere Dateien kopiert wurden
  (Code, Compose-Previews, Tests, README, Kommentare, Commit-Messages).
- Kein `git add -f`/`--force` auf ignorierte Dateien und die Regel nicht aus `.gitignore` entfernen.
- Für Beispiele nur neutrale Platzhalter verwenden (siehe `app/game-content-example/`).
- Git-Hooks nie mit `--no-verify` umgehen.

## Kein Logging

- Kein Logging einbauen: keine `Log.*`-Aufrufe, kein `println`, keine Logger-Klassen,
  keine Log-Dateien und keine Speicher-Berechtigungen dafür.

## Branches

- Es gibt nur den Branch `main`. Keine weiteren Branches anlegen.
