# OpenAS2 lokalni setup

Setup podiže dvije lokalne OpenAS2 4.15 instance za razvojni test. Potrebni su JDK (sa `keytool`), OpenAS2 raspakovan u dva odvojena foldera i slobodni portovi 10080–10083. Instance koriste HTTP, ne TLS; ne izlagati ih internetu.

## Postavljanje

U PowerShellu iz korijena repozitorija pokrenuti skriptu za A i B. Pri prvom pokretanju unesite testnu lozinku (istu za obje instance). Ponovite A na kraju da obje instance uvezu javni certifikat partnera.

```powershell
./openas2-setup/setup.ps1 -Partner A -OpenAS2Home C:/OpenAS2/PartnerA
./openas2-setup/setup.ps1 -Partner B -OpenAS2Home C:/OpenAS2/PartnerB
./openas2-setup/setup.ps1 -Partner A -OpenAS2Home C:/OpenAS2/PartnerA
```

Isti koraci na Linux/macOS:

```sh
bash ./openas2-setup/setup.sh A /opt/openas2/PartnerA
bash ./openas2-setup/setup.sh B /opt/openas2/PartnerB
bash ./openas2-setup/setup.sh A /opt/openas2/PartnerA
```

Skripta napravi PKCS12 testni certifikat ako ne postoji, razmijeni samo javne certifikate, kopira konfiguracije u `config/` instalacije i upiše unesenu lozinku u lokalni `config.xml`. Prvi put pokrenuti A, zatim B, kako bi obje instance mogle razmijeniti certifikate. Za razmjenu iz drugog računara certifikate treba razmijeniti sigurnim kanalom i prilagoditi `as2_url` u `partnerships.xml`.

Skripte očekuju strukturu instalacije sa `bin/` i `lib/`. Za pokretanje otvoriti po jedan terminal:

```powershell
./openas2-setup/start.ps1 -OpenAS2Home C:/OpenAS2/PartnerA
./openas2-setup/start.ps1 -OpenAS2Home C:/OpenAS2/PartnerB
```

```sh
bash ./openas2-setup/start.sh /opt/openas2/PartnerA
bash ./openas2-setup/start.sh /opt/openas2/PartnerB
```

## Konfiguracija i provjera

| Postavka | Partner A | Partner B |
|---|---:|---:|
| AS2 ID / key alias | `PartnerA_OID` / `partnera` | `PartnerB_OID` / `partnerb` |
| AS2 HTTP | 10080 | 10081 |
| MDN HTTP | 10082 | 10083 |
| Tracking DB TCP | isključen | isključen |

`partner-a/` i `partner-b/` sadrže verzionisane primjere. Instalacijska skripta kopira `config.xml.example` i `partnerships.xml.example` kao aktivne lokalne konfiguracije. Outbox je `data/outbox/<receiver AS2 ID>`, inbox i MDN su ispod `data/<sender ID>-<receiver ID>/`. Za dokaz razmjene pratiti MDN polje `Disposition`, `Original-Message-ID` i `Received-content-MIC`; pozitivan MDN znači tehnički prijem, ne poslovno odobrenje.

Razmjena poruke koristi SHA-256 potpis i AES-256 šifriranje podešene u `partnerships.xml`. Potpisana MDN potvrda je tražena kao opcionalna u predlošku, da bi lokalni prototip ostao kompatibilan; potvrditi stvarnu provjeru u OpenAS2 logu. HTTP je samo za lokalni test. TLS zahtijeva certifikat za serverski endpoint i odgovarajuću HTTPS konfiguraciju; nije uključen ovim skriptama.

Privatni ključevi, keystore, lokalni `config.xml` i `partnerships.xml` su ignorisani u Git-u. Primjeri nemaju stvarne lozinke. Koristiti samo testne certifikate i podatke.
