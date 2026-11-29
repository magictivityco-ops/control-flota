package com.camiones.ui;

import javafx.scene.Node;

/** Una pestaña de la aplicación. */
public interface Vista {
    String titulo();

    Node nodo();

    /** Vuelve a leer los datos de la base. */
    void refrescar();
}
