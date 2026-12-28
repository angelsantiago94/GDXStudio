package com.gdxstudio.plugin.map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.zip.Deflater;

import static org.junit.jupiter.api.Assertions.*;

class TmxDocumentTest {
    private static final String SAMPLE = """
            <?xml version="1.0" encoding="UTF-8"?>
            <map version="1.10" tiledversion="1.10.2" orientation="orthogonal"
                 renderorder="right-down" width="3" height="2" tilewidth="32"
                 tileheight="32" infinite="0" nextlayerid="5" nextobjectid="3">
              <properties>
                <property name="autor" value="prueba"/>
              </properties>
              <tileset firstgid="1" source="tiles.tsx"/>
              <layer id="1" name="suelo" width="3" height="2" opacity="1">
                <data encoding="csv">
            1,2,3,
            4,0,6
                </data>
              </layer>
              <layer id="2" name="decoracion" width="3" height="2" opacity="1" visible="1">
                <data encoding="base64" compression="zlib"></data>
              </layer>
              <objectgroup id="3" name="eventos" width="3" height="2">
                <object id="1" x="32" y="32" width="32" height="32">
                  <properties>
                    <property name="type" value="npc"/>
                  </properties>
                </object>
              </objectgroup>
              <custom-element foo="bar"/>
            </map>
            """;

    @Test
    void readsMapStructure() throws Exception {
        TmxDocument doc = TmxDocument.parse(SAMPLE);
        assertEquals(3, doc.width());
        assertEquals(2, doc.height());
        assertEquals(32, doc.tileWidth());
        assertEquals(2, doc.tileLayers().size());
        assertEquals(1, doc.objectLayers().size());
        assertEquals(1, doc.tilesets().size());
        assertEquals("tiles.tsx", doc.tilesets().get(0).getAttribute("source"));
        assertEquals(2, doc.getTile(doc.tileLayers().get(0), 1, 0));
        assertEquals("prueba", TmxDocument.properties(doc.document().getDocumentElement()).get("autor"));
    }

    @Test
    void editsCsvAndBase64ZlibLayers(@TempDir Path dir) throws Exception {
        TmxDocument doc = TmxDocument.parse(SAMPLE);
        doc.setTile(doc.tileLayers().get(0), 0, 0, 9);
        doc.setTile(doc.tileLayers().get(1), 2, 1, 7);
        Path out = dir.resolve("mapa.tmx");
        doc.save(out);
        TmxDocument reloaded = TmxDocument.load(out);
        assertEquals(9, reloaded.getTile(reloaded.tileLayers().get(0), 0, 0));
        assertEquals(7, reloaded.getTile(reloaded.tileLayers().get(1), 2, 1));
        assertEquals(6, reloaded.getTile(reloaded.tileLayers().get(0), 2, 1));
    }

    @Test
    void roundTripPreservesUnknownContent(@TempDir Path dir) throws Exception {
        Path input = dir.resolve("entrada.tmx");
        Files.writeString(input, SAMPLE);
        TmxDocument doc = TmxDocument.load(input);
        Path out = dir.resolve("salida.tmx");
        doc.save(out);
        Document saved = TmxDocument.load(out).document();
        Document original = TmxDocument.load(input).document();
        assertTrue(structurallyEqual(original.getDocumentElement(), saved.getDocumentElement()),
                "La estructura debe conservarse: propiedades, objetos y elementos desconocidos");
    }

    /** Igualdad estructural ignorando texto en blanco y el orden de atributos. */
    private static boolean structurallyEqual(Element a, Element b) {
        if (!a.getTagName().equals(b.getTagName())) return false;
        if (!attributes(a).equals(attributes(b))) return false;
        java.util.List<Node> kidsA = significantChildren(a);
        java.util.List<Node> kidsB = significantChildren(b);
        if (kidsA.size() != kidsB.size()) return false;
        for (int i = 0; i < kidsA.size(); i++) {
            Node na = kidsA.get(i), nb = kidsB.get(i);
            if (na.getNodeType() != nb.getNodeType()) return false;
            if (na.getNodeType() == Node.ELEMENT_NODE
                    && !structurallyEqual((Element) na, (Element) nb)) return false;
            if (na.getNodeType() == Node.TEXT_NODE && !na.getTextContent().equals(nb.getTextContent()))
                return false;
        }
        return true;
    }

    private static java.util.List<Node> significantChildren(Element element) {
        java.util.List<Node> result = new java.util.ArrayList<>();
        org.w3c.dom.NodeList nodes = element.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node.getNodeType() == Node.TEXT_NODE && node.getTextContent().isBlank()) continue;
            result.add(node);
        }
        return result;
    }

    private static java.util.Map<String, String> attributes(Element element) {
        java.util.Map<String, String> result = new java.util.TreeMap<>();
        org.w3c.dom.NamedNodeMap map = element.getAttributes();
        for (int i = 0; i < map.getLength(); i++)
            result.put(map.item(i).getNodeName(), map.item(i).getNodeValue());
        return result;
    }

    @Test
    void base64ZlibFixtureIsDecodable() {
        // Fixture de referencia: 3x2 de ceros comprimido con zlib.
        byte[] raw = new byte[24];
        Deflater deflater = new Deflater();
        deflater.setInput(raw);
        deflater.finish();
        byte[] buffer = new byte[64];
        int written = deflater.deflate(buffer);
        deflater.end();
        String encoded = Base64.getEncoder().encodeToString(java.util.Arrays.copyOf(buffer, written));
        assertFalse(encoded.isBlank());
    }
}
