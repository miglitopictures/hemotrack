package com.hemotrack.backend.expedicao.negocio.dominio;

import java.time.Instant;

import com.hemotrack.backend.compartilhado.TipoHemocomponente;

/**
 * HU08: fonte da temperatura do lote durante o transporte.
 * Hoje e simulada (SensorTemperaturaSimulado); um sensor real so precisaria implementar esta interface.
 */
public interface SensorTemperatura {

    double ler(Long requisicaoId, TipoHemocomponente tipo, Instant instante);
}
