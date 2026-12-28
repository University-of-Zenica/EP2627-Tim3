# 1. Poslovni problem i zahtjevi

## 1.1 Poslovni kontekst i opis problema
Mala i srednja preduzeća u B2B (*Business-to-Business*) poslovanju često razmjenjuju narudžbe i fakture putem standardne elektronske pošte u obliku PDF ili Word priloga. Iako je takav način rada jednostavan za početak, on ne zadovoljava sigurnosne ni operativne potrebe pouzdane poslovne komunikacije i donosi četiri ključna rizika:

1. **Nedostatak enkripcije u prenosu i pohrani:** Dokumenti poslani klasičnim e-mailom bez dodatne kriptografske zaštite mogu biti presretnuti ili pročitani na posredničkim serverima, čime se izlažu cijene, količine i ugovorni podaci.
2. **Nemogućnost pouzdane provjere autentičnosti i integriteta:** Primalac nema kriptografsku garanciju da dokument zaista potiče od deklarisanog pošiljaoca niti da njegov sadržaj nije izmijenjen tokom prenosa.
3. **Izostanak neporecivosti prijema (*non-repudiation*):** Standardna potvrda čitanja e-maila nije tehnički ni pravno pouzdan dokaz da je partner zaprimio tačno određeni dokument u određenom trenutku, što otežava rješavanje sporova oko rokova isporuke ili naplate.
4. **Ručno prepisivanje i podložnost greškama:** Ručni unos podataka iz priloga i praćenje statusa po e-mail prepiskama usporavaju obradu narudžbi i povećavaju rizik od ljudskih grešaka u iznosima i stavkama.

## 1.2 Ciljevi i predloženo rješenje
Cilj projekta je razvoj demonstracijske web aplikacije u **Spring Bootu** integrisane sa **OpenAS2** serverom za sigurnu B2B razmjenu strukturiranih XML dokumenata (**Narudžba** i **Faktura**) između dva poslovna partnera (`PartnerA_OID` i `PartnerB_OID`) putem **AS2** protokola (*Applicability Statement 2*, RFC 4130).

Predloženo rješenje odvaja poslovnu logiku od komunikacijskog sloja: Spring Boot aplikacija upravlja unosom, validacijom, pohranom i praćenjem statusa dokumenata, dok OpenAS2 instance obavljaju AS2 transport i kriptografsku obradu poruka uz:
- **digitalno potpisivanje poruka** (SHA-256) radi potvrde autentičnosti i integriteta,
- **enkripciju sadržaja** (AES-256) radi očuvanja povjerljivosti,
- **MDN potvrdu prijema** (*Message Disposition Notification*) uz provjeru kriptografskog sažetka poruke (MIC) radi neporecivosti tehničkog prijema.

## 1.3 Akteri i tok poslovnog procesa
U razmjeni učestvuju dva demonstracijska partnera povezana preko odvojenih OpenAS2 instanci:
- **Pošiljalac (`PartnerA_OID`):** Korisnik u web aplikaciji kreira novu narudžbu ili fakturu (ili bira postojeći dokument iz liste) i pokreće slanje.
- **Primalac (`PartnerB_OID`):** Partnerska OpenAS2 instanca prima AS2 poruku, dekriptuje je, provjerava potpis, pohranjuje XML dokument u svoj `inbox` direktorij i vraća MDN potvrdu.

Kompletan tok razmjene odvija se u pet koraka:
1. Korisnik kreira novi dokument putem web forme (ili odabere postojeći dokument sa statusom `KREIRANO` iz evidencije), pri čemu aplikacija validira podatke, generiše XML prema XSD šemi (`dokument.xsd`) i čuva ga u H2 bazi.
2. Klikom na dugme *Pošalji*, aplikacija vrši ponovnu poslovnu i XSD validaciju, zapisuje XML u privremeni `.part` fajl i atomski ga premješta u `outbox` direktorij Partnera A pod dogovorenim šablonom naziva `PartnerA-PartnerB-{dokumentId}-{pokušaj}.xml`, kako OpenAS2 ne bi preuzeo nepotpunu datoteku.
3. Aplikacija bilježi status `POSLANO` i tačno vrijeme slanja u bazi podataka te blokira duplo slanje istog dokumenta dok je obrada u toku.
4. OpenAS2 Partnera A preuzima XML iz `outbox` direktorija, potpisuje i šifrira poruku, šalje je Partneru B i prima sinhroni MDN odgovor.
5. Pozadinski servis (`As2BridgeService`) periodično provjerava direktorije `sent`, `mdn` i `error` Partnera A te `inbox` Partnera B, parsira MDN parametre (`Disposition`, `Original-Message-ID`, `Received-content-MIC`) i ažurira status u `POTVRDJENO_MDN`, `ODBIJENO`, `GRESKA` ili `ISTEKLO`.

## 1.4 Funkcionalni zahtjevi
| Oznaka | Zahtjev | Opis |
|---|---|---|
| **FZ-01** | Evidencija i odabir partnera | Sistem omogućava pregled registrovanih poslovnih partnera i njihovih jedinstvenih AS2 identifikatora (`AS2-From`/`AS2-To`) pri kreiranju dokumenta (u prototipu se inicijalni partneri `PartnerA_OID` i `PartnerB_OID` učitavaju putem `DataInitializer` klase). |
| **FZ-02** | Kreiranje narudžbi i faktura | Korisnik može putem web forme unijeti novu narudžbu ili fakturu (tip, jedinstveni broj, datum, valuta, pošiljalac, primalac) sa dinamičkim stavkama i automatskim izračunom ukupnog iznosa. |
| **FZ-03** | Validacija podataka i XML-a | Sistem provjerava obavezna polja, formate datuma i brojeva, pozitivne količine i cijene, različitost pošiljaoca i primaoca te jedinstvenost broja dokumenta; generisani XML mora proći validaciju prema `dokument.xsd` šemi pri kreiranju i ponovo neposredno prije slanja. |
| **FZ-04** | Atomsko slanje putem AS2 | Korisnik može pokrenuti slanje novog ili postojećeg dokumenta klikom na *Pošalji*. XML se piše u privremeni fajl i atomski premješta u konfigurabilni `outbox` direktorij iz `application.yml`, uz zabranu duplog slanja dokumenta u statusu `POSLANO` ili `POTVRDJENO_MDN`. |
| **FZ-05** | Praćenje statusa i obrada MDN-a | Sistem čuva tačno vrijeme slanja i prati statuse `KREIRANO`, `POSLANO`, `POTVRDJENO_MDN`, `ODBIJENO`, `GRESKA` i `ISTEKLO` na osnovu OpenAS2 direktorija (`sent`, `mdn`, `error`), uz premještanje obrađenih MDN i `error` fajlova u zasebne `processed` direktorije radi sprečavanja duple obrade. |
| **FZ-06** | Pregled detalja, XML-a i historije | Korisnik može pregledati listu dokumenata, detalje svakog dokumenta sa stavkama, generisani XML (uključujući preuzimanje/otvaranje XML-a) te kompletnu historiju pokušaja i MDN podataka. |
| **FZ-07** | Evidencija primljenih dokumenata i filtriranje | Sistem prikazuje zaprimljene XML dokumente iz `inbox` direktorija Partnera B (`/primljeno`) te omogućava filtriranje i statistiku razmjena po statusu, tipu dokumenta, partneru i datumu (`/razmjene`). |
| **FZ-08** | Ponovno slanje nakon greške | Za neuspješno završene razmjene (`GRESKA`, `ODBIJENO`, `ISTEKLO`) omogućeno je ponovno slanje istog dokumenta kao novi pokušaj sa uvećanim brojem pokušaja i novim identifikatorom praćenja. |

## 1.5 Nefunkcionalni zahtjevi
- **Sigurnost i zaštita tajni:** Privatni ključevi, keystore spremišta i certifikati (`.p12`, `.jks`, `.key`, `.pem`, `.cer`), lozinke, lokalne H2 baze podataka i OpenAS2 radni direktoriji ne smiju biti dio Git repozitorija (zaštita putem `.gitignore`).
- **Kriptografski mehanizmi:** Komunikacija između OpenAS2 instanci koristi zasebne PKCS#12 keystore datoteke s testnim RSA ključevima (3072 bita, `SHA256withRSA`), potpisivanje poruka algoritmom SHA-256 i enkripciju algoritmom AES-256.
- **Pouzdanost i idempotentnost:** Predaja fajlova u `outbox` mora biti atomska kako se ne bi obradio djelimično upisan XML, a obrada MDN i `error` datoteka mora biti idempotentna kako se ista potvrda ne bi procesirala više puta.
- **Tehnologije i prenosivost:** Aplikacija se kompajlira na Java 21 bytecode i koristi Spring Boot (`4.2.0`), Spring Data JPA, ugrađenu H2 bazu podataka, Thymeleaf, Bootstrap, Maven Wrapper (`mvnw`) i OpenAS2 (`4.15`). Putanje OpenAS2 direktorija i intervali provjere konfigurišu se putem `application.yml` i varijabli okruženja.
- **Upotrebljivost i dijagnostika:** Interfejs jasno prikazuje vizuelne oznake statusa i razumljive poruke kod neispravnog unosa, ponovljenog broja dokumenta, duplog slanja ili greške u AS2 razmjeni.
- **Kvalitet razvojnog procesa:** Rad se odvija preko zasebnih feature grana i Pull Request pregleda na GitHubu, uz najmanje sedam sadržajnih commitova po članu tima i najmanje jedan sedmično.

## 1.6 Granice i ograničenja prototipa
Prototip demonstrira tehničku razmjenu strukturiranog XML dokumenta između dva testna partnera (`PartnerA_OID` i `PartnerB_OID`):
- **Značenje MDN potvrde:** Pozitivan MDN potvrđuje da je AS2 poruka tehnički primljena i obrađena prema protokolu; ne znači da je primalac poslovno prihvatio narudžbu ili fakturu.
- **Testni certifikati i transport:** Samopotpisani certifikati u razvojnom okruženju služe isključivo za testiranje i ne predstavljaju produkcijski identitet partnera. U trenutnoj fazi lokalna OpenAS2 komunikacija odvija se preko HTTP-a, dok je uvođenje HTTPS/TLS zaštite predviđeno kao naredni korak (ili dokumentovano kao ograničenje demonstracije), a opcija potpisanog MDN-a treba se strože potvrditi kroz sigurnosne dokaze.
- **Pojednostavljen format i pojedinačno slanje:** Umjesto punih EDI/UBL standarda koristi se pojednostavljeni vlastiti XML format (`dokument.xsd`). Zbog pouzdanog uparivanja MDN odgovora u trenutnoj verziji integracije dozvoljena je najviše jedna aktivna razmjena u statusu `POSLANO` istovremeno.

## 1.7 Poslovne koristi i kriteriji uspjeha

Elektronska razmjena smanjuje potrebu za ručnim prepisivanjem narudžbi i faktura. Validacija prije slanja otkriva nepotpune dokumente, dok evidencija pokušaja i MDN potvrda olakšava provjeru tehničkog prijema. Korisnik može pronaći razmjenu prema partneru, datumu, tipu i statusu te ponoviti neuspješno slanje.

U demonstraciji se korist provjerava kreiranjem validnog dokumenta, pregledom XML-a, praćenjem potvrde i pregledom historije nakon ponovnog slanja. Prototip ne mjeri stvarne poslovne uštede i ne potvrđuje poslovno prihvatanje dokumenta.
