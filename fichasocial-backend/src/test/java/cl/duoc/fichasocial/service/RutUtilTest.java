package cl.duoc.fichasocial.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RutUtilTest {

    @Test
    void limpiaPuntosEspaciosYMinuscula() {
        assertEquals("11111111-K", RutUtil.limpiar(" 11.111.111-k "));
    }

    @Test
    void calculaDigitoConModulo11() {
        assertEquals("1", RutUtil.calcularDigito("11111111"));
        assertEquals("K", RutUtil.calcularDigito("10000013"));
        assertEquals("0", RutUtil.calcularDigito("10000021"));
    }

    @Test
    void aceptaRutValidos() {
        assertTrue(RutUtil.esValido("11.111.111-1"));
        assertTrue(RutUtil.esValido("44444444-4"));
    }

    @Test
    void rechazaRutConDigitoMaloOFormatoMalo() {
        assertFalse(RutUtil.esValido("11111111-2"));
        assertFalse(RutUtil.esValido("abc"));
        assertFalse(RutUtil.esValido(""));
        assertFalse(RutUtil.esValido(null));
    }
}
