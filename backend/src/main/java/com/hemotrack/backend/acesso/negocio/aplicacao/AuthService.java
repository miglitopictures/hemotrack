package com.hemotrack.backend.acesso.negocio.aplicacao;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.hemotrack.backend.acesso.apresentacao.InstituicaoResponse;
import com.hemotrack.backend.acesso.apresentacao.LoginRequest;
import com.hemotrack.backend.acesso.apresentacao.LoginResponse;
import com.hemotrack.backend.acesso.apresentacao.MeResponse;
import com.hemotrack.backend.acesso.dados.InstituicaoRepository;
import com.hemotrack.backend.acesso.dados.UsuarioRepository;
import com.hemotrack.backend.acesso.negocio.dominio.Instituicao;
import com.hemotrack.backend.acesso.negocio.dominio.Usuario;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;
import com.hemotrack.backend.compartilhado.excecoes.CredenciaisInvalidasException;

@Service 
public class AuthService {

    private final UsuarioRepository usuarios;
    private final InstituicaoRepository instituicoes;
    private final PasswordEncoder encoder;
    private  final JwtService jwtService;

    public AuthService(UsuarioRepository usuarios, InstituicaoRepository instituicoes, PasswordEncoder encoder, JwtService jwtService) {
        this.usuarios = usuarios;
        this.instituicoes = instituicoes;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    public LoginResponse autenticar(LoginRequest requisicao) {
        String email = requisicao.email().trim().toLowerCase();
        Usuario usuario = usuarios.findByEmail(email).orElse(null);

        boolean usuarioNaoExiste = (usuario == null);
        boolean senhaIncorreta = !usuarioNaoExiste && !encoder.matches(requisicao.senha(), usuario.getSenha());
        boolean contaDesativada = !usuarioNaoExiste && !usuario.isAtivo();

        if (usuarioNaoExiste || senhaIncorreta || contaDesativada) {
            throw new CredenciaisInvalidasException();
        }

        JwtService.TokenGerado token = jwtService.gerar(usuario);

        return new LoginResponse(token.valor(), token.expiraEm());
    }

    public MeResponse dadosDoUsuarioLogado(UsuarioAutenticado autenticado) {
        Usuario usuario = usuarios.findById(autenticado.usuarioId()).orElse(null);
        
        if (usuario == null) {
            throw new CredenciaisInvalidasException();
        }

        // Instituicao instituicao = instituicoes.findById(usuario.getInstituicaoId()).orElse(null);

        Instituicao instituicao =
            usuario.getInstituicaoId() == null
                ? null
                : instituicoes.findById(usuario.getInstituicaoId()).orElse(null);

        return new MeResponse(
            usuario.getId(),
            usuario.getNome(),
            usuario.getEmail(),
            usuario.getPapel(),
            usuario.isAtivo(),
            usuario.getInstituicaoId(),
            instituicao == null ? null : InstituicaoResponse.de(instituicao));
    }
    
}
