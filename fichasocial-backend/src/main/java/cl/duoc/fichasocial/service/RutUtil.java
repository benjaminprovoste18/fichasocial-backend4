package cl.duoc.fichasocial.service;

// Mismas reglas del RUT que usa el formulario del frontend (lib/validaciones.ts),
// asi la validacion no depende solo del navegador.
public final class RutUtil {

    private RutUtil() {
    }

    // "11.111.111-k" -> "11111111-K"
    public static String limpiar(String rut) {
        if (rut == null) {
            return "";
        }
        return rut.replace(".", "").replaceAll("\\s", "").toUpperCase();
    }

    // Digito verificador con modulo 11
    public static String calcularDigito(String numero) {
        int suma = 0;
        int multiplicador = 2;
        for (int i = numero.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(numero.charAt(i)) * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) return "0";
        if (resto == 10) return "K";
        return String.valueOf(resto);
    }

    public static boolean esValido(String rut) {
        String limpio = limpiar(rut);
        if (!limpio.matches("^\\d{7,8}-[\\dK]$")) {
            return false;
        }
        String[] partes = limpio.split("-");
        return calcularDigito(partes[0]).equals(partes[1]);
    }
}
