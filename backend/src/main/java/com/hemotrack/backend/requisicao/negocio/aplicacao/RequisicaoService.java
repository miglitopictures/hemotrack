package com.hemotrack.backend.requisicao.negocio.aplicacao;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoService;
import com.hemotrack.backend.acesso.negocio.dominio.TipoInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.config.TelemetriaService;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;


@Service 
public class RequisicaoService {
    private final RequisicaoRepository repository;
    private final TelemetriaService telemetria;
    private final InstituicaoService instituicoes; // Acesso pela interface publica: tipo da instituicao do token

    public RequisicaoService(RequisicaoRepository repository, TelemetriaService telemetria,
                             InstituicaoService instituicoes) {
        this.repository = repository;
        this.telemetria = telemetria;
        this.instituicoes = instituicoes;
    }

    // ---------- API de requisicoes: sempre com quem esta chamando (#17) ----------
    // ver requisicao que nao e sua: 404 (nao revela que o id existe).
    // acao proibida para o tipo de instituicao: 403.

    // HU03: so hospital cria, e so para si mesmo.
    // a requisicao ja chega valida: nasce pelo construtor de dominio (o Volume garante a I1)
    public Requisicao salvar(Requisicao requisicao, UsuarioAutenticado usuario) {
        return telemetria.observar("criacao", () -> {
            TipoInstituicao tipo = tipoDe(usuario);
            exigirTipo(tipo, TipoInstituicao.HOSPITAL, "Só hospital cria requisição.");
            if (!requisicao.getHospitalId().equals(usuario.instituicaoId())) {
                throw new AccessDeniedException("O hospital só cria requisição para si mesmo.");
            }
            Requisicao salva = repository.save(requisicao);
            telemetria.requisicaoCriada();
            return salva;
        });
    }

    public Requisicao buscarPorId(Long id, UsuarioAutenticado usuario) {
        return telemetria.consultar(() -> buscarVisivel(id, usuario, tipoDe(usuario)));
    }

    // HU04: hospital ve as proprias; HU05: hemocentro ve as abertas e as que decidiu
    public List<Requisicao> listarTodos(UsuarioAutenticado usuario) {
        return telemetria.consultar(() -> {
            TipoInstituicao tipo = tipoDe(usuario);
            if (tipo == TipoInstituicao.HOSPITAL) {
                return repository.findByHospitalId(usuario.instituicaoId());
            }
            List<Requisicao> visiveis = new ArrayList<>();
            for (Requisicao requisicao : repository.findAll()) {
                if (requisicao.visivelPara(usuario.instituicaoId(), tipo)) {
                    visiveis.add(requisicao);
                }
            }
            return visiveis;
        });
    }

    // I4 fica na raiz: so requisicao ABERTA muda de prioridade; so o hospital dono pede
    public Requisicao alterarPrioridade(Long id, Prioridade novaPrioridade, UsuarioAutenticado usuario) {
        TipoInstituicao tipo = tipoDe(usuario);
        Requisicao requisicao = buscarVisivel(id, usuario, tipo);
        exigirTipo(tipo, TipoInstituicao.HOSPITAL, "Só o hospital que fez o pedido altera a prioridade.");
        requisicao.alterarPrioridade(novaPrioridade);
        return repository.save(requisicao);
    }

    // I2 e I3 ficam na raiz: ABERTA -> RECUSADA, sempre com motivo; quem recusa e o hemocentro do token
    public Requisicao recusar(String motivoRecusa, Long id, UsuarioAutenticado usuario) {
        TipoInstituicao tipo = tipoDe(usuario);
        Requisicao requisicao = buscarVisivel(id, usuario, tipo);
        exigirTipo(tipo, TipoInstituicao.HEMOCENTRO, "Só hemocentro recusa requisição.");
        requisicao.recusar(usuario.instituicaoId(), motivoRecusa);
        return repository.save(requisicao);
    }

    public void remover(Long id, UsuarioAutenticado usuario) {
        TipoInstituicao tipo = tipoDe(usuario);
        Requisicao requisicao = buscarVisivel(id, usuario, tipo);
        exigirTipo(tipo, TipoInstituicao.HOSPITAL, "Só o hospital que fez o pedido remove a requisição.");
        repository.delete(requisicao);
    }

    // ---------- interface publica para os outros contextos (Expedicao, Indicadores) ----------

    // #17: a Expedicao confere quem chama antes de agir. Rota, bolsas e monitoramento sao das
    // duas partes (hospital dono e hemocentro que aceitou): 404 para quem nao pode ver a requisicao.
    public void conferirAcesso(Long id, UsuarioAutenticado usuario) {
        buscarVisivel(id, usuario, tipoDe(usuario));
    }

    // enviar e do hemocentro; receber e do hospital: 404 para quem nao ve, 403 para a outra parte
    public void conferirAcesso(Long id, UsuarioAutenticado usuario, TipoInstituicao exigido) {
        TipoInstituicao tipo = tipoDe(usuario);
        buscarVisivel(id, usuario, tipo);
        exigirTipo(tipo, exigido, "Esta ação é só do " + exigido.name().toLowerCase() + ".");
    }
    // leituras sem a telemetria de consulta: a metrica hemotrack.requisicoes.consulta mede so a API de requisicoes.

    public Requisicao carregar(Long id) {
        return repository.findById(id).orElseThrow(NaoEncontradoException::requisicao);
    }

    public List<Requisicao> todas() {
        return repository.findAll();
    }

    // HU08: I2 fica na raiz: ALOCADA -> EM_TRANSITO
    public Requisicao despachar(Long id, Instant quando) {
        Requisicao requisicao = carregar(id);
        requisicao.despachar(quando);
        return repository.save(requisicao);
    }

    // HU08: I2 fica na raiz: EM_TRANSITO -> ATENDIDA
    public Requisicao confirmarRecebimento(Long id, Instant quando) {
        Requisicao requisicao = carregar(id);
        requisicao.confirmarRecebimento(quando);
        return repository.save(requisicao);
    }

    // ---------- auxiliares ----------

    private TipoInstituicao tipoDe(UsuarioAutenticado usuario) {
        return instituicoes.resumo(usuario.instituicaoId()).tipo();
    }

    // a regra de quem ve o que e da raiz (Requisicao.visivelPara)
    private Requisicao buscarVisivel(Long id, UsuarioAutenticado usuario, TipoInstituicao tipo) {
        Requisicao requisicao = repository.findById(id).orElseThrow(NaoEncontradoException::requisicao);
        if (!requisicao.visivelPara(usuario.instituicaoId(), tipo)) {
            throw NaoEncontradoException.requisicao();
        }
        return requisicao;
    }

    private void exigirTipo(TipoInstituicao tipo, TipoInstituicao esperado, String mensagem) {
        if (tipo != esperado) {
            throw new AccessDeniedException(mensagem);
        }
    }
}