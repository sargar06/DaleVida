package es.dalevida.api.o3service.horario;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ZonaHorariaTest {

    @Test
    void canarias_va_con_su_propia_hora() {
        assertThat(ZonaHoraria.deMunicipio("38038")).isEqualTo(ZonaHoraria.CANARIAS);   // Santa Cruz de Tenerife
        assertThat(ZonaHoraria.deMunicipio("35016")).isEqualTo(ZonaHoraria.CANARIAS);   // Las Palmas
        assertThat(ZonaHoraria.deMunicipio("13034")).isEqualTo(ZonaHoraria.PENINSULA);  // Ciudad Real
    }
}
