package com.hemotrack.backend.acesso.dados;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hemotrack.backend.acesso.negocio.dominio.Instituicao;
import com.hemotrack.backend.acesso.negocio.dominio.StatusInstituicao;

import java.util.List;


public interface InstituicaoRepository extends JpaRepository<Instituicao, Long>{
    boolean existsByCnpj(String cnpj);
    Optional<Instituicao> findByCnpj(String cnpj);
    List<Instituicao> findByStatus(StatusInstituicao status);
    
}
