# Incognito

Plugin trybu incognito dla serwerów **Paper 1.21.x**.

**Autor:** GaziqFr  
**Copyright:** © 2026 GaziqFr. All rights reserved.

## Wymagania
- Java 21
- Paper 1.21.x (projekt używa API Paper 1.21.4)
- SkinsRestorer (wymagany przez metadane pluginu; pełna integracja API jest kolejnym etapem)

## Budowanie
Uruchom:
    mvn clean package

JAR pojawi się w katalogu target/Incognito.jar.

## Komendy
- /incognito — otwiera GUI.
- /incognito on — włącza ukrywanie.
- /incognito off — wyłącza ukrywanie.
- /incognito reload — przeładowuje konfigurację (incognito.admin).

## Uprawnienia
- incognito.use — korzystanie z trybu (domyślnie wszyscy).
- incognito.admin — widzi ukrytych graczy (domyślnie operatorzy) i może przeładować konfigurację.

## Stan funkcji
To jest wersja bazowa, a nie gotowy release. Ukrywanie używa Paper hidePlayer: zwykli gracze nie widzą postaci, a osoby z incognito.admin ją widzą.

Losowy pseudonim jest na razie tylko wyświetlany jako podgląd. Nie zmienia nicku konta, TAB-listy ani profilu. Zapis aktywnego trybu po relogu/restartach oraz rzeczywista zmiana i przywracanie skina przez SkinsRestorer nie są jeszcze zaimplementowane. Kod wymaga kompilacji i testów na docelowym serwerze.

## Copyright
Copyright (c) 2026 GaziqFr. All rights reserved.
