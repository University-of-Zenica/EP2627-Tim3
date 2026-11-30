# Arhitektonske odluke

**Datum:** 30.11.2026.  
**Status:** Početni nacrt za zajednički pregled Anesa, Inasa i Lamije. Odluke slijede projektni plan; odobrenje tima kroz pull request još nije evidentirano.

## ADR-001 – Odvajanje aplikacije i AS2 servisa

**Odluka:** Spring Boot aplikacija upravlja poslovnim dokumentima, validacijom, evidencijom i statusima, dok OpenAS2 obavlja AS2 transport, kriptografsku obradu i MDN komunikaciju.

**Razlog:** Razdvajanje odgovornosti i korištenje postojeće implementacije AS2 protokola umjesto vlastite implementacije sigurnosnih mehanizama.

**Posljedice:** Potrebno je uskladiti konfiguraciju, direktorije i identifikatore između aplikacije i servisa. Za početak se koristi izolovani prototip, bez zavisnosti od Spring Boot aplikacije.

## ADR-002 – Dvije odvojene OpenAS2 instance

| Parametar | Partner A | Partner B |
|---|---|---|
| AS2 ID | PartnerA_OID | PartnerB_OID |
| HTTP port | 10080 | 10081 |
| MDN port | 10082 | 10083 |
| H2 TCP port | 9092 | 9093 |
| Radni folder | `C:\OpenAS2\PartnerA\data` | `C:\OpenAS2\PartnerB\data` |

**Razlog:** Simulacija dva nezavisna poslovna partnera na jednom računaru bez konflikta portova i lokalnih baza. Putanje u konfiguraciji koriste `%home%` za odvajanje podataka po instanci.

**Status:** Obje instance pokrenute prema lokalnom testu. Konflikti portova i greške XML sintakse otklonjeni tokom pripreme.

## ADR-003 – Razmjena preko direktorija

**Odluka:** Aplikacija će predavati XML dokument u odgovarajući outbox, a OpenAS2 periodično preuzimati dokumente. U prototipu je poller podešen na interval od 5 sekundi. Za integraciju će se koristiti privremeni fajl i atomsko premještanje u outbox kako se ne bi obradio nepotpun dokument.

| Direktorij | Uloga |
|---|---|
| `PartnerA/data/outbox/PartnerB_OID/` | Slanje A → B |
| `PartnerB/data/PartnerA_OID-PartnerB_OID/inbox/` | Primljeni dokumenti |
| `PartnerA/data/PartnerA_OID-PartnerB_OID/mdn/<datum>/` | MDN kod pošiljaoca |
| `PartnerB/data/PartnerA_OID-PartnerB_OID/msgheaders/<datum>/` | Zaglavlja primljene poruke |
| `data/outbox/error/` | Greške pri obradi izlaznih dokumenata |

**Alternativa:** OpenAS2 REST API, ako integracija preko foldera postane nepraktična. Za sada se ne uvodi dodatna autentifikacija REST servisa.

## ADR-004 – Identifikacija dokumenta i uparivanje MDN-a

**Odluka:** Naziv poslovnog dokumenta koristi format `{Posiljalac}-{Primalac}-{id}.xml`, npr. `PartnerA-PartnerB-001.xml`. ID dokumenta treba biti jedinstven u aplikaciji. AS2 Message-ID identifikuje pojedinačni pokušaj razmjene; ponovno slanje istog dokumenta mora imati novu evidenciju pokušaja i novi Message-ID.

Primjer iz lokalnog testa:

```text
20261130202413+0100-801-PartnerA_OID_PartnerB_OID_PartnerA-PartnerB-001.xml
```

**Plan implementacije:** Sačuvati vezu između dokumenta, pokušaja i stvarnog AS2 Message-ID-a. Kada MDN stigne, pročitati `Original-Message-ID` i povezati ga s odgovarajućom razmjenom. Po potrebi normalizovati okolne uglaste zagrade (`<` i `>`) dosljedno na obje strane. Naziv fajla i ID dokumenta služe kao pomoć pri povezivanju, a ne kao zamjena za Message-ID. Tačan mehanizam preuzimanja Message-ID-a iz OpenAS2 izlaza treba potvrditi tokom integracije.

Pozitivni MDN mora biti provjeren u pogledu statusa, očekivanog partnera i sigurnosnih provjera (potpis i MIC prema konfiguraciji). Tek tada se razmjena označava kao `POTVRĐENO_MDN`. Negativne potvrde vode u `ODBIJENO`, tehničke greške u `GREŠKA`, a nedostajuća potvrda nakon dogovorenog roka u `ISTEKLO`. Obrada mora biti idempotentna.

## ADR-005 – Certifikati i sigurnosni mehanizmi

**Odluka:** Za demonstraciju koristiti zasebne testne PKCS12 keystore fajlove. Svaki partner posjeduje vlastiti privatni ključ i javni certifikat drugog partnera. Generisani su RSA ključevi od 3072 bita, certifikati potpisani SHA256withRSA, s predviđenim važenjem od 365 dana.

- Partner A: privatni ključ `partnera`, javni certifikat `partnerb`.
- Partner B: privatni ključ `partnerb`, javni certifikat `partnera`.
- AS2 konfiguracija: SHA-256 za potpis, AES-256 za šifriranje i sinhroni MDN sa zahtjevom za potpisanu potvrdu.

**Ograničenje:** U trenutnoj konfiguraciji MDN opcija je `optional`; ne treba tvrditi da je potpisana potvrda obavezno nametnuta. Logovi potvrđuju SHA-256 MIC i pozitivan MDN, ali ne dokazuju sami po sebi AES-256 niti uspješnu provjeru digitalnog potpisa. Te dokaze i strožu provjeru potpisa treba pripremiti u narednoj fazi. Lokalni HTTP je privremena postavka; HTTPS/TLS je planiran za kasniju fazu.

## ADR-006 – Pohrana i format dokumenata

**Odluka:** Poslovne dokumente predstavljati jednostavnim XML formatom i validirati prema XSD-u. Aplikacija koristi H2 za dokumente i evidenciju razmjena. OpenAS2 ima vlastitu lokalnu bazu za praćenje poruka; ne dijeli bazu sa Spring Boot aplikacijom.

**Razlog:** Jednostavan demonstracijski setup, bez implementacije potpunog EDI standarda.

## ADR-007 – Evidencija prototipa i zaštita repozitorija

**Dokaz testa:** Dana 30.11.2026. Partner A preuzeo je dokument u 20:24:13.495. Partner B poslao je pozitivan MDN u 20:24:15.514. Partner A evidentirao je uspjeh u 20:24:15.634. Izvod loga pošiljaoca:

```text
Partner PartnerB_OID responded with MDN [automatic-action/MDN-sent-automatically; processed]
Message sent and MDN received successfully.
```

Dokazi se lokalno čuvaju u `C:\OpenAS2\Dokazi`. Kod kopiranih fajlova primijećen je završni znak 0x1A; nakon izuzimanja tog znaka sadržaj se podudara. Za daljnje kopiranje koristi se binarni režim (`copy /B`) i ponavlja direktno poređenje originalnog i primljenog fajla. Sirovi dokazi se ne mijenjaju.

**Git pravila:** U repozitorij se ne postavljaju privatni ključevi, keystore fajlovi, lozinke, H2 baze ni lokalni radni direktoriji. Logove i konfiguracijske primjere pregledati prije objave. Svaki član koristi vlastitu granu, sadržajne commitove i pull requestove za veće izmjene. Plan zahtijeva najmanje sedam sadržajnih commitova po članu i najmanje jedan sedmično.

## Otvorena pitanja za pregled tima

- Potvrditi konačne portove i prenosivi setup na sva tri računara.
- Dokumentovati i potvrditi komunikaciju B → A i dokaz kriptografskih mehanizama.
- Dogovoriti mapiranje Message-ID-a na entitet Razmjena, rok za MDN i pravila ponovnog slanja.
- Dogovoriti XSD strukture narudžbe i fakture, statusne tranzicije i obradu grešaka.
- Potvrditi odluke kroz pull request uz pregled ostalih članova.
