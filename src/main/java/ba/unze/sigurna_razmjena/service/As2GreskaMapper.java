package ba.unze.sigurna_razmjena.service;

import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class As2GreskaMapper {

    public record GreskaInfo(String kod, String opis) {}

    public boolean jePozitivanMdnDisposition(String disposition) {
        if (disposition == null || disposition.isBlank()) {
            return false;
        }
        String lower = disposition.toLowerCase(Locale.ROOT);
        return lower.contains("processed")
                && !lower.contains("processed/error")
                && !lower.contains("failed");
    }

    public GreskaInfo mapirajNegativanMdn(String disposition, String rawBody) {
        String tekst = ((disposition == null ? "" : disposition) + " "
                + (rawBody == null ? "" : rawBody)).toLowerCase(Locale.ROOT);

        if (tekst.contains("authentication-failed")
                || tekst.contains("signature")
                || tekst.contains("certificate")
                || tekst.contains("signer")) {
            return new GreskaInfo(
                    "AS2_POTVRDA_POTPIS",
                    "Provjera digitalnog potpisa ili certifikata pošiljaoca nije uspjela. "
                            + "Provjerite da li Partner B ima važeći javni certifikat Partnera A."
            );
        }

        if (tekst.contains("decryption-failed") || tekst.contains("decrypt")) {
            return new GreskaInfo(
                    "AS2_DEKRIPCIJA",
                    "Primalac nije uspio dešifrirati poruku. "
                            + "Provjerite da li Partner A šifrira poruku ispravnim javnim certifikatom Partnera B."
            );
        }

        if (tekst.contains("integrity-check-failed") || tekst.contains("mic")) {
            return new GreskaInfo(
                    "AS2_INTEGRITET",
                    "Provjera integriteta poruke (MIC sažetak) nije uspjela. "
                            + "Sadržaj poruke je izmijenjen ili oštećen tokom prenosa."
            );
        }

        if (tekst.contains("insufficient-message-security") || tekst.contains("unsigned")) {
            return new GreskaInfo(
                    "AS2_NEDOVOLJNA_SIGURNOST",
                    "Poruka ne ispunjava sigurnosne zahtjeve primaoca (zahtijevan je digitalni potpis i/ili šifriranje)."
            );
        }

        if (tekst.contains("partnership")
                || tekst.contains("unknown")
                || tekst.contains("as2-from")
                || tekst.contains("as2-to")
                || tekst.contains("as2_id")
                || tekst.contains("partner")) {
            return new GreskaInfo(
                    "AS2_NEPOZNAT_PARTNER",
                    "Primalac ne prepoznaje AS2 identifikator ili partnerstvo nije ispravno konfigurisano."
            );
        }

        if (tekst.contains("unexpected-processing-error")) {
            return new GreskaInfo(
                    "AS2_OBRADA_PRIMAOCA",
                    "Došlo je do greške pri obradi poruke kod Partnera B. Provjerite OpenAS2 logove primaoca."
            );
        }

        String dispClean = (disposition == null || disposition.isBlank()) ? "nepoznat razlog" : disposition.trim();
        return new GreskaInfo(
                "AS2_MDN_ODBIJENO",
                "Partner B je odbio poruku i vratio negativnu MDN potvrdu (" + skrati(dispClean, 200) + ")."
        );
    }

    public GreskaInfo mapirajErrorFolder(String rawBody, String fileName) {
        if (rawBody == null || rawBody.isBlank()) {
            return new GreskaInfo(
                    "AS2_ERROR_FOLDER",
                    "OpenAS2 nije uspio isporučiti poruku i premjestio je fajl u error folder. "
                            + "Provjerite dostupnost Partnera B i OpenAS2 logove."
            );
        }

        String trimmed = rawBody.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);

        if (lower.contains("connection refused")
                || lower.contains("connectexception")
                || lower.contains("timed out")
                || lower.contains("timeout")
                || lower.contains("unknownhost")
                || lower.contains("no route to host")) {
            return new GreskaInfo(
                    "AS2_PARTNER_NEDOSTUPAN",
                    "Partner B nije dostupan (veza je odbijena ili istekla). "
                            + "Provjerite da li je OpenAS2 instanca Partnera B pokrenuta na portu 10081."
            );
        }

        if (lower.contains("certificate")
                || lower.contains("keystore")
                || lower.contains("signature")
                || lower.contains("decrypt")
                || lower.contains("certpath")
                || lower.contains("invalidkey")
                || lower.contains("cms")) {
            return new GreskaInfo(
                    "AS2_CERTIFIKAT_GRESKA",
                    "Greška u certifikatu ili ključu tokom AS2 obrade. "
                            + "Provjerite PKCS#12 keystore i razmijenjene javne certifikate oba partnera."
            );
        }

        if (lower.contains("partnership")
                || lower.contains("partner not found")
                || lower.contains("as2_id")
                || lower.contains("invalid partner")
                || lower.contains("unknown partner")) {
            return new GreskaInfo(
                    "AS2_NEPOZNAT_PARTNER",
                    "Nepoznat AS2 partner ili neispravna konfiguracija partnerstva u OpenAS2 (partnerships.xml)."
            );
        }

        // OpenAS2 poller najčešće premješta sam XML dokument u outbox/error bez opisa greške u fajlu
        if (trimmed.startsWith("<")) {
            return new GreskaInfo(
                    "AS2_SLANJE_NEUSPJESNO",
                    "OpenAS2 nije uspio isporučiti dokument '" + fileName + "' i premjestio ga je u error folder. "
                            + "Provjerite da li je Partner B pokrenut te jesu li certifikati i partnerships.xml usklađeni."
            );
        }

        return new GreskaInfo(
                "AS2_TEHNICKA_GRESKA",
                "OpenAS2 je prijavio tehničku grešku: " + skrati(trimmed, 400)
        );
    }

    public GreskaInfo mapirajIstekMdn(long timeoutSeconds) {
        return new GreskaInfo(
                "AS2_MDN_ISTEKLO",
                "MDN potvrda prijema nije stigla u predviđenom roku (" + timeoutSeconds + " s). "
                        + "Provjerite da li je Partner B pokrenut i dostupan."
        );
    }

    private String skrati(String text, int maxLen) {
        String clean = text.replaceAll("\\s+", " ").trim();
        return clean.length() <= maxLen ? clean : clean.substring(0, maxLen) + "...";
    }
}