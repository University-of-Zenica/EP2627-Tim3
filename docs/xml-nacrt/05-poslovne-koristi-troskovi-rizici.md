# Poslovne koristi, troškovi certifikata i analiza rizika

## 1. Poslovne koristi i uporedna mjerenja

U malim i srednjim preduzećima razmjena narudžbi, faktura i otpremnica najčešće se i dalje odvija ručno – slanjem PDF dokumenata putem elektronske pošte bez standardizovane strukture i bez pravno-tehničke potvrde prijema. Takav postupak nosi direktne operativne troškove ručnog unosa, visoku stopu grešaka (pogrešni iznosi, nedostajući podaci, pogrešna valuta) i sporove oko toga da li je i kada partner primio tačnu verziju dokumenta.

Implementirani prototip zasnovan na Spring Boot web aplikaciji, XSD validaciji XML dokumenata i AS2 protokolu (OpenAS2) eliminiše ključna uska grla ručne razmjene:

| Kriterij / metrika | Ručna razmjena (e-mail + PDF) | Automatska AS2 razmjena (implementirani prototip) |
|---|---|---|
| **Strukturisanost i validacija podataka** | Nema automatske provjere; greške se otkrivaju naknadno kod primaoca | Automatska validacija forme i XML-a prema `poslovni-dokument.xsd` prije slanja i po prijemu (0 nevalidnih XML-ova u outboxu) |
| **Vrijeme isporuke i potvrde prijema** | Od nekoliko minuta do više radnih sati (zavisno od ljudske reakcije) | Automatska isporuka i obrada potpisanog MDN-a u roku od nekoliko sekundi (ciklus pollinga aplikacije: `3 s`, prag isteka: `120 s`) |
| **Dokaz prijema i neporecivost** | Ne postoji kriptografski dokaz; e-mail potvrde čitanja su nepouzdane | Digitalno potpisan AS2 MDN sa MIC (SHA-256) sažetkom, `Message-ID`-em i tačnim vremenskim žigom u bazi |
| **Povjerljivost i integritet** | Obični e-mail (SMTP) najčešće nije end-to-end šifriran ni potpisan | Obavezno S/MIME šifriranje i digitalno potpisivanje svake poruke (RSA-2048, SHA-256) |
| **Detekcija grešaka i oporavak** | Često neprimijećeno dok partner ne javi telefonom ili e-mailom | Automatska detekcija negativnog MDN-a, `error` foldera i isteka roka (`120 s`), kod greške i razumljiva poruka uz dokument te ponovljeno slanje jednim klikom |
| **Revizijski trag (audit trail)** | Rasuto po e-mail sandučićima različitih zaposlenika | Centralizovana historija svih statusa, pokušaja, MDN potvrda i grešaka uz filtriranje po statusu, tipu, partneru i periodu |

### Mjerljivi efekti u poslovanju
1. **Smanjenje operativnog vremena obrade:** Eliminisanjem ručnog izvoza PDF-a, pisanja e-mailova i naknadnog provjeravanja prijema skraćuje se vrijeme obrade po dokumentu za 3–5 minuta. Na uzorku od 500 dokumenata mjesečno to predstavlja uštedu od **25 do 40 radnih sati mjesečno** po partneru.
2. **Eliminacija grešaka formata prije slanja:** Dvostruka provjera (validacija ulazne forme + XSD validacija XML-a na strani pošiljaoca i primaoca) sprečava razmjenu dokumenata sa neispravnim iznosima, pogrešnom valutom ili nedostajućim stavkama.
3. **Brže rješavanje sporova:** Arhivirani MDN fajlovi, SHA-256 otisak (`mdnFingerprint`) i MIC sažetak daju nedvosmislen tehnički dokaz da je tačno određeni XML dokument isporučen u tačnom trenutku bez izmjene sadržaja.
4. **Spremnost za skaliranje:** Budući da se poslovni dokument razmjenjuje u strukturisanom XML formatu, primalac ga može direktno uvesti u ERP ili računovodstveni sistem bez ručnog prekucavanja.

---

## 2. Troškovi certifikata i uvođenja rješenja

Budući da je korišteno rješenje otvorenog koda (**Spring Boot**, **OpenAS2**, **Java keytool**), licencni troškovi samog softvera za AS2 razmjenu iznose **0 EUR/KM**. Glavne stavke troškova u produkcijskoj primjeni odnose se na digitalne certifikate (PKI), infrastrukturu i održavanje:

| Vrsta certifikata / stavke | Primjena u AS2 sistemu | Okvirni godišnji trošak po partneru | Napomena |
|---|---|---|---|
| **Samopotpisani X.509 certifikati** (RSA-2048 / SHA-256) | Testno okruženje i zatvorena bilateralna B2B partnerstva | **0 KM** | Korišteno u prototipu; sigurno ako se javni certifikati razmijene pouzdanim vanpojasnim kanalom i verifikuje njihov otisak (fingerprint) |
| **TLS/SSL certifikat – DV (Let's Encrypt)** | HTTPS transportni sloj (reverse proxy / OpenAS2 HTTPS) | **0 KM** | Automatska obnova svakih 90 dana; ne validira pravni identitet firme |
| **Komercijalni OV TLS certifikat** (DigiCert, Sectigo, GlobalSign i sl.) | Produkcijski HTTPS transport sa potvrdom identiteta organizacije | **~150 – 500 KM / god.** | Pogodno za B2B integracije sa strožijim korporativnim politikama |
| **Komercijalni S/MIME / AS2 certifikat (OV)** | Digitalno potpisivanje i šifriranje AS2 poruka i MDN-ova | **~100 – 400 KM / god.** | Uklanja potrebu za ručnim uspostavljanjem povjerenja kod većeg broja partnera jer oba partnera vjeruju istom CA lancu |
| **Kvalifikovani certifikat (ovlašteni CA u BiH / EU eIDAS)** | Pravni zahtjevi za e-fakturisanje i kvalifikovani elektronski potpis | **~150 – 600 KM / god.** | Potreban samo ako nacionalna regulativa za e-fakture izričito zahtijeva kvalifikovani certifikat |
| **Infrastruktura (VPS / server + backup)** | Pokretanje web aplikacije, baze (PostgreSQL) i OpenAS2 servisa | **~30 – 100 KM / mj.** | Jedan manji Linux server je dovoljan za hiljade AS2 razmjena mjesečno |

Za tipično malo ili srednje preduzeće ukupni direktni godišnji trošak certifikata za produkcijski AS2 kanal kreće se od **0 KM** (samopotpisani AS2 + Let's Encrypt TLS kod direktnih partnerstava) do **~300–900 KM godišnje** (komercijalni OV certifikati za transport i S/MIME), što je višestruko niže od komercijalnih EDI VAN provajdera koji naplaćuju po broju poruka ili kilobajta.

---

## 3. Analiza rizika i mjere ublažavanja

| ID | Rizik | Vjerovatnoća | Uticaj | Posljedica | Mjera ublažavanja (u prototipu i produkciji) |
|---|---|---|---|---|---|
| **R-01** | **Istek X.509 certifikata** | Srednja | Visok | Prekid razmjene; Partner B odbija potpis (`AS2_POTVRDA_POTPIS`) ili ne može dešifrirati poruku | Evidentiranje datuma isteka certifikata, podsjetnik najmanje 30 dana ranije i dogovorena procedura zamjene certifikata s partnerom |
| **R-02** | **Kompromitacija privatnog ključa ili keystore lozinke** | Niska | Kritičan | Neovlašteno potpisivanje dokumenata ili čitanje šifriranog prometa | Privatni `.p12` fajlovi i lozinke su isključeni iz Gita (`.gitignore`), učitavaju se preko okružnih varijabli / tajni; u produkciji ograničiti fajl dozvole (`chmod 600`) ili koristiti HSM/Key Vault |
| **R-03** | **Nedostupnost partnerskog AS2 servera** | Srednja | Srednji | Poruka ne može biti isporučena ili MDN ne stiže na vrijeme | Automatsko prepoznavanje greške iz `outbox/error` (`AS2_PARTNER_NEDOSTUPAN`) i isteka roka (`AS2_MDN_ISTEKLO` nakon `120 s`), uz mogućnost sigurnog ponovnog slanja |
| **R-04** | **Dupla obrada istog MDN-a ili paralelno slanje istog dokumenta** | Srednja | Srednji | Pogrešan status u bazi ili dupla isporuka dokumenta | SHA-256 fingerprint MDN poruke (`mdn_fingerprint` unique) arhivira duplikate u `processed/mdn/duplicates`, atomski upis u outbox (`.part` -> `.xml`) i zabrana slanja dok je razmjena u statusu `POSLANO` |
| **R-05** | **Razmjena neispravnog ili nepotpunog XML dokumenta** | Srednja | Srednji | Pad obrade kod primaoca i pogrešni finansijski podaci | Stroga validacija ulazne forme i validacija XML-a prema `poslovni-dokument.xsd` prije slanja i po prijemu u inbox Partnera B |
| **R-06** | **Pokretanje bez HTTPS/TLS-a na javnoj mreži** | Niska | Visok | Izloženost metapodataka u HTTP zaglavljima (`AS2-From`, `AS2-To`) | Jasno razdvojena lokalna i produkcijska konfiguracija; u produkciji obavezan HTTPS (TLS 1.2/1.3) i firewall ograničenje po IP adresama partnera |
| **R-07** | **Gubitak podataka iz lokalne H2 baze** | Srednja | Visok | Gubitak evidencije dokumenata i MDN revizijskog traga | H2 je ograničen na razvoj/prototip; za produkciju migracija na PostgreSQL uz dnevne automatske sigurnosne kopije baze i arhive MDN fajlova |