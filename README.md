# Incognito

Tryb incognito dla Paper 1.21.x, Java 21.

**Autor:** GaziqFr  
**Copyright:** © 2026 GaziqFr. All rights reserved.

## Funkcje
- GUI pod komendą `/incognito`.
- `/incognito on`, `/incognito off`, `/incognito reload`.
- Ukrywanie gracza przed osobami bez `incognito.admin`; administratorzy nadal go widzą.
- Losowy alias w TAB (player list name) i standardowym formacie czatu.
- Losowy skin pobierany przez publiczne API SkinsRestorer z listy `settings.random-skins`.
- Stan, alias i wybrany skin zapisywane w configu po wyjściu i przywracane po wejściu.

## Instalacja
1. Zainstaluj Paper 1.21.x i Java 21.
2. Zainstaluj SkinsRestorer zgodny z Twoją wersją serwera (API projektu: 15.12.6).
3. Zbuduj: `mvn clean package`.
4. Skopiuj `target/Incognito.jar` do folderu `plugins`.
5. Uruchom serwer.

## Komendy i permisje
- `/incognito` — GUI.
- `/incognito on|off` — włączenie/wyłączenie.
- `/incognito reload` — przeładowanie (admin).
- `incognito.use` — używanie (domyślnie true).
- `incognito.admin` — widzi incognito (domyślnie op).

## Ograniczenia techniczne
Alias zmienia nazwę wyświetlaną w TAB i formacie czatu. Nie zmienia UUID ani rzeczywistej nazwy profilu Minecraft; nie gwarantuje zmiany wszystkich nametagów nad głową ani identyfikacji w pluginach zewnętrznych. Do pełnej podmiany profilu/pakietów potrzebna jest osobna warstwa protokołu i testy zgodności z innymi pluginami.

Skin jest ustawiany tymczasowo przez SkinsRestorer; po wyłączeniu przywracana jest skóra zapisana w SkinsRestorer. SkinsRestorer musi być zainstalowany i działać. Lista losowych skinów jest konfigurowalna.

## Build
GitHub Actions uruchamia `mvn clean verify` przy pushu i pull requeście.
