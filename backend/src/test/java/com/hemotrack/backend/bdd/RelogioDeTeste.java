package com.hemotrack.backend.bdd;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Relogio da aplicacao durante os cenarios Cucumber: o passo "Dado que hoje e ..." define o dia.
 * Substitui o Clock do RelogioConfig (@Primary no CucumberSpringConfig), entao todo caso de uso que
 * recebe o Clock (SelecaoService, desde o P4) passa a ver o "hoje" do cenario.
 */
public class RelogioDeTeste extends Clock {

    private volatile Instant agora = Instant.now(); // ate um cenario definir o dia

    // meio-dia em UTC: longe da virada do dia, o "hoje" e o mesmo em qualquer fuso usado no codigo
    public void definirHoje(LocalDate dia) {
        agora = dia.atTime(12, 0).toInstant(ZoneOffset.UTC);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zona) {
        return this;
    }

    @Override
    public Instant instant() {
        return agora;
    }
}
