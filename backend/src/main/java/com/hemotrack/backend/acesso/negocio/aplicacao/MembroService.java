package com.hemotrack.backend.acesso.negocio.aplicacao;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemotrack.backend.acesso.apresentacao.OperadorRequest;
import com.hemotrack.backend.acesso.apresentacao.UsuarioResponse;
import com.hemotrack.backend.acesso.dados.InstituicaoRepository;
import com.hemotrack.backend.acesso.dados.UsuarioRepository;
import com.hemotrack.backend.acesso.negocio.dominio.Instituicao;
import com.hemotrack.backend.acesso.negocio.dominio.Papel;
import com.hemotrack.backend.acesso.negocio.dominio.StatusInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.Usuario;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;

@Service 
public class MembroService {
    private final UsuarioRepository usuarios;
    private final InstituicaoRepository instituicoes;
    private final PasswordEncoder encoder;

    public  MembroService(UsuarioRepository usuarios,
                          InstituicaoRepository instituicoes,
                          PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.instituicoes = instituicoes;
        this.encoder = encoder;
    }

    private Instituicao exigirAcessoAInstituicao(UsuarioAutenticado autenticado, Long instituicaoId) {
        Instituicao instituicao = instituicoes.findById(instituicaoId).orElse(null);

        if (instituicao == null) {
            throw NaoEncontradoException.instituicao(instituicaoId);
        }

        if (autenticado.papel() == Papel.ADMIN_SISTEMA) {
            return instituicao;
        }

        if (!instituicaoId.equals(autenticado.instituicaoId())) {
            throw new AccessDeniedException("Você só gerencia membros da sua própria instituição.");
        }

        if (instituicao.getStatus() != StatusInstituicao.APROVADA) {
            throw new AccessDeniedException("A instituição ainda não foi aprovada.");
        }

        return instituicao;
    }

    public List<UsuarioResponse> listar(UsuarioAutenticado autenticado, Long instituicaoId) {
        exigirAcessoAInstituicao(autenticado, instituicaoId);

        List<UsuarioResponse> resposta = new ArrayList<>();

        for (Usuario membro : usuarios.findByInstituicaoIdOrderByNomeAsc(instituicaoId)){
            resposta.add(UsuarioResponse.de(membro));
        }

        return resposta;
    }

    @Transactional
    public UsuarioResponse cadastrarOperador(UsuarioAutenticado autenticado,
                                             Long instituicaoId,
                                             OperadorRequest requisicao) {
        exigirAcessoAInstituicao(autenticado, instituicaoId);

        String email = requisicao.email().trim().toLowerCase();

        if (usuarios.existsByEmail(email)) {
            throw ConflitoException.emailEmUso(email);
        }

        Usuario novoOperador = usuarios.save(new Usuario(
            requisicao.nome().trim(), 
            email, 
            encoder.encode(requisicao.senha()), 
            Papel.OPERADOR, 
            instituicaoId));
        
        return UsuarioResponse.de(novoOperador);
    }


    @Transactional 
    public UsuarioResponse alternarAtivo(UsuarioAutenticado autenticado,
                                         Long instituicaoId,
                                         Long usuarioId,
                                         boolean ativo) {
        exigirAcessoAInstituicao(autenticado, instituicaoId);

        Usuario membro = usuarios.findById(usuarioId).orElse(null);

        if (membro == null || !instituicaoId.equals(membro.getInstituicaoId())) {
            throw NaoEncontradoException.usuario(usuarioId);
        }

        if (membro.getPapel() != Papel.OPERADOR) {
            throw ConflitoException.tentouDesativarAdmin(usuarioId);
        }

        membro.setAtivo(ativo);

        return UsuarioResponse.de(membro);
    }
}
