# BauwongGame

Partyspiel-App für Android (Kotlin, Jetpack Compose) mit Modi wie Wahrheit oder Pflicht,
„Wer würde eher“, „Ich hab noch nie“, Trinkspielen, Regeln, geheimen Abstimmungen und mehr.

## Spielinhalte

Die eigentlichen Spielinhalte (Fragen, Aufgaben, Regeln …) sind **nicht** Teil dieses Repositories.

- Eigene Inhalte liegen in einem Ordner **außerhalb** des Projekts, der in `local.properties`
  angegeben wird:

  ```properties
  gameContent.dir=C\:/Pfad/zu/MeinContent
  ```

  Darin liegt die Datei unter `res/xml/game_content_structured.xml`. Der Ordner kann ein eigenes
  Git-Repo sein, um die Historie der Inhalte zu verfolgen.
- Ist `gameContent.dir` nicht gesetzt oder fehlt die Datei, verwendet der Build automatisch die Beispielinhalte aus
  [`app/game-content-example/res/xml/game_content_structured.xml`](app/game-content-example/res/xml/game_content_structured.xml).
  Dort ist auch das Format (Tags, Attribute, Platzhalter) beschrieben.
  **Release-Builds** brechen in diesem Fall ab, damit nie eine Version mit Beispielinhalten entsteht.
- Nach einer Änderung von `gameContent.dir` oder einem Umzug des Ordners einmal Gradle Sync ausführen.

Die Modi „Würdest du lieber“ (`<wouldYouRather>`), Schätzfragen (`<estimates>`) und Bombe (`<bombs>`)
sind in der Beispieldatei beschrieben. Fehlt ein Abschnitt in der eigenen Datei, wird der Modus übersprungen.

Eigene Inhalte anlegen:

```sh
mkdir -p ../MeinContent/res/xml
cp app/game-content-example/res/xml/game_content_structured.xml ../MeinContent/res/xml/
# danach in local.properties: gameContent.dir=../MeinContent (oder absoluter Pfad)
```

## Bauen

```sh
./gradlew assembleDebug
```
