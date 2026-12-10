# Plan testiranja i evaluacija

Plan pokriva validaciju poslovnih podataka, generisanje XML-a i AS2 tok. Status rezultata je **nije izvršeno** dok se ne unese datum, okruženje i stvarni ishod. Ne tretirati planirane slučajeve kao dokaz izvršavanja.

| ID | Slučaj | Očekivani rezultat | Rezultat |
|---|---|---|---|
| TC-01 | Unos narudžbe s obaveznim podacima i pozitivnim stavkama | Dokument se sačuva i XML prolazi XSD | Prošlo (JUnit, 10.12.2026.) |
| TC-02 | Unos fakture s više stavki | Ukupan iznos odgovara zbiru stavki | Prošlo (JUnit, 10.12.2026.) |
| TC-03 | Nedostaje obavezno polje | Forma prikaže grešku i ne sačuva dokument | Prošlo (JUnit, 10.12.2026.) |
| TC-04 | Neispravan datum, količina ili cijena | Unos se odbije uz poruku za polje | Prošlo (JUnit, 10.12.2026.) |
| TC-05 | Ponovljen broj dokumenta | Duplikat se odbije | Prošlo (JUnit, 10.12.2026.) |
| TC-06 | XML s nedostajućim elementom ili pogrešnim tipom | XSD validacija ga odbije | Prošlo (JUnit, 10.12.2026.) |
| TC-07 | Izbor dokumenta za slanje | Odabrani dokument i partner se pravilno prikažu | Prošlo (JUnit, 10.12.2026.) |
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
| TC-19 | Lista dokumenata iz H2 | Lista prikazuje tip, partnere, vrijeme kreiranja i status `KREIRANO` | Prošlo (JUnit, 10.12.2026.) |
| TC-20 | Direktno slanje iz liste | Odabrani dokument se preda API-ju i njegov XML se upiše u outbox | Prošlo (izolovani JUnit, 10.12.2026.; AS2 server nije uključen) |
| TC-21 | Detalj i historija dokumenta | Detalj prikazuje osnovne podatke, stavke, XML i zabilježene statuse/pokušaje | Prošlo (JUnit, 10.12.2026.) |
| TC-22 | `DokumentRepository` evidencija | H2 upit vraća sačuvane dokumente sortirane po vremenu kreiranja, najnoviji prvi | Prošlo (JUnit, 10.12.2026.) |
| TC-23 | `DokumentService` evidencija | Servis vraća dokumente i pokušaje slanja povezane s izabranim dokumentom | Prošlo (JUnit, 10.12.2026.) |

## Evidencija izvršavanja

Za svaki slučaj upisati datum, verziju aplikacije, operativni sistem, korake, očekivani i stvarni rezultat, te link na log ili snimak. JUnit provjere pokrenute su komandom `./mvnw.cmd test`. TC-08–TC-14 i TC-18 zahtijevaju obje OpenAS2 instance i stvarne testne certifikate; lokalni HTTP round-trip nije obuhvaćen Maven testovima. Primjeri konfiguracije i Inasove setup/start skripte su u `openas2-setup/`; rotacijska provjera na računarima članova vodi se u [checklisti rotacije](04-rotacija-checklista.md).

## Evaluacija

Za mjerenje koristi se razlika između vremena slanja i vremena prijema MDN-a zabilježenih u aplikaciji. Rezultate navesti za najmanje tri uzastopna slanja: broj pokušaja, vrijeme slanja, vrijeme MDN-a, trajanje i ishod. Mjerenja se ne popunjavaju bez stvarnog izvršavanja toka.
