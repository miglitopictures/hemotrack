package com.hemotrack.backend.estoque.dados;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hemotrack.backend.estoque.negocio.dominio.Bolsa;

public interface BolsaRepository extends JpaRepository<Bolsa, Long>{
   
}