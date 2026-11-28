package com.hemotrack.backend.estoque.dados;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hemotrack.backend.estoque.negocio.dominio.Bolsa;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;

public interface BolsaRepository extends JpaRepository<Bolsa, Long> {

    List<Bolsa> findByInstituicaoAtualIdAndStatus(Long instituicaoAtualId, StatusHemocomponente status);

    // HU08: bolsas reservadas para uma requisicao (as que viajam no lote)
    List<Bolsa> findByRequisicaoAlocadaId(Long requisicaoAlocadaId);

    // HU09: todas as bolsas com um status (ex.: DISPONIVEL), em qualquer instituicao
    List<Bolsa> findByStatus(StatusHemocomponente status);

    // HU02: estoque de uma instituicao (todas as situacoes) e codigo unico
    List<Bolsa> findByInstituicaoAtualId(Long instituicaoAtualId);

    boolean existsByCodigoBolsa(String codigoBolsa);
}