package es.dalevida.base.o1controller.utilidades;

import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

/**
 * Limitan lo que se puede escribir en un TextField (primera barrera de validación).
 * La comprobación de verdad la hace el Service; esto solo evita errores tontos.
 */
public final class Formatos {

    private Formatos() {
    }

    /** No deja escribir más de "maximo" caracteres. */
    public static void longitudMaxima(TextField campo, int maximo) {
        soloSi(campo, ".{0," + maximo + "}");
    }

    /** Solo deja escribir si el texto completo cumple la expresión regular. */
    public static void soloSi(TextField campo, String expresionRegular) {
        campo.setTextFormatter(new TextFormatter<>(cambio ->
                cambio.getControlNewText().matches(expresionRegular) ? cambio : null));
    }
}
