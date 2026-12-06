package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.Stavka;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

@Service
public class XmlDokumentService {

    private static final String XSD_PUTANJA = "/xsd/dokument.xsd";
    private final Schema schema;

    public XmlDokumentService() {
        this.schema = ucitajXsdSemu();
    }

    private Schema ucitajXsdSemu() {
        try {
            URL xsdUrl = XmlDokumentService.class.getResource(XSD_PUTANJA);
            if (xsdUrl == null) {
                throw new IllegalStateException("XSD šema nije pronađena na putanji: " + XSD_PUTANJA);
            }
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            schemaFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            return schemaFactory.newSchema(xsdUrl);
        } catch (SAXException ex) {
            throw new IllegalStateException("Greška pri učitavanju XSD šeme: " + ex.getMessage(), ex);
        }
    }

    public String generisiXml(Dokument dokument) {
        if (dokument == null) {
            throw new IllegalArgumentException("Dokument ne smije biti null.");
        }
        dokument.izracunajUkupanIznos();

        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder builder = dbf.newDocumentBuilder();
            Document xmlDoc = builder.newDocument();
            xmlDoc.setXmlStandalone(true);

            Element root = xmlDoc.createElement("Dokument");
            root.setAttribute("tip", dokument.getTip().name());
            xmlDoc.appendChild(root);

            Element zaglavlje = xmlDoc.createElement("Zaglavlje");
            dodajElement(xmlDoc, zaglavlje, "BrojDokumenta", dokument.getBrojDokumenta());
            dodajElement(xmlDoc, zaglavlje, "DatumDokumenta",
                    dokument.getDatumDokumenta().format(DateTimeFormatter.ISO_LOCAL_DATE));
            dodajElement(xmlDoc, zaglavlje, "Valuta", dokument.getValuta());
            root.appendChild(zaglavlje);

            root.appendChild(kreirajPartnerElement(xmlDoc, "Posiljalac", dokument.getPosiljalac()));
            root.appendChild(kreirajPartnerElement(xmlDoc, "Primalac", dokument.getPrimalac()));

            Element stavkeEl = xmlDoc.createElement("Stavke");
            for (Stavka stavka : dokument.getStavke()) {
                Element stavkaEl = xmlDoc.createElement("Stavka");
                dodajElement(xmlDoc, stavkaEl, "Naziv", stavka.getNaziv());
                dodajElement(xmlDoc, stavkaEl, "Kolicina", String.valueOf(stavka.getKolicina()));
                dodajElement(xmlDoc, stavkaEl, "JedinicnaCijena", formatirajIznos(stavka.getJedinicnaCijena()));
                dodajElement(xmlDoc, stavkaEl, "Ukupno", formatirajIznos(stavka.getUkupnaCijena()));
                stavkeEl.appendChild(stavkaEl);
            }
            root.appendChild(stavkeEl);

            dodajElement(xmlDoc, root, "UkupanIznos", formatirajIznos(dokument.getUkupanIznos()));

            TransformerFactory tf = TransformerFactory.newInstance();
            tf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");

            Transformer transformer = tf.newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");

            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(xmlDoc), new StreamResult(writer));
            return writer.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Greška pri generisanju XML dokumenta: " + ex.getMessage(), ex);
        }
    }

    public void validirajXml(String xmlSadrzaj) {
        if (xmlSadrzaj == null || xmlSadrzaj.isBlank()) {
            throw new XmlValidacijaException("XML sadržaj je prazan.", List.of("XML sadržaj je prazan."));
        }

        List<String> greske = new ArrayList<>();
        try {
            Validator validator = schema.newValidator();
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validator.setErrorHandler(new ErrorHandler() {
                @Override
                public void warning(SAXParseException e) {
                    // upozorenja ne obaraju validaciju
                }

                @Override
                public void error(SAXParseException e) {
                    greske.add(formatirajSaxGresku(e));
                }

                @Override
                public void fatalError(SAXParseException e) throws SAXException {
                    greske.add(formatirajSaxGresku(e));
                    throw e;
                }
            });

            validator.validate(new StreamSource(new StringReader(xmlSadrzaj)));
        } catch (SAXException | IOException ex) {
            if (greske.isEmpty()) {
                greske.add(ex.getMessage());
            }
            throw new XmlValidacijaException(
                    "XML ne zadovoljava XSD šemu: " + String.join("; ", greske), greske);
        }

        if (!greske.isEmpty()) {
            throw new XmlValidacijaException(
                    "XML ne zadovoljava XSD šemu: " + String.join("; ", greske), greske);
        }
    }

    public boolean jeValidanXml(String xmlSadrzaj) {
        try {
            validirajXml(xmlSadrzaj);
            return true;
        } catch (XmlValidacijaException ex) {
            return false;
        }
    }

    public String generisiIValidirajXml(Dokument dokument) {
        String xml = generisiXml(dokument);
        validirajXml(xml);
        return xml;
    }

    private Element kreirajPartnerElement(Document xmlDoc, String nazivElementa, Partner partner) {
        Element partnerEl = xmlDoc.createElement(nazivElementa);
        dodajElement(xmlDoc, partnerEl, "As2Id", partner.getAs2Id());
        dodajElement(xmlDoc, partnerEl, "Naziv", partner.getNaziv());
        return partnerEl;
    }

    private void dodajElement(Document xmlDoc, Element roditelj, String naziv, String vrijednost) {
        Element el = xmlDoc.createElement(naziv);
        el.setTextContent(vrijednost != null ? vrijednost : "");
        roditelj.appendChild(el);
    }

    private String formatirajIznos(BigDecimal iznos) {
        return (iznos == null ? BigDecimal.ZERO : iznos)
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private String formatirajSaxGresku(SAXParseException e) {
        return String.format("Linija %d, kolona %d: %s",
                e.getLineNumber(), e.getColumnNumber(), e.getMessage());
    }
}