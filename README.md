# Incognito

Tryb incognito dla Paper 1.21.x, Java 21.

**Autor:** GaziqFr  
**Copyright:** © 2026 GaziqFr. All rights reserved.

## Funkcje
- GUI: `/incognito`.
- Komendy: `/incognito on`, `/incognito off`, `/incognito reload`.
- Pseudonim na czacie, w player-liście i w disguise.
- Losowy skin wybierany z listy `settings.random-skins`.
- Wszyscy obserwatorzy, także administratorzy, otrzymują disguise.
- Zapisywanie aktywnego stanu, pseudonimu i skina.

## Wymagania
- Java 21
- Paper 1.21.x (kompilacja z API 1.21.4)
- Lib's Disguises 11.0.x oraz zależności wymagane przez tę wersję (w tym PacketEvents).

**Uwaga:** ten build nadal wymaga Lib's Disguises. Nie jest to jeszcze samodzielny, pojedynczy JAR. Nie instaluj go jako wersji standalone.

## Instalacja
1. Zainstaluj kompatybilne Lib's Disguises i wymagane przez nie zależności.
2. Zbuduj projekt: `mvn clean verify`.
3. Skopiuj `target/Incognito.jar` do folderu `plugins`.
4. Uruchom serwer.

## Ograniczenia
Disguise zmienia prezentację postaci po stronie klienta, ale nie zmienia UUID konta ani danych uwierzytelniających. Inne pluginy mogą nadal identyfikować gracza po UUID. Zgodność należy sprawdzić na konkretnej wersji Paper i Lib's Disguises.

## Permisje
- `incognito.use` — korzystanie z trybu (domyślnie wszyscy).
- `incognito.admin` — przeładowanie konfiguracji (domyślnie OP).

Copyright (c) 2026 GaziqFr. All rights reserved.
