Ayri Client - Fabric-Mod fuer Minecraft 1.21.11
================================================

Funktionen
- Neues GUI "Ayri Client": Rechts-Shift oeffnet/schliesst es
  Kategorien (HUD / Visuals / Base Finding / Player), animierte Schalter, Partikel-Hintergrund,
  rotierende 3D-Wuerfel
- HUD: FPS, Koordinaten, Geschwindigkeit, Uhrzeit, Watermark mit 3D-Wuerfel
- Visuals: Keystrokes (WASD + Leertaste), Ruestungs-HUD mit Haltbarkeit, weicher Zoom (Taste C),
  GUI-Farben mit 18 Presets und freier Farbtonleiste
- Base Finding: Storage ESP fuer Truhen, Faesser, Shulkerboxen und weitere Lagerbloecke
- Player: Auto-Sprint
- Einstellungen werden in config/ayriclient.properties gespeichert
- Namen aendern: AyriClient.java (CLIENT_NAME, GUI_TITLE)

Jar bauen (JDK 25 fuer Gradle noetig; die Jar laeuft mit Java 21)
  Windows:    gradlew.bat build
  Linux/Mac:  ./gradlew build
Die fertige Jar liegt danach in build/libs/ayri-client-1.0.0.jar
(NICHT die -sources.jar).

Installieren
1. Fabric Loader fuer 1.21.11 installieren (fabricmc.net/use)
2. Fabric API (0.141.7+1.21.11 oder neuer) in den mods-Ordner
3. ayri-client-1.0.0.jar in den mods-Ordner

Ohne Java-Installation bauen (GitHub)
1. Auf github.com ein neues Repository erstellen
2. Den INHALT dieses Ordners hochladen (Add file > Upload files), inklusive des versteckten Ordners .github
3. Reiter "Actions" oeffnen > "Build Ayri Client" > fertigen Lauf anklicken
4. Unten bei "Artifacts" ayri-client-jar herunterladen und entpacken -> ayri-client-1.0.0.jar
