# Uputstvo za pokretanje okruženja (`EP2627-Tim3`)

Ovaj dokument opisuje korak-po-korak postupak za lokalno pokretanje aplikacije **Sigurna razmjena** (Spring Boot + H2) zajedno sa dvije lokalne **OpenAS2 4.15.0** instance (**PartnerA** i **PartnerB**).

Povezani dokumenti:
* [Poslovni problem i zahtjevi](01-poslovni-problem.md)
* [Testiranje i evaluacija](03-testiranje-evaluacija.md)
* [Checklista rotacije](04-rotacija-checklista.md)

---

## 1. Preduslovi

Prije pokretanja provjeri da su instalirani i dostupni na sistemu:

* **Java 21 (JDK 21)** i ispravno postavljen `JAVA_HOME`
* **Git**
* **OpenAS2 4.15.0** (raspakovan za dvije odvojene instance: `PartnerA` i `PartnerB`, prema uputama i primjerima u `openas2-setup/`)
* **PowerShell** (preporučeno na Windows okruženju; na Linux/macOS koristi `./mvnw` umjesto `./mvnw.cmd`)
* Slobodni lokalni portovi: `8080` (Spring Boot) i `10080–10083` (OpenAS2 servisi — tačnu raspodjelu po instanci provjeriti u konfiguraciji unutar `openas2-setup/`)

Provjera verzije Jave u PowerShellu:

```powershell
java -version
javac -version
$env:JAVA_HOME
```

Očekivani izlaz treba prikazivati glavnu verziju **21**.

---

## 2. Kloniranje repozitorija

```powershell
git clone [https://github.com/University-of-Zenica/EP2627-Tim3.git](https://github.com/University-of-Zenica/EP2627-Tim3.git)
cd EP2627-Tim3
```

Provjeri sadržaj konfiguracijskih primjera i pomoćnih skripti:

```powershell
Get-ChildItem openas2-setup -Recurse -File | Select-Object FullName
```

---

## 3. Priprema OpenAS2 instanci i testnih certifikata

1. Kopiraj/pripremi konfiguracijske fajlove iz `openas2-setup/` za instance **PartnerA** i **PartnerB** prema uputama u tom folderu (provjeri putanje direktorija, ID-eve partnera `PartnerA_OID` i `PartnerB_OID` te portove u `config.xml` / `partnerships.xml` ili odgovarajućim fajlovima).
2. Pokreni skriptu za generisanje testnih certifikata iz `openas2-setup/` (npr. `generate-certs.ps1`):

```powershell
cd openas2-setup
.\generate-certs.ps1
cd ..
```

> **Napomena:** Provjeri parametre koje `generate-certs.ps1` očekuje (npr. izlazne putanje za keystoreove) prije pokretanja. Testni certifikati, keystoreovi i lozinke su isključivo lokalni i **ne smiju** biti dodani u Git repozitorij.

---

## 4. Varijable okruženja za Spring Boot aplikaciju

Spring Boot aplikacija povezuje se sa OpenAS2 direktorijima i identifikatorima preko sljedećih varijabli okruženja (provjeri tačne nazive i podrazumijevane vrijednosti u `src/main/resources/application.properties`):

| Varijabla | Svrha | Primjer vrijednosti (prilagoditi svojoj putanji) |
|---|---|---|
| `AS2_OUTBOX` | Direktorij u koji aplikacija upisuje izlazne dokumente za PartnerA | `<OPENAS2_A>\data\toPartnerB` |
| `AS2_SENT` | Direktorij poslanih poruka PartnerA | `<OPENAS2_A>\data\sent` |
| `AS2_MDN` | Direktorij primljenih MDN potvrda za PartnerA | `<OPENAS2_A>\data\mdn` |
| `AS2_ERROR` | Direktorij grešaka pri slanju/obradi za PartnerA | `<OPENAS2_A>\data\error` |
| `AS2_PROCESSED` | Direktorij obrađenih poslanih poruka | `<PUTANJA>\processed` |
| `AS2_MDN_PROCESSED` | Direktorij obrađenih MDN potvrda | `<PUTANJA>\mdn-processed` |
| `AS2_ERROR_PROCESSED` | Direktorij obrađenih grešaka | `<PUTANJA>\error-processed` |
| `AS2_PARTNER_B_INBOX` | Ulazni direktorij u koji PartnerB prima poruke | `<OPENAS2_B>\data\inbox` |
| `AS2_PARTNER_A_ID` | AS2 identifikator pošiljaoca | `PartnerA_OID` |

Primjer postavljanja varijabli u PowerShell terminalu **prije** pokretanja Spring Boot aplikacije (vrijedi samo za tu sesiju terminala):

```powershell
$env:AS2_OUTBOX = "<OPENAS2_A>\data\toPartnerB"
$env:AS2_SENT = "<OPENAS2_A>\data\sent"
$env:AS2_MDN = "<OPENAS2_A>\data\mdn"
$env:AS2_ERROR = "<OPENAS2_A>\data\error"
$env:AS2_PROCESSED = "<PUTANJA>\processed"
$env:AS2_MDN_PROCESSED = "<PUTANJA>\mdn-processed"
$env:AS2_ERROR_PROCESSED = "<PUTANJA>\error-processed"
$env:AS2_PARTNER_B_INBOX = "<OPENAS2_B>\data\inbox"
$env:AS2_PARTNER_A_ID = "PartnerA_OID"
```

> Prije pokretanja zamijeni `<OPENAS2_A>`, `<OPENAS2_B>` i `<PUTANJA>` stvarnim putanjama iz svoje lokalne OpenAS2 instalacije (i provjeri da `AS2_PARTNER_A_ID` odgovara ID-u u OpenAS2 konfiguraciji).

---

## 5. Pokretanje sistema (3 terminala)

Za potpuni AS2 round-trip test potrebno je imati pokrenute obje OpenAS2 instance i Spring Boot aplikaciju u **tri odvojena PowerShell prozora**.

### Terminal 1 — OpenAS2 `PartnerB`

Pokreni start skriptu za PartnerB iz `openas2-setup/` (ili direktno iz instalacionog foldera PartnerB):

```powershell
# Primjer: zamijeni stvarnim nazivom skripte iz openas2-setup/
.\openas2-setup\<start-partner-b>.ps1
```

Sačekaj da se u logu potvrdi da je PartnerB uspješno podignut bez grešaka pri učitavanju keystorea i portova.

### Terminal 2 — OpenAS2 `PartnerA`

```powershell
# Primjer: zamijeni stvarnim nazivom skripte iz openas2-setup/
.\openas2-setup\<start-partner-a>.ps1
```

Sačekaj potvrdu pokretanja u logu (isti uslov: bez grešaka na portovima i certifikatima).

### Terminal 3 — Spring Boot aplikacija

U istom terminalu u kojem si postavio `AS2_*` varijable iz sekcije 4 (unutar root foldera `EP2627-Tim3`):

```powershell
.\mvnw.cmd spring-boot:run
```

Aplikacija je spremna kada se u konzoli pojavi poruka da je Spring Boot aplikacija pokrenuta na portu `8080` (ili drugom portu ako je izmijenjen u `application.properties`).

---

## 6. Brza provjera rada

Otvori web preglednik i provjeri sljedeće adrese:

* **Početna stranica aplikacije:** `http://localhost:8080/`
* **Pregled razmjena:** `http://localhost:8080/razmjene`
* **Primljeni dokumenti:** `http://localhost:8080/primljeno`
* **H2 konzola:** `http://localhost:8080/h2-console` *(tačnu putanju i JDBC URL provjeri u `src/main/resources/application.properties`)*

U H2 konzoli možeš provjeriti stanje zapisa u tabelama:

```sql
SELECT * FROM DOKUMENTI;
SELECT * FROM RAZMJENE;
```

Tokom uspješne AS2 razmjene prati se prelazak statusa (`KREIRANO` → `POTVRDJENO_MDN`, odnosno `ODBIJENO` ili `ISTEKLO` u negativnim scenarijima).

---

## 7. Pokretanje testova

Za jedinične i MVC testove nije potrebno da OpenAS2 instance budu pokrenute:

```powershell
.\mvnw.cmd test
```

> Napomena iz [03-testiranje-evaluacija.md](03-testiranje-evaluacija.md): test slučajevi **`TC-08`–`TC-14`** i **`TC-18`** zahtijevaju obje žive OpenAS2 instance i stvarne testne certifikate, jer lokalni HTTP round-trip nije obuhvaćen Maven testovima.

---

## 8. Zaustavljanje okruženja

Kada završiš rad i snimanje dokaza (`/razmjene`, `/primljeno`, H2 konzola):

1. U **Terminalu 3** (Spring Boot) pritisni `Ctrl + C`.
2. U **Terminalu 2** (`PartnerA`) pritisni `Ctrl + C`.
3. U **Terminalu 1** (`PartnerB`) pritisni `Ctrl + C`.

---

## 9. Najčešći problemi i rješenja

| Problem | Uzrok | Rješenje |
|---|---|---|
| **H2 baza je zaključana (`Database may be already in use`)** | Druga instanca Spring Boot aplikacije još radi u pozadini | Zaustavi sve prethodne `java` / Spring Boot procese (`Ctrl + C` u svim terminalima) pa pokreni ponovo |
| **Port `8080` ili `10080–10083` je zauzet** | Prethodna instanca ili drugi servis drži port | Provjeri zauzetost u PowerShellu: `Get-NetTCPConnection -LocalPort 8080,10080,10081,10082,10083 -ErrorAction SilentlyContinue` i zatvori stari proces |
| **Maven koristi pogrešnu verziju Jave** | `JAVA_HOME` ne pokazuje na JDK 21 | Postavi `$env:JAVA_HOME = "<putanja-do-jdk-21>"` i provjeri sa `.\mvnw.cmd -version` |
| **Poruka stoji u `AS2_OUTBOX` ili se ne pojavi u `/primljeno`** | Netačna putanja u `AS2_*` varijablama, ugašen PartnerB ili neslaganje `AS2_PARTNER_A_ID` | Uporedi varijable iz sekcije 4 sa stvarnim folderima i ID-evima (`PartnerA_OID`, `PartnerB_OID`) u OpenAS2 konfiguraciji |
| **Greška certifikata / keystorea pri startu OpenAS2** | Nedostajući ili nevažeći testni certifikati | Ponovo pokreni `generate-certs.ps1` u `openas2-setup/` i provjeri da su javni certifikati međusobno uvezeni kod PartnerA i PartnerB |
| **Ne vide se nova polja ili stari zapisi u H2 bazi** | Lokalni fajlovi u `data/` ostali iz starije šeme | Zaustavi aplikaciju, napravi sigurnosnu kopiju ako ti podaci trebaju, pa obriši lokalni `data/` folder da se baza ponovo inicijalizuje |

---

## 10. Šta ne ide u Git

Prije svakog `git add` / `git commit` provjeri `git status` i osiguraj da se u repozitorij **nikada** ne šalju:

* lokalna H2 baza (`data/`)
* log fajlovi aplikacije i OpenAS2 servera
* keystoreovi, privatni ključevi i generisani testni certifikati
* konfiguracijski fajlovi s lokalnim lozinkama i privatnim putanjama