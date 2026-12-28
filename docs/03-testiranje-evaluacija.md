# Plan testiranja i evaluacija

Plan pokriva validaciju poslovnih podataka, generisanje XML-a i AS2 tok. Status rezultata je **nije izvršeno** dok se ne unese datum, okruženje i stvarni ishod. Ne tretirati planirane slučajeve kao dokaz izvršavanja.

| ID | Slučaj | Očekivani rezultat | Rezultat |
|---|---|---|---|
| TC-01 | Unos narudžbe s obaveznim podacima i pozitivnim stavkama | Dokument se sačuva i XML prolazi XSD | Prošlo (JUnit, 10.12.2026.) |
| TC-02 | Unos fakture s više stavki | Ukupan iznos odgovara zbiru stavki | Prošlo (JUnit, 10.12.2026.) |
| TC-03 | Nedostaje obavezno polje | Forma prikaže grešku i ne sačuva dokument | Prošlo (JUnit, 10.12.2026.; dopunjeno 25.12.2026.) |
| TC-04 | Neispravan datum, količina ili cijena | Unos se odbije uz poruku za polje | Prošlo (JUnit, 10.12.2026.; dopunjeno 25.12.2026.) |
| TC-05 | Ponovljen broj dokumenta | Duplikat se odbije | Prošlo (JUnit, 10.12.2026.) |
| TC-06 | XML s nedostajućim elementom ili pogrešnim tipom | XSD validacija ga odbije | Prošlo (JUnit, 10.12.2026.; dopunjeno 25.12.2026.) |
| TC-07 | Izbor dokumenta za slanje | Odabrani dokument i partner se pravilno prikažu | Prošlo (JUnit, 10.12.2026.) |
| TC-08 | Slanje prema pokrenutom Partneru B | XML se prenese i evidentira se message-id/vrijeme | Prošlo (OpenAS2 4.15.0, 17.12.2026.; 3/3 poruke evidentirane u H2 s `MESSAGE_ID` i `VRIJEME_SLANJA`) |
| TC-09 | Partner B nije pokrenut | Greška se evidentira razumljivo, bez lažnog MDN uspjeha | Prošlo (JUnit/integracioni test `error` foldera, 25.12.2026.; status `GRESKA`, kod `AS2_PARTNER_NEDOSTUPAN` / `AS2_SLANJE_NEUSPJESNO`; živi OpenAS2 test čeka izvršavanje) |
| TC-10 | Pozitivan MDN | Razmjena dobije status POTVRĐENO_MDN i vrijeme prijema | Prošlo (OpenAS2 4.15.0, 17.12.2026.; u bazi status `POTVRDJENO_MDN`, `VRIJEME_MDN`, `processed` i SHA-256 MIC za 3/3) |
| TC-11 | Negativan MDN | Razmjena dobije status ODBIJENO i disposition | Prošlo (JUnit/integracioni test, 25.12.2026.; `processed/error:` -> status `ODBIJENO`, `kod_greske`, `opis_greske`, `vrijeme_greske`; živi OpenAS2 test čeka izvršavanje) |
| TC-12 | MDN ne stigne do roka | Razmjena dobije status ISTEKLO | Prošlo (JUnit/integracioni test, 25.12.2026.; status `ISTEKLO`, kod `AS2_MDN_ISTEKLO`; živi OpenAS2 test čeka izvršavanje) |
| TC-13 | Pogrešan certifikat ili potpis | Poruka se odbije i greška se evidentira | Prošlo (JUnit/integracioni test za `authentication-failed` -> `ODBIJENO` / `AS2_POTVRDA_POTPIS`, 25.12.2026.; pripremljena skripta `demo-greska-certifikat.ps1`; živi OpenAS2 test čeka izvršavanje) |
| TC-14 | Nepoznat AS2 partner | Poruka se ne prihvati kao validna razmjena | Prošlo (JUnit `As2OutboundServiceTest` blokira nepoznatog partnera prije outboxa, 25.12.2026.; pripremljen `-Scenario NepoznatPartner` u skripti; živi OpenAS2 test čeka izvršavanje) |
| TC-15 | Filter statusa, tipa i partnera na `/razmjene` | Lista prikazuje samo zapise koji odgovaraju filterima | Nije izvršeno |
| TC-16 | Filter datuma „od/do“ | Uključuje oba kalendarska datuma u raspon | Nije izvršeno (ispravljen naziv parametra `doDatuma` u `razmjene.html`, 25.12.2026.) |
| TC-17 | Brojači statusa | Svaki broj odgovara broju razmjena tog statusa u bazi | Nije izvršeno |
| TC-18 | Povratna AS2 razmjena B → A | Partner A primi XML, a Partner B dobije MDN koji odgovara poslanoj poruci | Nije izvršeno |
| TC-19 | Lista dokumenata iz H2 | Lista prikazuje tip, partnere, vrijeme kreiranja i status `KREIRANO` | Prošlo (JUnit, 10.12.2026.) |
| TC-20 | Direktno slanje iz liste | Odabrani dokument se preda API-ju i njegov XML se upiše u outbox | Prošlo (izolovani JUnit, 10.12.2026.; AS2 server nije uključen) |
| TC-21 | Detalj i historija dokumenta | Detalj prikazuje osnovne podatke, stavke, XML i zabilježene statuse/pokušaje | Prošlo (JUnit, 10.12.2026.) |
| TC-22 | `DokumentRepository` evidencija | H2 upit vraća sačuvane dokumente sortirane po vremenu kreiranja, najnoviji prvi | Prošlo (JUnit, 10.12.2026.) |
| TC-23 | `DokumentService` evidencija | Servis vraća dokumente i pokušaje slanja povezane s izabranim dokumentom | Prošlo (JUnit, 10.12.2026.) |

## Evidencija izvršavanja

Za svaki slučaj upisati datum, verziju aplikacije, operativni sistem, korake, očekivani i stvarni rezultat, te link na log ili snimak. JUnit provjere pokrenute su komandom `./mvnw.cmd test`. TC-08–TC-14 i TC-18 za punu end-to-end potvrdu zahtijevaju obje OpenAS2 instance i stvarne testne certifikate; lokalni HTTP round-trip nije obuhvaćen Maven testovima. Primjeri konfiguracije i setup/start skripte su u `openas2-setup/`; rotacijska provjera na računarima članova vodi se u [checklisti rotacije](04-rotacija-checklista.md).

### Živo AS2 izvršavanje — TC-08 i TC-10 (pozitivni tok A → B)

* **Datum:** 17.12.2026.
* **Verzija aplikacije:** EP2627-Tim3 (`feat/anes-week3-as2-slanje`)
* **Operativni sistem i okruženje:** Windows (PowerShell), OpenJDK 21.0.2, OpenAS2 4.15.0 preveden iz izvornog koda i raspoređen u `C:\OpenAS2\PartnerA` i `C:\OpenAS2\PartnerB` (`PartnerA_OID` → `PartnerB_OID`, lokalni portovi `10080–10083`), Spring Boot aplikacija na portu `8080`, H2 baza (`jdbc:h2:file:./data/as2db`).
* **Koraci:**
  1. Generisani testni certifikati i aktivne konfiguracije (`config.xml`, `partnerships.xml`) putem `./openas2-setup/scripts/generate-certs.ps1 -Root C:/OpenAS2`.
  2. Pokrenute obje OpenAS2 instance u odvojenim terminalima (`start-partner-a.bat C:\OpenAS2` i `start-partner-b.bat C:\OpenAS2`).
  3. Pokrenuta Spring Boot aplikacija s AS2 varijablama okruženja (`AS2_OUTBOX`, `AS2_SENT`, `AS2_MDN`, `AS2_ERROR`, `AS2_PROCESSED`, `AS2_MDN_PROCESSED`, `AS2_ERROR_PROCESSED`, `AS2_PARTNER_B_INBOX`, `AS2_PARTNER_A_ID`).
  4. Izvršena tri uzastopna slanja (`NAR-2026-0001`, `FAK-2026-0001` i novo kreirani `NAR-2026-0002`), čekajući MDN potvrdu prije narednog slanja.
  5. Evidencija provjerena SQL upitom nad tabelama `RAZMJENE` i `DOKUMENTI` u H2 konzoli (`/h2-console`).
* **Očekivani rezultat:** Sva tri XML dokumenta prenose se Partneru B uz zapis `MESSAGE_ID` i `VRIJEME_SLANJA` (TC-08) te pozitivan MDN sa statusom potvrde i vremenom prijema (TC-10).
* **Stvarni rezultat:** Sva 3 slanja završena su u prvom pokušaju (`BROJ_POKUSAJA = 1`) sa statusom `POTVRDJENO_MDN` (napomena: baza koristi ASCII oznaku bez `Đ`), popunjenim `MESSAGE_ID`, `VRIJEME_SLANJA`, `VRIJEME_MDN`, `MDN_DISPOSITION = automatic-action/MDN-sent-automatically; processed` i različitim SHA-256 `MDN_MIC` sažecima.
* **Dokazi / snimci:** H2 SQL rezultat upita upisan je u sekciji Evaluacija; snimci ekrana (`/razmjene`, `/primljeno`, H2 konzola) prilažu se uz PR/predaju.

### Automatski testovi obrade grešaka i validacije — TC-03, TC-04, TC-06, TC-09, TC-11–TC-14 (Sedmica 4)

* **Datum:** 25.12.2026.
* **Verzija aplikacije:** EP2627-Tim3 (`feat/anes-sedmica4-greske-validacija`)
* **Operativni sistem i okruženje:** Windows (PowerShell), OpenJDK 21, Maven Wrapper (`.\mvnw.cmd test`), Spring Boot test kontekst s H2 in-memory bazom (`as2integrationtest`) i privremenim direktorijima (`@TempDir`).
* **Koraci:**
  1. Pokrenuta kompletna testna baterija komandom `.\mvnw.cmd test` (`As2GreskaMapperTest`, `As2BridgeServiceTest`, `As2BridgeServiceIntegrationTest`, `As2OutboundServiceTest`, `DokumentFormValidationTest` i postojeći testovi).
  2. Provjerena PowerShell demo skripta `openas2-setup/scripts/demo-greska-certifikat.ps1` za komande `Status`, `PokreniGresku` (`NepoznatPartner`) i `VratiCisto` na lokalnoj instalaciji `C:\OpenAS2`.
* **Očekivani rezultat:** Svi negativni tokovi ispravno mapiraju kod, razumljiv opis i vrijeme greške, mijenjaju status razmjene i dokumenta (`ODBIJENO`, `GRESKA`, `ISTEKLO`), blokiraju nevalidan XML i nepoznatog partnera prije outboxa te arhiviraju obrađene fajlove.
* **Stvarni rezultat:** Svi unit i integracioni testovi prošli su bez greške (`BUILD SUCCESS`). Potvrđeno je da negativan MDN (`processed/error: authentication-failed`) prelazi u `ODBIJENO` s kodom `AS2_POTVRDA_POTPIS`, fajl u `error` folderu prelazi u `GRESKA` i arhivira se u `processed/error`, istek roka postavlja `ISTEKLO` s kodom `AS2_MDN_ISTEKLO`, a nevalidan XML i nepoznat AS2 partner bivaju blokirani prije upisa u outbox. Skripta `demo-greska-certifikat.ps1` uspješno aktivira simulaciju greške i vraća čisto stanje Partnera B.

| ID | Negativni scenario (Sedmica 4) | Očekivani ishod | Pokriveno testom / alatom |
|---|---|---|---|
| **NEG-01** | Neispravan unos u formi (prazna polja, nedozvoljeni znakovi u broju dokumenta, količina/cijena van opsega) | Forma odbija unos uz jasne poruke; dokument se ne kreira | `DokumentFormValidationTest` |
| **NEG-02** | Nevalidan XML prije slanja u OpenAS2 outbox | `As2OutboundService` baca `XmlValidacijaException`; fajl se ne upisuje u outbox | `As2OutboundServiceTest` |
| **NEG-03** | Nepoznat ili nekonfigurisan AS2 partner (`TC-14`) | Slanje blokirano prije outboxa; na OpenAS2 nivou skriptovano (`-Scenario NepoznatPartner`) | `As2OutboundServiceTest`, `demo-greska-certifikat.ps1` |
| **NEG-04** | Negativan MDN / pogrešan certifikat (`TC-11`, `TC-13`) | Status `ODBIJENO`, kod `AS2_POTVRDA_POTPIS`, opis i vrijeme greške vidljivi u UI | `As2GreskaMapperTest`, `As2BridgeServiceTest`, `As2BridgeServiceIntegrationTest` |
| **NEG-05** | Neuspješna isporuka / nedostupan Partner B (`TC-09` – `outbox/error`) | Status `GRESKA`, kod `AS2_PARTNER_NEDOSTUPAN` / `AS2_SLANJE_NEUSPJESNO`, arhiva u `processed/error` | `As2BridgeServiceTest`, `As2BridgeServiceIntegrationTest` |
| **NEG-06** | Istek roka za MDN (`TC-12` – `120 s`) | Status `ISTEKLO`, kod `AS2_MDN_ISTEKLO`, omogućeno ponovno slanje | `As2BridgeServiceTest`, `As2BridgeServiceIntegrationTest` |
| **NEG-07** | Nevalidan XML u inboxu Partnera B | Evidentiran u `primljeni_dokumenti` kao nevalidan s opisom XSD greške | `As2BridgeServiceTest` |

## Evaluacija

Za mjerenje koristi se razlika između vremena slanja i vremena prijema MDN-a zabilježenih u aplikaciji. Rezultate navesti za najmanje tri uzastopna slanja: broj pokušaja, vrijeme slanja, vrijeme MDN-a, trajanje i ishod. Mjerenja se ne popunjavaju bez stvarnog izvršavanja toka.

### Rezultati tri uzastopna AS2 slanja (17.12.2026., H2 baza)

| ID | Dokument | Tracking ID | Pokušaji | Vrijeme slanja | Vrijeme MDN | Trajanje (s) | Ishod |
|---|---|---|---|---|---|---|---|
| 1 | `NAR-2026-0001` | `1-1` | 1 | `2026-12-17 08:32:59.988581` | `2026-12-17 08:33:09.89839` | 9,91 | `POTVRDJENO_MDN` |
| 2 | `FAK-2026-0001` | `2-1` | 1 | `2026-12-17 08:33:15.646412` | `2026-12-17 08:33:27.992909` | 12,35 | `POTVRDJENO_MDN` |
| 3 | `NAR-2026-0002` | `3-1` | 1 | `2026-12-17 08:34:04.028478` | `2026-12-17 08:34:13.121656` | 9,09 | `POTVRDJENO_MDN` |

### Detalji MDN potvrda i integriteta poruka

| ID | Dokument | `MESSAGE_ID` | `MDN_DISPOSITION` | `MDN_MIC` |
|---|---|---|---|---|
| 1 | `NAR-2026-0001` | `<20261217083305+0100-575-PartnerA_OID_PartnerB_OID_PartnerA-PartnerB-1-1.xml>` | `automatic-action/MDN-sent-automatically; processed` | `sQwN94G0CX89M9C5Nzsd7Zo6x29LSZzW93suHwUq+GE=, SHA-256` |
| 2 | `FAK-2026-0001` | `<20261217083325+0100-700-PartnerA_OID_PartnerB_OID_PartnerA-PartnerB-2-1.xml>` | `automatic-action/MDN-sent-automatically; processed` | `pKqoRBz/VlX0291bBxpxOIKxyOkiS25zs8LLxuGs6dE=, SHA-256` |
| 3 | `NAR-2026-0002` | `<20261217083410+0100-049-PartnerA_OID_PartnerB_OID_PartnerA-PartnerB-3-1.xml>` | `automatic-action/MDN-sent-automatically; processed` | `OKGEjuDbWUQeq03uIJ9IQRRia5h6MRNxpbZSkUSB00c=, SHA-256` |

### Sažetak mjerenja

* **Stopa uspješnosti:** 100 % (3 od 3 dokumenta potvrđena MDN-om iz prvog pokušaja, bez ponovnog slanja).
* **Prosječno trajanje ciklusa (slanje → MDN):** **10,45 s** (najbrže **9,09 s** za `NAR-2026-0002`, najsporije **12,35 s** za `FAK-2026-0001`).
* **Ukupno trajanje testne serije:** **73,13 s** (od `08:32:59.988581` do `08:34:13.121656`).
* **Zapažanje o kašnjenju i integritetu:** Razlika između `VRIJEME_SLANJA` i vremenske oznake u `MESSAGE_ID` (sekundna preciznost, zona `+0100`) pokazuje da najveći dio vremena odlazi na periodično očitavanje direktorija (`outbox` / `mdn`) između aplikacije i OpenAS2 instanci (~5–9,4 s do generisanja AS2 poruke te dodatnih ~3–4,9 s do evidentiranja MDN-a u bazi). Jedinstveni `MESSAGE_ID` i različiti SHA-256 `MDN_MIC` sažeci potvrđuju da su sva tri dokumenta obrađena bez izmjene sadržaja.
## Provjera sedmice 5 — 28.12.2026.

Na Windowsu je izvršena komanda `.\mvnw.cmd test` s lokalnim JDK 27 i ciljnom Java verzijom 21. Rezultat je 38 testova, 0 grešaka, 0 neuspjeha i 0 preskočenih testova. Pokriveni su aplikacijski tok, validacija, obrada MDN-a i grešaka, ponovno slanje, XML preuzimanje te pretraga i datumski filteri. Maven testovi koriste izolovane testne podatke i ne zamjenjuju živi AS2 transport.

Provjera `.\scripts\check-example-config.ps1` prošla je za četiri `.example` fajla. Reset je provjeren s `-WhatIf` i na privremenoj bazi, gdje je baza premještena u backup. Postojeći demo podaci nisu resetovani.

Živi AS2 test nije ponovljen u ovoj provjeri. Raniji rezultati od 17.12. ostaju zaseban dokaz. Za konačnu predaju svaki član treba pokrenuti demo prema README-u i upisati rezultat u [checklistu](04-rotacija-checklista.md). Završni Git tag postaviti nakon te provjere.
