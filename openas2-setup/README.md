# Sigurna razmjena narudžbi i faktura putem AS2

Projekat iz predmeta Elektronsko poslovanje.

## Cilj projekta

Razvoj Java web aplikacije za sigurnu razmjenu XML narudžbi i faktura između dva poslovna partnera. Aplikacija omogućava kreiranje i odabir dokumenata, validaciju, slanje putem OpenAS2 platforme i praćenje statusa razmjene na osnovu MDN potvrda.

## Članovi tima

- Anes – unos i validacija dokumenata, poslovni zahtjevi.
- Inas – OpenAS2, certifikati, MDN obrada, arhitektura i sigurnost.
- Lamija – evidencija razmjena, prikaz statusa, testiranje i evaluacija.

## Tehnologije

- Java JDK 21, Spring Boot 3.5.x, Maven
- Thymeleaf, HTML/CSS, Bootstrap
- H2, Spring Data JPA
- OpenAS2 Server 4.15.0 (verzija korištena u prototipu)
- XML i XSD, PKCS12 certifikati
- Git i GitHub

## Arhitektura

```mermaid
flowchart LR
    UI[Spring Boot aplikacija] -->|XML| OUT[Outbox A]
    OUT --> A[OpenAS2 Partner A]
    A -->|AS2 poruka| B[OpenAS2 Partner B]
    B --> IN[Inbox B]
    B -->|MDN| A
    A --> MDN[MDN folder A]
    MDN --> BR[As2BridgeService - planirano]
    BR --> DB[(H2)]
    DB --> UI
```

OpenAS2 radi kao zaseban servis. Integracija sa Spring Boot aplikacijom preko zajedničkih direktorija i automatska obrada MDN-a predstavljaju naredne faze razvoja.

## Lokalni prototip

### Preduslovi

- Java JDK 21 (`java -version`, `javac -version`)
- OpenAS2 4.15.0 raspakovan u dvije zasebne instance
- Windows CMD; slobodni portovi iz naredne tabele
- Lokalni PKCS12 keystore za svakog partnera i odgovarajući `partnerships.xml`

| Postavka | Partner A | Partner B |
|---|---|---|
| AS2 ID | PartnerA_OID | PartnerB_OID |
| AS2 HTTP port | 10080 | 10081 |
| MDN HTTP port | 10082 | 10083 |
| H2 TCP port | 9092 | 9093 |
| Instalacija | `C:\OpenAS2\PartnerA` | `C:\OpenAS2\PartnerB` |
| Radni direktorij | `PartnerA\data` | `PartnerB\data` |
| Lokalni alias ključa | `partnera` | `partnerb` |

### Pokretanje

U ovoj fazi potrebno je prethodno pripremiti lokalne konfiguracije i certifikate. Automatski setup i konfiguracijski primjeri bez lozinki planirani su za drugu sedmicu. Sljedeće komande korištene su u lokalnom testu kao zaobilazno rješenje nakon greške u distribuiranoj Windows batch skripti; nisu konačna prenosiva instalacijska procedura.

CMD 1:

```cmd
cd /d C:\OpenAS2\PartnerA\bin
java -Xms32m -Xmx384m -DOPENAS2_LOG_DIR=../logs -cp ".;../lib/*;../config" org.openas2.app.OpenAS2Server "../config/config.xml"
```

CMD 2:

```cmd
cd /d C:\OpenAS2\PartnerB\bin
java -Xms32m -Xmx384m -DOPENAS2_LOG_DIR=../logs -cp ".;../lib/*;../config" org.openas2.app.OpenAS2Server "../config/config.xml"
```

Provjera portova u trećem CMD prozoru:

```cmd
netstat -ano | findstr LISTENING | findstr "10080 10081 10082 10083 9092 9093"
```

### Demonstracija razmjene A → B

Kreirati testni dokument i kopirati ga u izlazni direktorij u binarnom režimu:

```cmd
echo ^<Order^>^<ID^>001^</ID^>^<Product^>Laptop^</Product^>^<Quantity^>2^</Quantity^>^</Order^> > "%TEMP%\PartnerA-PartnerB-001.xml"
copy /B "%TEMP%\PartnerA-PartnerB-001.xml" "C:\OpenAS2\PartnerA\data\outbox\PartnerB_OID\"
```

Za ponavljanje koristiti novi jedinstveni ID. Izlazni direktorij prati poller Partnera A. Provjeriti prijem i MDN:

```cmd
dir /s /b C:\OpenAS2\PartnerB\data\PartnerA_OID-PartnerB_OID\inbox
dir /s /b C:\OpenAS2\PartnerA\data\PartnerA_OID-PartnerB_OID\mdn
```

U MDN-u tražiti `Original-Message-ID`, `Disposition` i `Received-content-MIC`. U logu pošiljaoca očekuje se `Message sent and MDN received successfully.` Pozitivna potvrda ne predstavlja poslovno odobravanje narudžbe ili fakture.

## Rezultat izolovanog prototipa (30.11.2026.)

- Uspješno slanje testne narudžbe `PartnerA-PartnerB-001.xml` i prijem kod Partnera B.
- Pozitivni MDN: `automatic-action/MDN-sent-automatically; processed`.
- MIC algoritam u logovima: SHA-256.
- Vrijeme od dodjele poruke (20:24:13.495) do potvrde uspjeha (20:24:15.634): 2,139 s za ovaj pojedinačni test.
- Pri poređenju arhiviranih kopija uočen je završni znak 0x1A; nakon njegovog izuzimanja sadržaj je bio identičan prema lokalnoj provjeri. Izvor razlike nije utvrđen; potrebno je ponoviti binarno poređenje direktnih fajlova.
- Lokalni dokazi: `C:\OpenAS2\Dokazi` (originalni i primljeni XML, MDN, AS2 zaglavlja, logovi A i B). Dokazi nisu uključeni u ovaj dokumentacijski paket.
- Potpis i AES-256 su konfigurisani; eksplicitni dokaz potpisa, šifriranja i obrnute razmjene B → A još je potrebno sačuvati.

## Sigurnost i Git

Privatni ključevi, keystore fajlovi, lozinke, lokalne baze i radni direktoriji ne smiju se commitovati. Prije objave logova ukloniti osjetljive podatke. Koristiti samo testne poslovne podatke. Konfiguracijske primjere pripremiti bez stvarnih lozinki.

## Naredni koraci

- Prenosivi OpenAS2 setup i skripte za certifikate/pokretanje.
- Validacija XML-a i integracija s aplikacijom.
- As2BridgeService za MDN obradu, evidencija i prikaz statusa.
- Testovi negativnog MDN-a, grešaka i isteka vremena.
- HTTPS/TLS demonstracija i završne upute za pokretanje.

Arhitektonske odluke: [docs/odluke.md](docs/odluke.md).
