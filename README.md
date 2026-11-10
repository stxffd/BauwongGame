# BauwongGame

Partyspiel-App für Android (Kotlin, Jetpack Compose) mit Modi wie Wahrheit oder Pflicht,
„Wer würde eher“, „Ich hab noch nie“, Trinkspielen, Regeln, geheimen Abstimmungen und mehr.

## Spielinhalte

Die eigentlichen Spielinhalte (Fragen, Aufgaben, Regeln …) sind **nicht** Teil dieses Repositories.

- Eigene Inhalte gehören nach `app/src/main/res/xml/game_content_structured.xml`.
  Die Datei ist per `.gitignore` ausgeschlossen.
- Fehlt diese Datei, verwendet der Build automatisch die Beispielinhalte aus
  [`app/game-content-example/res/xml/game_content_structured.xml`](app/game-content-example/res/xml/game_content_structured.xml).
  Dort ist auch das Format (Tags, Attribute, Platzhalter) beschrieben.

Eigene Inhalte anlegen:

```sh
cp app/game-content-example/res/xml/game_content_structured.xml app/src/main/res/xml/
```

## Bauen

```sh
./gradlew assembleDebug
```
