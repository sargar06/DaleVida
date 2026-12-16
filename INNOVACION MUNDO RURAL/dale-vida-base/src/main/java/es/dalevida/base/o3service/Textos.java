package es.dalevida.base.o3service;

/**
 * Pequeñas ayudas para comprobar textos (las usan los Service).
 */
final class Textos {

    private Textos() {
    }

    /**
     * Quita los espacios de los lados. Si queda vacío, devuelve null
     * (en la base de datos, "sin dato" es NULL, no un texto vacío).
     */
    static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.strip();
        return limpio.isEmpty() ? null : limpio;
    }

    /** Añade un error si el texto falta o es demasiado largo. */
    static void comprobarObligatorio(StringBuilder errores, String texto, String campo, int maximo) {
        if (texto == null) {
            errores.append("- ").append(campo).append(" es obligatorio.\n");
        } else {
            comprobarLongitud(errores, texto, campo, maximo);
        }
    }

    /** Añade un error si el texto (opcional) es demasiado largo. */
    static void comprobarLongitud(StringBuilder errores, String texto, String campo, int maximo) {
        if (texto != null && texto.length() > maximo) {
            errores.append("- ").append(campo).append(" no puede pasar de ")
                    .append(maximo).append(" caracteres.\n");
        }
    }
}
