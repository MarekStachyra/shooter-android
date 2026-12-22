---
name: zadanie-z-backlogu
description: "Bierze następne zadanie z docs/backlog.md (shooter-android) i robi je od początku do końca (branch, kod, testy, review, log), zatrzymuje się przed commitem. Użyj, gdy użytkownik mówi „zrób następne zadanie”, „weź z backlogu”, „jedź z backlogiem”."
---
1. Przeczytaj `docs/backlog.md`; weź **pierwsze** zadanie `### [ ]` z sekcji „Do zrobienia”. Pusta lista → powiedz to i zakończ.
2. Jeśli brakuje reguły biznesowej, decyzji o bezpieczeństwie/danych osobowych lub zakresie → zapytaj (`AskUserQuestion`), reszty nie pytaj (CLAUDE.md, zasada 3). Zadanie >3 plików → najpierw krótki plan.
3. Wykonaj zadanie procedurą skilla `nowa-zmiana` (branch `claude/<opis>` z `master`, kod, testy, sprawdzenie w działaniu, review, log).
4. Sprawdź kryterium „Gotowe, gdy” — uruchom i potwierdź, nie zakładaj; napisz, czego nie dało się sprawdzić.
5. W backlogu zmień `[ ]` na `[x]` i przenieś zadanie do „Zrobione” z datą i nazwą brancha.
6. Zatrzymaj się: podsumuj co zrobiono i co sprawdzono. **Nie commituj, nie merguj, nie pushuj i nie wysyłaj APK** bez wyraźnej prośby użytkownika.
7. Użytkownik napisał „następne” → wróć do punktu 1, ale kolejne zadanie zaczynaj od świeżego brancha z `master`.
