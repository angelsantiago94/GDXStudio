package com.gdxstudio.plugin.map;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Imagen de un tileset (externo .tsx o incrustado) y su rejilla de tiles. */
public final class TilesetImage {
    public final Element tileset;
    public final BufferedImage image;
    public final int firstGid;
    public final int tileWidth;
    public final int tileHeight;
    public final int margin;
    public final int spacing;
    public final int columns;
    public final int tileCount;

    private TilesetImage(Element tileset, BufferedImage image) {
        this.tileset = tileset;
        this.image = image;
        this.firstGid = Integer.parseInt(tileset.getAttribute("firstgid"));
        this.tileWidth = Integer.parseInt(tileset.getAttribute("tilewidth"));
        this.tileHeight = Integer.parseInt(tileset.getAttribute("tileheight"));
        this.margin = Integer.parseInt(tileset.getAttribute("margin").isEmpty()
                ? "0" : tileset.getAttribute("margin"));
        this.spacing = Integer.parseInt(tileset.getAttribute("spacing").isEmpty()
                ? "0" : tileset.getAttribute("spacing"));
        this.columns = Math.max(1, (image.getWidth() - margin * 2 + spacing) / (tileWidth + spacing));
        this.tileCount = Integer.parseInt(tileset.getAttribute("tilecount").isEmpty()
                ? "0" : tileset.getAttribute("tilecount"));
    }

    /** Carga el tileset desde el mapa; {@code mapDir} es la carpeta del .tmx. */
    public static TilesetImage load(Element tileset, Path mapDir) throws Exception {
        Element effective = tileset;
        Path baseDir = mapDir;
        String source = tileset.getAttribute("source");
        if (!source.isEmpty()) {
            Path tsx = mapDir.resolve(source);
            Document tsxDoc = javax.xml.parsers.DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder().parse(tsx.toFile());
            effective = tsxDoc.getDocumentElement();
            baseDir = tsx.getParent();
        }
        List<Element> images = TmxDocument.children(effective, "image");
        if (images.isEmpty()) throw new IllegalStateException("Tileset sin <image>: " + source);
        Path imagePath = baseDir.resolve(images.get(0).getAttribute("source"));
        if (!Files.exists(imagePath))
            throw new IllegalStateException("Imagen de tileset no encontrada: " + imagePath);
        return new TilesetImage(tileset, ImageIO.read(imagePath.toFile()));
    }

    /** Rectángulo fuente del tile con gid dado, o null si no pertenece a este tileset. */
    public java.awt.Rectangle sourceRect(int gid) {
        int index = gid - firstGid;
        if (index < 0 || (tileCount > 0 && index >= tileCount)) return null;
        int column = index % columns;
        int row = index / columns;
        return new java.awt.Rectangle(
                margin + column * (tileWidth + spacing),
                margin + row * (tileHeight + spacing),
                tileWidth, tileHeight);
    }
}
