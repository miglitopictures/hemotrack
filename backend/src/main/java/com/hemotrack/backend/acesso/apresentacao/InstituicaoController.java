package com.hemotrack.backend.acesso.apresentacao;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.hemotrack.backend.acesso.negocio.aplicacao.CadastroService;
import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoService;
import com.hemotrack.backend.acesso.negocio.dominio.StatusInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/instituicoes")
public class InstituicaoController {

    private final CadastroService cadastroService;
    private final InstituicaoService instituicaoService;

    public InstituicaoController(CadastroService cadastroService, InstituicaoService instituicaoService) {
        this.cadastroService = cadastroService;
        this.instituicaoService = instituicaoService;
    }

    @PostMapping
    public ResponseEntity<CadastroResponse> cadastrar(@Valid @RequestBody CadastroRequest requisicao) {
        CadastroResponse criado = cadastroService.cadastrar(requisicao);

        URI localizacao = URI.create("/instituicoes/" + criado.instituicao().id());
        return ResponseEntity.created(localizacao).body(criado);
    }

    @GetMapping
    public List<InstituicaoResponse>  listar(
        @AuthenticationPrincipal UsuarioAutenticado autenticado,
        @RequestParam (required = false) StatusInstituicao status) {
        
        return instituicaoService.listar(autenticado,  status);
    }

    @PatchMapping ("/{id}/aprovar")
    public InstituicaoResponse aprovar(@PathVariable Long id) {
        return instituicaoService.aprovar(id);
    }
}