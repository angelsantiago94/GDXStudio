package com.gdxstudio.plugin.map;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Documento TMX editado como árbol DOM (decisión 1.2): al guardar se
 * serializa el mismo árbol, así que propiedades, capas, objetos y elementos
 * que el editor no entienda se conservan. Solo ortogonal.
 */
public final class TmxDocument {
    private final Document document;
    private final Path source;

    private TmxDocument(Document document, Path source) {
        this.document = document;
        this.source = source;
    }

    public static TmxDocument load(Path file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        Document document = factory.newDocumentBuilder().parse(file.toFile());
        return new TmxDocument(document, file);
    }

    public static TmxDocument parse(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        Document document = factory.newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        return new TmxDocument(document, null);
    }

    public Document document() {
        return document;
    }

    public Path source() {
        return source;
    }

    public String attribute(String name) {
        return document.getDocumentElement().getAttribute(name);
    }

    public int width() {
        return Integer.parseInt(attribute("width"));
    }

    public int height() {
        return Integer.parseInt(attribute("height"));
    }

    public int tileWidth() {
        return Integer.parseInt(attribute("tilewidth"));
    }

    public int tileHeight() {
        return Integer.parseInt(attribute("tileheight"));
    }

    /** Capas de tiles en orden de dibujo. */
    public List<Element> tileLayers() {
        return children(document.getDocumentElement(), "layer");
    }

    /** Capas de objetos en orden de dibujo. */
    public List<Element> objectLayers() {
        return children(document.getDocumentElement(), "objectgroup");
    }

    /** Tilesets declarados (externos con {@code source}, o incrustados). */
    public List<Element> tilesets() {
        return children(document.getDocumentElement(), "tileset");
    }

    public static List<Element> children(Element parent, String name) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++)
            if (nodes.item(i).getNodeType() == Node.ELEMENT_NODE
                    && name.equals(((Element) nodes.item(i)).getTagName()))
                result.add((Element) nodes.item(i));
        return result;
    }

    /** Lee el gid en (x, y) de la capa indicada (0 = vacío). */
    public int getTile(Element layer, int x, int y) {
        int[] gids = readGids(layer);
        return gids[y * Integer.parseInt(layer.getAttribute("width")) + x];
    }

    /** Escribe un gid y re-serializa la capa en su misma codificación. */
    public void setTile(Element layer, int x, int y, int gid) {
        int width = Integer.parseInt(layer.getAttribute("width"));
        int[] gids = readGids(layer);
        gids[y * width + x] = gid;
        writeGids(layer, gids);
    }

    /** Todos los gids de la capa en orden fila por fila. */
    public int[] gids(Element layer) {
        return readGids(layer);
    }

    private static Element dataOf(Element layer) {
        for (Element child : children(layer, "data")) return child;
        throw new IllegalStateException("La capa '" + layer.getAttribute("name") + "' no tiene <data>");
    }

    private static int[] readGids(Element layer) {
        Element data = dataOf(layer);
        int width = Integer.parseInt(layer.getAttribute("width"));
        int height = Integer.parseInt(layer.getAttribute("height"));
        String encoding = data.getAttribute("encoding");
        if ("csv".equals(encoding)) {
            String[] parts = data.getTextContent().trim().split(",");
            int[] gids = new int[parts.length];
            for (int i = 0; i < parts.length; i++) gids[i] = Integer.parseInt(parts[i].trim());
            return gids;
        }
        if ("xml".equals(encoding)) {
            List<Element> tiles = children(data, "tile");
            int[] gids = new int[tiles.size()];
            for (int i = 0; i < tiles.size(); i++)
                gids[i] = Integer.parseInt(tiles.get(i).getAttribute("gid"));
            return gids;
        }
        if ("base64".equals(encoding)) {
            byte[] raw = Base64.getDecoder().decode(data.getTextContent().replaceAll("\\s", ""));
            if ("zlib".equals(data.getAttribute("compression"))) raw = inflate(raw);
            int[] gids = new int[width * height];
            for (int i = 0; i < gids.length && i * 4 + 3 < raw.length; i++)
                gids[i] = (raw[i * 4] & 0xFF) | ((raw[i * 4 + 1] & 0xFF) << 8)
                        | ((raw[i * 4 + 2] & 0xFF) << 16) | ((raw[i * 4 + 3] & 0xFF) << 24);
            return gids;
        }
        throw new IllegalStateException("Codificación de capa no soportada: '" + encoding + "'");
    }

    private static void writeGids(Element layer, int[] gids) {
        Element data = dataOf(layer);
        String encoding = data.getAttribute("encoding");
        if ("csv".equals(encoding)) {
            StringBuilder out = new StringBuilder();
            int width = Integer.parseInt(layer.getAttribute("width"));
            for (int i = 0; i < gids.length; i++) {
                if (i > 0) out.append(i % width == 0 ? ",\n" : ",");
                out.append(gids[i]);
            }
            setText(data, out.toString());
        } else if ("xml".equals(encoding)) {
            while (data.hasChildNodes()) data.removeChild(data.getFirstChild());
            for (int gid : gids) {
                Element tile = data.getOwnerDocument().createElement("tile");
                tile.setAttribute("gid", Integer.toString(gid));
                data.appendChild(tile);
            }
        } else if ("base64".equals(encoding)) {
            byte[] raw = new byte[gids.length * 4];
            for (int i = 0; i < gids.length; i++) {
                raw[i * 4] = (byte) gids[i];
                raw[i * 4 + 1] = (byte) (gids[i] >> 8);
                raw[i * 4 + 2] = (byte) (gids[i] >> 16);
                raw[i * 4 + 3] = (byte) (gids[i] >> 24);
            }
            if ("zlib".equals(data.getAttribute("compression"))) raw = deflate(raw);
            setText(data, Base64.getEncoder().encodeToString(raw));
        } else {
            throw new IllegalStateException("Codificación de capa no soportada: '" + encoding + "'");
        }
    }

    private static void setText(Element element, String text) {
        while (element.hasChildNodes()) element.removeChild(element.getFirstChild());
        element.appendChild(element.getOwnerDocument().createTextNode(text));
    }

    private static byte[] inflate(byte[] input) throws RuntimeException {
        Inflater inflater = new Inflater();
        inflater.setInput(input);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        try {
            while (!inflater.finished()) {
                int read = inflater.inflate(buffer);
                if (read == 0 && inflater.needsInput()) break;
                out.write(buffer, 0, read);
            }
        } catch (DataFormatException e) {
            throw new IllegalStateException("base64/zlib corrupto", e);
        }
        inflater.end();
        return out.toByteArray();
    }

    private static byte[] deflate(byte[] input) {
        Deflater deflater = new Deflater();
        deflater.setInput(input);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        while (!deflater.finished()) {
            int written = deflater.deflate(buffer);
            out.write(buffer, 0, written);
        }
        deflater.end();
        return out.toByteArray();
    }

    /** Guarda el árbol tal cual en el fichero de origen (o en {@code target}). */
    public void save() throws Exception {
        save(source);
    }

    public void save(Path target) throws Exception {
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        transformer.setOutputProperty(OutputKeys.STANDALONE, "yes");
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        try (var out = Files.newOutputStream(temp)) {
            transformer.transform(new DOMSource(document), new StreamResult(out));
        }
        Files.move(temp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /** Añade un objeto a una capa de objetos y devuelve el elemento creado. */
    public static Element addObject(Element group, int tileWidth, int tileHeight,
                                    int tileX, int tileY, java.util.Map<String, String> properties) {
        Element object = group.getOwnerDocument().createElement("object");
        object.setAttribute("id", Integer.toString(nextObjectId(group)));
        object.setAttribute("x", Integer.toString(tileX * tileWidth));
        object.setAttribute("y", Integer.toString(tileY * tileHeight));
        object.setAttribute("width", Integer.toString(tileWidth));
        object.setAttribute("height", Integer.toString(tileHeight));
        if (!properties.isEmpty()) {
            Element props = group.getOwnerDocument().createElement("properties");
            for (java.util.Map.Entry<String, String> entry : properties.entrySet()) {
                Element property = group.getOwnerDocument().createElement("property");
                property.setAttribute("name", entry.getKey());
                property.setAttribute("value", entry.getValue());
                props.appendChild(property);
            }
            object.appendChild(props);
        }
        group.appendChild(object);
        return object;
    }

    private static int nextObjectId(Element group) {
        int max = 0;
        for (Element object : children(group, "object"))
            max = Math.max(max, Integer.parseInt(object.getAttribute("id")));
        return max + 1;
    }

    /** Propiedades de un elemento como mapa (nombre → valor). */
    public static Map<String, String> properties(Element element) {
        Map<String, String> result = new LinkedHashMap<>();
        for (Element child : children(element, "properties"))
            for (Element property : children(child, "property"))
                result.put(property.getAttribute("name"), property.getAttribute("value"));
        return result;
    }

    /** Valor de una propiedad de un tile del tileset (id local), o null. */
    public static String tileProperty(Element tileset, int localId, String name) {
        for (Element tile : children(tileset, "tile"))
            if (Integer.parseInt(tile.getAttribute("id")) == localId)
                return properties(tile).get(name);
        return null;
    }

    /** Establece una propiedad de un tile del tileset, creando los nodos si faltan. */
    public static void setTileProperty(Element tileset, int localId, String name, String value) {
        Element tile = null;
        for (Element candidate : children(tileset, "tile"))
            if (Integer.parseInt(candidate.getAttribute("id")) == localId) tile = candidate;
        if (tile == null) {
            tile = tileset.getOwnerDocument().createElement("tile");
            tile.setAttribute("id", Integer.toString(localId));
            tileset.appendChild(tile);
        }
        Element properties = null;
        for (Element child : children(tile, "properties")) properties = child;
        if (properties == null) {
            properties = tile.getOwnerDocument().createElement("properties");
            tile.appendChild(properties);
        }
        Element property = null;
        for (Element candidate : children(properties, "property"))
            if (name.equals(candidate.getAttribute("name"))) property = candidate;
        if (property == null) {
            property = properties.getOwnerDocument().createElement("property");
            property.setAttribute("name", name);
            properties.appendChild(property);
        }
        property.setAttribute("value", value);
    }

    public void closeQuietly() {
        // Sin recursos abiertos: el DOM vive en memoria.
    }
}
