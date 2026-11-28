package com.hemotrack.backend.acesso.negocio.aplicacao;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemotrack.backend.acesso.apresentacao.AdministradorRequest;
import com.hemotrack.backend.acesso.apresentacao.CadastroRequest;
import com.hemotrack.backend.acesso.apresentacao.CadastroResponse;
import com.hemotrack.backend.acesso.apresentacao.InstituicaoRequest;
import com.hemotrack.backend.acesso.apresentacao.InstituicaoResponse;
import com.hemotrack.backend.acesso.apresentacao.UsuarioResponse;
import com.hemotrack.backend.acesso.dados.InstituicaoRepository;
import com.hemotrack.backend.acesso.dados.UsuarioRepository;
import com.hemotrack.backend.acesso.negocio.dominio.Instituicao;
import com.hemotrack.backend.acesso.negocio.dominio.Papel;
import com.hemotrack.backend.acesso.negocio.dominio.Usuario;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.DadosInvalidosException;

@Service 
public class CadastroService {
    

    private final InstituicaoRepository instituicoes;
    private final UsuarioRepository usuarios;
    private  final PasswordEncoder encoder;

    public CadastroService(InstituicaoRepository instituicoes, UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.instituicoes = instituicoes;
        this.usuarios = usuarios;
        this.encoder = encoder;
    }



    @Transactional
    public CadastroResponse cadastrar(CadastroRequest req) {
        InstituicaoRequest dadosInstituicao = req.instituicao();
        AdministradorRequest dadosAdministrador = req.administrador();
    
        String cnpj = normalizarCnpj(dadosInstituicao.cnpj());
        String email = normalizarEmail(dadosAdministrador.email());

        // formato primeiro: depois de normalizado, o CNPJ precisa ter exatamente 14 digitos
        // ("abc" vira "" e nao pode passar). Barra antes de qualquer consulta ao banco.
        if (cnpj.length() != 14) {
            throw DadosInvalidosException.cnpjInvalido();
        }
        
        // validamos o cnpj
        if (instituicoes.existsByCnpj(cnpj)) {
            throw ConflitoException.cnpjDuplicado(cnpj);
        }

        // e o email
        if (usuarios.existsByEmail(email)) {
            throw ConflitoException.emailEmUso(email);
        }

        Instituicao instituicao = instituicoes.save(new Instituicao(dadosInstituicao.razaoSocial().trim(), cnpj, dadosInstituicao.tipo(), dadosInstituicao.endereco(), dadosInstituicao.municipio(), dadosInstituicao.telefone()));
        Usuario administrador = usuarios.save(new Usuario(dadosAdministrador.nome().trim(), email, encoder.encode(dadosAdministrador.senha()), Papel.ADMIN_INSTITUICAO, instituicao.getId()));
    
    
        return new CadastroResponse(
            InstituicaoResponse.de(instituicao),
            UsuarioResponse.de(administrador));
    
    }

    /** "12.345.678/0001-90" e "12345678000190" têm que colidir no unique. */
    private String normalizarCnpj(String cnpj) {
        return cnpj.replaceAll("\\D", "");
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase();
    }

    

}
