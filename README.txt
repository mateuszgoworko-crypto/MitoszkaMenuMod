JAK ZROBIĆ .JAR (bez instalowania czegokolwiek)
1. Załóż darmowe konto na github.com i nowe repozytorium.
2. Wgraj całą zawartość tego folderu (razem z ukrytym folderem .github).
   Jeśli .github się nie wgrał: Add file > Create new file, nazwa .github/workflows/build.yml, wklej treść.
3. Zakładka Actions > build > po zakończeniu pobierz "mitoszka-jar".
4. Z paczki weź mitoszka-1.22.0+1.21.11.jar (bez "sources").

Lokalnie: JDK 21 + Gradle 9.2.1, potem "gradle build" (wynik w build/libs).

INSTALACJA: Fabric Loader dla 1.21.11 + Fabric API, oba jary do .minecraft/mods.
STEROWANIE: \ otwiera menu, G zamienia elytrę (zmienisz w menu).
