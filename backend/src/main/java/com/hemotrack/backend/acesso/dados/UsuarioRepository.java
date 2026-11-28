package com.hemotrack.backend.acesso.dados;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

import com.hemotrack.backend.acesso.negocio.dominio.Papel;
import com.hemotrack.backend.acesso.negocio.dominio.Usuario;

import java.util.List;



// em todas essas classes que extendem JpaRepository, nos na temos que implementar "nada". A partir do nome do método (ex. findByEmail, findById), o Spring Data vai gerar o query SQL em tempo de execucao.
public interface UsuarioRepository extends JpaRepository<Usuario, Long>{
    
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);
    boolean existsByPapel(Papel papel);

    List<Usuario>findByInstituicaoIdOrderByNomeAsc(Long instituicaoId);
}