# Sigurna razmjena narudžbi i faktura

Java web aplikacija za evidenciju poslovnih dokumenata i razmjenu preko AS2 protokola. Ciljna integracija koristi OpenAS2; trenutno dostupni dio repozitorija sadrži Spring Boot početnu aplikaciju, H2/JPA i pregled evidencije razmjena.

## Projektni tim

- **Anes Kubat** (predstavnik tima)
- **Inas Karahmet**
- **Lamija Mehić**

## Arhitektura

- Java i Spring Boot aplikacija pruža web interfejs preko Thymeleaf predložaka.
- Spring Data JPA čuva dokumente, partnere i pokušaje razmjene u H2 bazi.
- OpenAS2 instance A i B služe za AS2 transport; lokalna konfiguracija i ručni prototip opisani su u [`openas2-setup/README.md`](openas2-setup/README.md).
- Pregled razmjena je dostupan na `/razmjene`; filteri obuhvataju status, tip dokumenta, partnera i datum slanja.

## Verzije i pokretanje aplikacije

Projekat je podešen na Java 21 i Spring Boot 4.2.0 u `pom.xml`. Koristite kompatibilni JDK i Maven Wrapper:

```powershell
./mvnw.cmd spring-boot:run
```

Na Linuxu/macOS-u:

```sh
./mvnw spring-boot:run
```

Otvorite `http://localhost:8080/` ili `http://localhost:8080/razmjene`. H2 konzola, ako je uključena konfiguracijom, dostupna je na `http://localhost:8080/h2-console`.

## OpenAS2 demo

Repozitorij sadrži primjere partnerstva bez lozinki i dokumentovan ručni prototip. Za preduslove, portove, lokalne putanje, pokretanje instanci i test Partner A → Partner B pogledati [`openas2-setup/README.md`](openas2-setup/README.md). Privatne ključeve, keystore fajlove i lozinke pripremiti lokalno i nikad ih ne commitovati.

Trenutni OpenAS2 demo je ručni i izolovan od web aplikacije: XML se kopira u outbox, a prijem i MDN se provjeravaju u folderima i logovima. Aplikacijski bridge koji bi automatski obrađivao te foldere još nije implementiran.

Za ponovnu demonstraciju koristiti novi jedinstveni naziv/ID poruke i očistiti prethodne testne fajlove iz lokalnih outbox/inbox/MDN foldera prema uputama u OpenAS2 README-u. Automatizovanu reset skriptu još treba dodati.

## Uobičajeni problemi

- **Aplikacija se ne pokreće:** provjeriti aktivni JDK (`java -version`) i Maven Wrapper.
- **Port 8080 je zauzet:** osloboditi port ili postaviti `server.port` u lokalnoj konfiguraciji.
- **Razmjene su prazne:** H2 baza je nova i početni podaci još nisu dodani; pregled prikazuje zapise koji postoje u bazi.
- **OpenAS2 veza nije dostupna:** provjeriti da su obje instance pokrenute, AS2 ID-jevi i certifikati usklađeni, te da su outbox/inbox putanje dostupne; pogledati troubleshooting u OpenAS2 README-u.

## Dokumentacija

- [Plan testiranja i evidencija rezultata](docs/03-testiranje-evaluacija.md)
