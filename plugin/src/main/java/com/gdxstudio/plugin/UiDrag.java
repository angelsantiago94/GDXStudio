package com.gdxstudio.plugin;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;

/** Sabores de arrastre del editor: tipo de widget (paleta) e id de nodo (jerarquía). */
public final class UiDrag {
    public static final DataFlavor PALETTE = flavor("application/x-gdxstudio-palette");
    public static final DataFlavor NODE = flavor("application/x-gdxstudio-node");

    private static DataFlavor flavor(String mime) {
        try {
            return new DataFlavor(mime + "; class=java.lang.String");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static Transferable of(DataFlavor flavor, String value) {
        return new Transferable() {
            @Override
            public DataFlavor[] getTransferDataFlavors() {
                return new DataFlavor[]{flavor};
            }

            @Override
            public boolean isDataFlavorSupported(DataFlavor f) {
                return flavor.equals(f);
            }

            @Override
            public Object getTransferData(DataFlavor f) throws UnsupportedFlavorException, IOException {
                if (!isDataFlavorSupported(f)) throw new UnsupportedFlavorException(f);
                return value;
            }
        };
    }

    private UiDrag() {}
}
