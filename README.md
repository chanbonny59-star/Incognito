# Incognito

Tryb incognito dla Paper 1.21.x, Java 21.

**Autor:** GaziqFr  
**Copyright:** © 2026 GaziqFr. All rights reserved.

## Funkcje
- GUI: `/incognito`.
- Komendy: `/incognito on`, `/incognito off`, `/incognito reload`.
- Losowy nick nad głową, w TAB-ie i na czacie.
- Losowy skin z listy `settings.random-skins` przez LibsDisguises.
- Administratorzy z `incognito.admin` widzą prawdziwy nick i wygląd.
- Zapis stanu, pseudonimu i wybranego skina w configu przy wyjściu.

## Wymagania
- Java 21
- Paper 1.21.x (kompilacja z API 1.21.4)
- SkinsRestorer 15.6.x
- Lib's Disguises 11.0.x oraz jego wymagany PacketEvents, w wersji zgodnej z serwerem

## Instalacja
1. Zainstaluj wymagane pluginy SkinsRestorer i Lib's Disguises wraz z zależnościami wskazanymi przez ich autorów.
2. Zbuduj projekt: `mvn clean package`.
3. Skopiuj `target/Incognito.jar` do folderu `plugins`.
4. Uruchom serwer.

## Ważne
Lib's Disguises odpowiada za podmianę nazwy i skina w pakietach widocznych dla klientów. Incognito kieruje disguise do zwykłych graczy, a graczy z `incognito.admin` wyłącza z listy odbiorców disguise, aby widzieli oryginalną postać. Wymaga to testu na dokładnej wersji Paper i Lib's Disguises używanej na serwerze.

Pseudonim maskuje wygląd/nazwę wyświetlaną w kliencie, ale nie zmienia UUID konta ani danych uwierzytelniających. Inne pluginy mogą nadal identyfikować gracza po UUID.

## Permisje
- `incognito.use` — korzystanie z trybu (domyślnie wszyscy).
- `incognito.admin` — widzi prawdziwą postać graczy w incognito i może przeładować config (domyślnie OP).

Copyright (c) 2026 GaziqFr. All rights reserved.
