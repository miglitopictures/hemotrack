package com.hemotrack.backend.requisicao.dados;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;

import java.util.List;

public interface RequisicaoRepository extends JpaRepository<Requisicao, Long>{

    List<Requisicao> findByHospitalId(Long hospitalId);

}
