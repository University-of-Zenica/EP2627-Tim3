# Plan testiranja i evaluacija

Plan pokriva validaciju poslovnih podataka, generisanje XML-a i AS2 tok. Status rezultata je **nije izvršeno** dok se ne unese datum, okruženje i stvarni ishod. Ne tretirati planirane slučajeve kao dokaz izvršavanja.

| ID | Slučaj | Očekivani rezultat | Rezultat |
|---|---|---|---|
| TC-01 | Unos narudžbe s obaveznim podacima i pozitivnim stavkama | Dokument se sačuva i XML prolazi XSD | Nije izvršeno |
| TC-02 | Unos fakture s više stavki | Ukupan iznos odgovara zbiru stavki | Nije izvršeno |
| TC-03 | Nedostaje obavezno polje | Forma prikaže grešku i ne sačuva dokument | Nije izvršeno |
| TC-04 | Neispravan datum, količina ili cijena | Unos se odbije uz poruku za polje | Nije izvršeno |
| TC-05 | Ponovljen broj dokumenta | Duplikat se odbije | Nije izvršeno |
| TC-06 | XML s nedostajućim elementom ili pogrešnim tipom | XSD validacija ga odbije | Nije izvršeno |
| TC-07 | Izbor dokumenta za slanje | Odabrani dokument i partner se pravilno prikažu | Nije izvršeno |
| TC-08 | Slanje prema pokrenutom Partneru B | XML se prenese i evidentira se message-id/vrijeme | Nije izvršeno |
| TC-09 | Partner B nije pokrenut | Greška se evidentira razumljivo, bez lažnog MDN uspjeha | Nije izvršeno |
| TC-10 | Pozitivan MDN | Razmjena dobije status POTVRĐENO_MDN i vrijeme prijema | Nije izvršeno |
| TC-11 | Negativan MDN | Razmjena dobije status ODBIJENO i disposition | Nije izvršeno |
| TC-12 | MDN ne stigne do roka | Razmjena dobije status ISTEKLO | Nije izvršeno |
| TC-13 | Pogrešan certifikat ili potpis | Poruka se odbije i greška se evidentira | Nije izvršeno |
| TC-14 | Nepoznat AS2 partner | Poruka se ne prihvati kao validna razmjena | Nije izvršeno |
| TC-15 | Filter statusa, tipa i partnera na `/razmjene` | Lista prikazuje samo zapise koji odgovaraju filterima | Nije izvršeno |
| TC-16 | Filter datuma „od/do“ | Uključuje oba kalendarska datuma u raspon | Nije izvršeno |
| TC-17 | Brojači statusa | Svaki broj odgovara broju razmjena tog statusa u bazi | Nije izvršeno |
| TC-18 | Povratna AS2 razmjena B → A | Partner A primi XML, a Partner B dobije MDN koji odgovara poslanoj poruci | Nije izvršeno |

## Evidencija izvršavanja

Za svaki slučaj upisati datum, verziju aplikacije, operativni sistem, korake, očekivani i stvarni rezultat, te link na log ili snimak. Integracioni testovi s OpenAS2 zahtijevaju obje instance i testne certifikate. Trenutni repozitorij još nema OpenAS2 konfiguracije ni skripte, pa su slučajevi TC-08–TC-14 zasad planirani.

## Evaluacija

Za mjerenje koristi se razlika između vremena slanja i vremena prijema MDN-a zabilježenih u aplikaciji. Rezultate navesti za najmanje tri uzastopna slanja: broj pokušaja, vrijeme slanja, vrijeme MDN-a, trajanje i ishod. Mjerenja se ne popunjavaju bez stvarnog izvršavanja toka.
