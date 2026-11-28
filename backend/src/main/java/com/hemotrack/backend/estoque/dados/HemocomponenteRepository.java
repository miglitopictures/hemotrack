package com.hemotrack.backend.estoque.dados;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hemotrack.backend.estoque.negocio.dominio.Hemocomponente;
import com.hemotrack.backend.estoque.negocio.dominio.StatusHemocomponente;

public interface HemocomponenteRepository extends JpaRepository<Hemocomponente, Long> {

    List<Hemocomponente> findByInstituicaoAtualIdAndStatus(Long instituicaoAtualId, StatusHemocomponente status);

    // HU08: bolsas reservadas para uma requisicao (as que viajam no lote)
    List<Hemocomponente> findByRequisicaoAlocadaId(Long requisicaoAlocadaId);

    // HU09: todas as bolsas com um status (ex.: DISPONIVEL), em qualquer instituicao
    List<Hemocomponente> findByStatus(StatusHemocomponente status);

    // HU02: estoque de uma instituicao (todas as situacoes) e codigo unico
    List<Hemocomponente> findByInstituicaoAtualId(Long instituicaoAtualId);

    boolean existsByCodigoBolsa(String codigoBolsa);
}