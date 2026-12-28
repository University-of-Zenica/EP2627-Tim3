# Sigurna razmjena narudžbi i faktura

Web aplikacija vodi evidenciju poslovnih dokumenata i prati razmjenu XML-a preko dvije OpenAS2 instance.

## Tim

Anes Kubat, Inas Karahmet i Lamija Mehić.

## Arhitektura i verzije

Spring Boot 4.2.0 aplikacija koristi Thymeleaf, Spring Data JPA i H2. Dokument se validira prema XSD-u i zapisuje u outbox Partnera A. OpenAS2 4.15 šalje potpisanu i šifriranu poruku Partneru B, a aplikacija iz direktorija prati MDN i status. Pozitivan MDN potvrđuje tehnički prijem. Lokalni transport koristi HTTP; odluka i ograničenja opisani su u [sigurnosnom poglavlju](docs/02-arhitektura-sigurnost.md).

Projekt se kompajlira za Java 21. Preporučen je JDK 21; Maven Wrapper je uspješno testiran i s lokalnim JDK 27 uz ciljnu verziju 21. Provjeriti aktivni JDK komandom `java -version`.

## Pokretanje na Windowsu

1. Klonirati repozitorij i otvoriti PowerShell u njegovom korijenu. Potrebni su JDK s `keytool` i dvije raspakovane OpenAS2 instance s folderima `bin` i `lib`. Pripremiti ih kao `C:\OpenAS2\PartnerA` i `C:\OpenAS2\PartnerB`. Portovi 10080–10083 moraju biti slobodni.
2. Jednom generisati lokalne testne certifikate i konfiguracije. Unijeti testnu lozinku kada skripta zatraži. Postojeće konfiguracije skripta prethodno kopira u backup unutar OpenAS2 roota.

```powershell
.\scripts\check-example-config.ps1
.\openas2-setup\scripts\generate-certs.ps1 -Root C:/OpenAS2
```

3. U dva odvojena terminala, iz korijena projekta, pokrenuti instance.

```powershell
.\openas2-setup\scripts\start-partner-a.bat C:/OpenAS2
```

```powershell
.\openas2-setup\scripts\start-partner-b.bat C:/OpenAS2
```

4. U trećem terminalu povezati aplikaciju s tim instancama i pokrenuti je. Ako se koristi drugi root, prilagoditi sve putanje.

```powershell
$env:AS2_OUTBOX = 'C:/OpenAS2/PartnerA/data/outbox/PartnerB_OID'
$env:AS2_SENT = 'C:/OpenAS2/PartnerA/data/sent'
$env:AS2_MDN = 'C:/OpenAS2/PartnerA/data/PartnerA_OID-PartnerB_OID/mdn'
$env:AS2_ERROR = 'C:/OpenAS2/PartnerA/data/outbox/error'
$env:AS2_PROCESSED = 'C:/OpenAS2/PartnerA/data/app-processed'
$env:AS2_MDN_PROCESSED = 'C:/OpenAS2/PartnerA/data/app-processed/mdn'
$env:AS2_ERROR_PROCESSED = 'C:/OpenAS2/PartnerA/data/app-processed/error'
$env:AS2_PARTNER_B_INBOX = 'C:/OpenAS2/PartnerB/data/PartnerA_OID-PartnerB_OID/inbox'
$env:AS2_PARTNER_A_ID = 'PartnerA_OID'
.\mvnw.cmd spring-boot:run
```

Otvoriti [aplikaciju](http://localhost:8080/). Na Linuxu/macOS-u koristiti `./mvnw spring-boot:run`, Bash skripte iz [OpenAS2 uputa](openas2-setup/README.md) i odgovarajuće varijable okruženja.

## Demonstracija

- Kreirati narudžbu ili fakturu, otvoriti detalje i preuzeti XML. Pokrenuti slanje i na `/razmjene` pratiti status i MDN. Na `/primljeno` provjeriti prijem kod B. Filtrirati po statusu, tipu, partneru ili datumu.
- Za slučaj greške zaustaviti samo B u lokalnom demo okruženju, poslati novi dokument i sačekati `GRESKA` ili `ISTEKLO`. Ponovo pokrenuti B i na detalju dokumenta izabrati ponovno slanje. Historija prikazuje novi pokušaj. OpenAS2 može imati vlastite pokušaje ponavljanja, pa ishod zavisi od njegove konfiguracije.
- Za testove pokrenuti `.\mvnw.cmd test`.

## Reset demo stanja

Zaustaviti aplikaciju i obje OpenAS2 instance. Skripta arhivira lokalnu H2 bazu i radne foldere u `demo-backup/`. Parametar `-OpenAs2Root` uključuje poznate demo foldere instalacije. Konfiguracije i certifikati ostaju na mjestu. Prvo se može pregledati plan:

```powershell
.\scripts\reset-demo.ps1 -OpenAs2Root C:/OpenAS2 -WhatIf
.\scripts\reset-demo.ps1 -OpenAs2Root C:/OpenAS2
```

Nakon potvrde ponovo pokrenuti A, B i aplikaciju. Backup može sadržavati poslovne dokumente i treba ga čuvati lokalno.

## Česti problemi

- Ako je port zauzet, provjeriti pokrenute procese i osloboditi odgovarajući port prije starta.
- Ako status ostaje `POSLANO`, provjeriti A/B logove, putanje iz varijabli i rok `AS2_MDN_TIMEOUT_SECONDS` (podrazumijevano 120).
- Ako nema MDN-a, provjeriti AS2 ID-jeve, certifikate, dostupnost B i direktorije `mdn` i `error`.
- Privatne ključeve, lozinke i aktivne konfiguracije ne slati u Git. Za detalje provjeriti [integraciju](docs/as2-integracija.md) i [testiranje](docs/03-testiranje-evaluacija.md).

