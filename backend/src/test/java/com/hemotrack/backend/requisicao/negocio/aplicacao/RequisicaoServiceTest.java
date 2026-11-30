package com.hemotrack.backend.requisicao.negocio.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.excecoes.ConflitoException;
import com.hemotrack.backend.compartilhado.excecoes.NaoEncontradoException;
import com.hemotrack.backend.compartilhado.excecoes.RegraVioladaException;
import com.hemotrack.backend.config.TelemetriaService;
import com.hemotrack.backend.requisicao.dados.RequisicaoRepository;
import com.hemotrack.backend.requisicao.negocio.dominio.Prioridade;
import com.hemotrack.backend.requisicao.negocio.dominio.Requisicao;
import com.hemotrack.backend.requisicao.negocio.dominio.RequisicaoDeTeste;
import com.hemotrack.backend.requisicao.negocio.dominio.StatusRequisicao;

import org.springframework.security.access.AccessDeniedException;

import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoResumo;
import com.hemotrack.backend.acesso.negocio.aplicacao.InstituicaoService;
import com.hemotrack.backend.acesso.negocio.dominio.Papel;
import com.hemotrack.backend.acesso.negocio.dominio.StatusInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.TipoInstituicao;
import com.hemotrack.backend.acesso.negocio.dominio.UsuarioAutenticado;

@ExtendWith (MockitoExtension.class)
class RequisicaoServiceTest {

    /* Repositorio Falso */
    // todos os metodo retornam vazios
    // ate a gente especificar, isso eh util pro
    // cenario de testes do Service.
    @Mock 
    private RequisicaoRepository repository;
    
    @Spy
    private TelemetriaService telemetria = new TelemetriaService(
        new SimpleMeterRegistry(), ObservationRegistry.create());

    // o Acesso diz o tipo da instituicao (HOSPITAL ou HEMOCENTRO) pela interface publica dele
    @Mock
    private InstituicaoService instituicoes;

    // quem faz a chamada (#17): a instituicao vem do token, nunca da URL.
    // requisicaoAberta() e do hospital 10.
    private static final UsuarioAutenticado HOSPITAL = new UsuarioAutenticado(1L, 10L, Papel.OPERADOR);
    private static final UsuarioAutenticado OUTRO_HOSPITAL = new UsuarioAutenticado(2L, 11L, Papel.OPERADOR);
    private static final UsuarioAutenticado HEMOCENTRO = new UsuarioAutenticado(3L, 7L, Papel.OPERADOR);

    private void instituicaoE(UsuarioAutenticado usuario, TipoInstituicao tipo) {
        when(instituicoes.resumo(usuario.instituicaoId())).thenReturn(new InstituicaoResumo(
            usuario.instituicaoId(), "Instituicao " + usuario.instituicaoId(), "Recife", tipo,
            StatusInstituicao.APROVADA));
    }

    /* Service Verdadeiro */
    // o service eh o que estamos testando.
    // queremos avaliar seu comportamento a partir
    // de respostas distintas do Repository.
    @InjectMocks // injeto o repositorio mock no service
    private RequisicaoService service;


    // factory utilitaria para nao termos que ficar sempre preenchendo manualmente o constructor da requisicao
    // o status nao esta no construtor: nasce ABERTA pelo valor padrao do campo no model.
    // cada chamada cria um objeto NOVO (os testes alteram status, volume etc.).
    private Requisicao requisicaoAberta() {
        return RequisicaoDeTeste.aberta(1L, 10L, TipoHemocomponente.HEMACIAS,
                                        TipoABO.O, FatorRh.NEGATIVO, 450.0, Prioridade.NORMAL);
    }

    /*
    todo teste vai seguir o seguinte padrao:

    @Test
    void metodo_cenario_resultadoEsperado() {
        // Arrange (preparar): monta objetos e programa o mock com when(...)
        // Act (executar): chama o método do service
        // Assert (verificar): checa o resultado com assertThat e verify
    }
    
    ... parese simples o suficiente
    */

    // BUSCAR POR ID //

    @Test 
    void buscarPorId_idExiste_retornaRequisicao() {
        // preparar
        Requisicao requisicao = requisicaoAberta();
        when(repository.findById(1L)).thenReturn(Optional.of(requisicao));
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        // executar
        Requisicao resultado = service.buscarPorId(1L, HOSPITAL);

        // verificar
        // isSameAs compara a instancia (==): o service so repassa o que o repositorio encontrou
        assertThat(resultado).isSameAs(requisicao);
    }

    @Test 
    void buscarPorId_idNaoExiste_lanca404() {
        // preparar
        // Optional.empty() ja e o padrao do mock, mas escrever documenta o cenario: "o banco nao tem esse id"
        when(repository.findById(1L)).thenReturn(Optional.empty());
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        // executar
        Throwable erro = catchThrowable(() -> service.buscarPorId(1L, HOSPITAL));
        
        // verificar
        assertThat(erro).isInstanceOf(NaoEncontradoException.class).hasMessage("Requisição não encontrada");
    }

    // #17: requisicao de outro hospital responde como se nao existisse (nao revela o id)
    @Test
    void buscarPorId_outroHospital_lanca404() {
        instituicaoE(OUTRO_HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicaoAberta()));

        Throwable erro = catchThrowable(() -> service.buscarPorId(1L, OUTRO_HOSPITAL));

        assertThat(erro).isInstanceOf(NaoEncontradoException.class).hasMessage("Requisição não encontrada");
    }

    // HU05: o hemocentro analisa requisicoes ABERTAS de qualquer hospital
    @Test
    void buscarPorId_hemocentroComRequisicaoAberta_retorna() {
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        Requisicao requisicao = requisicaoAberta();
        when(repository.findById(1L)).thenReturn(Optional.of(requisicao));

        assertThat(service.buscarPorId(1L, HEMOCENTRO)).isSameAs(requisicao);
    }


    // RECUSAR //
    // regra: so requisicao ABERTA pode ser recusada, e o motivo e obrigatorio.
    // atencao a ordem dos parametros: recusar(motivo, id, usuario); quem recusa e o hemocentro do usuario (#17).

    @Test 
    void recusar_requisicaoAbertaComMotivo_mudaParaRecusadaEGuardaMotivo() {
        // preparar
        String motivo = "Estoque insuficiente."; 
        Requisicao requisicao = requisicaoAberta();
        when(repository.findById(1L)).thenReturn(Optional.of(requisicao));
        // sem esse stub, resultado seria null e o getStatus() abaixo daria NullPointerException
        when(repository.save(any(Requisicao.class))).thenAnswer(inv -> inv.getArgument(0));
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        // executar
        Requisicao resultado = service.recusar(motivo, 1L, HEMOCENTRO);

        // verificar
        assertThat(resultado.getStatus()).isEqualTo(StatusRequisicao.RECUSADA);
        assertThat(resultado.getMotivoRecusa()).isEqualTo(motivo);
        assertThat(resultado.getHemocentroId()).isEqualTo(7L);
        verify(repository).save(requisicao);
    }

    // o teste parametrizado (nesse caso o parametro sendo String motivo)
    // nos permite rodar o mesmo teste com motivo null, "" e "   ".
    // essencialmente rodando o mesmo teste multiplas vezes com diferentes parametros
    // o teste so passa se passar com todos os possiveis parametros
    @ParameterizedTest
    @NullAndEmptySource  // null e ""
    @ValueSource(strings = "   ")
    void recusar_motivoInvalido_lanca400ENaoSalva(String motivo) {
        // preparar
        Requisicao requisicao = requisicaoAberta();
        when(repository.findById(1L)).thenReturn(Optional.of(requisicao));
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        // executar
        // aqui estamos usando 'motivo', parametro do teste que sera, nesse caso, "", "   " e null.
        Throwable erro = catchThrowable(() -> service.recusar(motivo, 1L, HEMOCENTRO));
        
        // verificar
        assertThat(erro).isInstanceOf(RegraVioladaException.class).hasMessage("Motivo da recusa é obrigatório");
        verify(repository, never()).save(any());
    }

    // documenta a ORDEM das validacoes: o status e checado antes do motivo.
    // se alguem inverter os dois if no service, a resposta vira 400 e este teste quebra.
    @Test
    void recusar_requisicaoNaoAberta_lanca409MesmoSemMotivo() {
        // preparar
        Requisicao requisicao = requisicaoAberta();
        RequisicaoDeTeste.levarPara(requisicao, StatusRequisicao.ACEITA, 7L);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicao));
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        // executar
        Throwable erro = catchThrowable(() -> service.recusar("", 1L, HEMOCENTRO)); // motivo vazio de proposito
        
        // verificar
        assertThat(erro).isInstanceOf(ConflitoException.class).hasMessage("Requisição não está aberta");
        verify(repository, never()).save(any());
    }

    // #17: hospital nao recusa requisicao, nem a propria
    @Test
    void recusar_hospital_lanca403ENaoSalva() {
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicaoAberta()));

        Throwable erro = catchThrowable(() -> service.recusar("Sem estoque", 1L, HOSPITAL));

        assertThat(erro).isInstanceOf(AccessDeniedException.class);
        verify(repository, never()).save(any());
    }

    // ATUALIZAR //
    
    // regra nova (TDD - ciclo B): so requisicao ABERTA pode ser atualizada.
    // antes, atualizar() mudava a prioridade ate de uma requisicao RECUSADA ou ATENDIDA.

    @Test
    void alterarPrioridade_mudaApenasPrioridade() {
        // preparar
        Requisicao requisicaoSalva = requisicaoAberta();
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicaoSalva));
        when(repository.save(any(Requisicao.class))).thenAnswer(inv -> inv.getArgument(0));

        // executar
        Requisicao resultado = service.alterarPrioridade(1L, Prioridade.EMERGENCIA, HOSPITAL);

        // verificar
        assertThat(resultado.getPrioridade()).isEqualTo(Prioridade.EMERGENCIA);
        // o resto do pedido continua o original
        assertThat(resultado.getAbo()).isEqualTo(TipoABO.O);
        assertThat(resultado.getVolumeMl()).isEqualTo(450.0);
        verify(repository).save(requisicaoSalva);
    }

    // roda 1x para cada status que NAO e ABERTA (mode = EXCLUDE inverte o filtro names):
    // ACEITA, ALOCADA, ATENDIDA, RECUSADA e CANCELADA.
        @ParameterizedTest
    @EnumSource(value = StatusRequisicao.class, names = {"ABERTA"}, mode = EnumSource.Mode.EXCLUDE)
    void alterarPrioridade_requisicaoNaoAberta_lanca409ENaoAltera(StatusRequisicao status) {
        // preparar
        Requisicao requisicaoSalva = requisicaoAberta();
        RequisicaoDeTeste.levarPara(requisicaoSalva, status, 7L);
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicaoSalva));

        // executar
        Throwable erro = catchThrowable(() -> service.alterarPrioridade(1L, Prioridade.EMERGENCIA, HOSPITAL));

        // verificar
        assertThat(erro).isInstanceOf(ConflitoException.class).hasMessage("Requisição não está aberta");
        assertThat(requisicaoSalva.getPrioridade()).isEqualTo(Prioridade.NORMAL); // nao mexeu no objeto
        verify(repository, never()).save(any());
    }

    // #17: o hemocentro ve a requisicao ABERTA, mas so o hospital dono muda a prioridade
    @Test
    void alterarPrioridade_hemocentro_lanca403ENaoAltera() {
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        Requisicao requisicao = requisicaoAberta();
        when(repository.findById(1L)).thenReturn(Optional.of(requisicao));

        Throwable erro = catchThrowable(() -> service.alterarPrioridade(1L, Prioridade.EMERGENCIA, HEMOCENTRO));

        assertThat(erro).isInstanceOf(AccessDeniedException.class);
        assertThat(requisicao.getPrioridade()).isEqualTo(Prioridade.NORMAL);
        verify(repository, never()).save(any());
    }

    // LISTAR TODOS //
    // #17: quem decide o filtro e o token, nao a URL.
    // hospital: so as proprias (consulta filtrada no banco); hemocentro: abertas + as que ele decidiu.

    @Test
    void listarTodos_hospital_soAsProprias() {
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        Requisicao requisicao = requisicaoAberta();
        when(repository.findByHospitalId(10L)).thenReturn(List.of(requisicao));

        List<Requisicao> resultado = service.listarTodos(HOSPITAL);

        assertThat(resultado).containsExactly(requisicao);
        verify(repository, never()).findAll();
    }

    @Test
    void listarTodos_hemocentro_abertasEAsQueEleAceitou() {
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        Requisicao aberta = RequisicaoDeTeste.aberta(1L, 10L, TipoHemocomponente.HEMACIAS);
        Requisicao aceitaPorEle = RequisicaoDeTeste.levarPara(
            RequisicaoDeTeste.aberta(2L, 10L, TipoHemocomponente.HEMACIAS), StatusRequisicao.ACEITA, 7L);
        Requisicao aceitaPorOutro = RequisicaoDeTeste.levarPara(
            RequisicaoDeTeste.aberta(3L, 11L, TipoHemocomponente.HEMACIAS), StatusRequisicao.ACEITA, 8L);
        when(repository.findAll()).thenReturn(List.of(aberta, aceitaPorEle, aceitaPorOutro));

        List<Requisicao> resultado = service.listarTodos(HEMOCENTRO);

        assertThat(resultado).containsExactly(aberta, aceitaPorEle);
    }
    
    // REMOVER //
    // remover() e void: nao ha retorno para o assertThat. O unico efeito visivel e a chamada
    // ao delete, e quem confere isso e o verify. delete tambem e void: nao precisa de stub.

    @Test 
    void remover_idExiste_deletaRequisicao() {
        // preparar
        Requisicao requisicao = requisicaoAberta();
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicao));
        // executar
        service.remover(1L, HOSPITAL);

        // verificar
        verify(repository).delete(requisicao);
    }

    @Test 
    void remover_idNaoExiste_lanca404ENaoDeleta() {
        // preparar
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.empty());

        // executar
        Throwable erro = catchThrowable(() -> service.remover(1L, HOSPITAL));

        // verificar
        assertThat(erro).isInstanceOf(NaoEncontradoException.class).hasMessage("Requisição não encontrada");
        verify(repository, never()).delete(any());
    }

    @Test
    void remover_outroHospital_lanca404ENaoDeleta() {
        instituicaoE(OUTRO_HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicaoAberta()));

        Throwable erro = catchThrowable(() -> service.remover(1L, OUTRO_HOSPITAL));

        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    void remover_hemocentro_lanca403ENaoDeleta() {
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicaoAberta()));

        Throwable erro = catchThrowable(() -> service.remover(1L, HEMOCENTRO));

        assertThat(erro).isInstanceOf(AccessDeniedException.class);
        verify(repository, never()).delete(any());
    }

    // SALVAR //
    // a regra do volume (I1) saiu daqui: a requisicao nasce pelo construtor de dominio e o objeto de
    // valor Volume recusa zero ou negativo (VolumeTest; 400 de ponta a ponta em hu03_volumeZero_retorna400).

    // caminho feliz: salva e conta a requisicao criada.
    @Test
    void salvar_volumePositivo_salva() {
        // preparar
        Requisicao requisicao = requisicaoAberta(); // 450 ml
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.save(requisicao)).thenReturn(requisicao);

        // executar
        Requisicao resultado = service.salvar(requisicao, HOSPITAL);

        // verificar
        assertThat(resultado).isSameAs(requisicao);
        verify(repository).save(requisicao);
    }

    // #17: o hospital so cria requisicao para si mesmo (o hospitalId do corpo precisa ser o do token)
    @Test
    void salvar_paraOutroHospital_lanca403ENaoSalva() {
        instituicaoE(OUTRO_HOSPITAL, TipoInstituicao.HOSPITAL);
        Requisicao requisicao = requisicaoAberta(); // do hospital 10

        Throwable erro = catchThrowable(() -> service.salvar(requisicao, OUTRO_HOSPITAL));

        assertThat(erro).isInstanceOf(AccessDeniedException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void salvar_hemocentro_lanca403ENaoSalva() {
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);

        Throwable erro = catchThrowable(() -> service.salvar(requisicaoAberta(), HEMOCENTRO));

        assertThat(erro).isInstanceOf(AccessDeniedException.class);
        verify(repository, never()).save(any());
    }

    // CONFERIR ACESSO //
    // interface publica para a Expedicao (#17): rota, bolsas e monitoramento sao das duas partes
    // (hospital dono e hemocentro que aceitou); enviar e do hemocentro; receber e do hospital.
    // mesma ordem das outras operacoes: primeiro "pode ver?" (404), depois "pode fazer?" (403).

    @Test
    void conferirAcesso_hospitalDono_passa() {
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicaoAberta()));

        Throwable erro = catchThrowable(() -> service.conferirAcesso(1L, HOSPITAL));

        assertThat(erro).isNull();
    }

    @Test
    void conferirAcesso_outroHospital_lanca404() {
        instituicaoE(OUTRO_HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.of(requisicaoAberta()));

        Throwable erro = catchThrowable(() -> service.conferirAcesso(1L, OUTRO_HOSPITAL));

        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    void conferirAcesso_requisicaoInexistente_lanca404() {
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        when(repository.findById(1L)).thenReturn(Optional.empty());

        Throwable erro = catchThrowable(() -> service.conferirAcesso(1L, HOSPITAL));

        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    // enviar: so o hemocentro que aceitou
    @Test
    void conferirAcesso_hemocentroQueAceitouOndeExigeHemocentro_passa() {
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        Requisicao alocada = RequisicaoDeTeste.levarPara(requisicaoAberta(), StatusRequisicao.ALOCADA, 7L);
        when(repository.findById(1L)).thenReturn(Optional.of(alocada));

        Throwable erro = catchThrowable(() -> service.conferirAcesso(1L, HEMOCENTRO, TipoInstituicao.HEMOCENTRO));

        assertThat(erro).isNull();
    }

    @Test
    void conferirAcesso_hospitalDonoOndeExigeHemocentro_lanca403() {
        instituicaoE(HOSPITAL, TipoInstituicao.HOSPITAL);
        Requisicao alocada = RequisicaoDeTeste.levarPara(requisicaoAberta(), StatusRequisicao.ALOCADA, 7L);
        when(repository.findById(1L)).thenReturn(Optional.of(alocada));

        Throwable erro = catchThrowable(() -> service.conferirAcesso(1L, HOSPITAL, TipoInstituicao.HEMOCENTRO));

        assertThat(erro).isInstanceOf(AccessDeniedException.class);
    }

    // receber: so o hospital dono
    @Test
    void conferirAcesso_hemocentroQueAceitouOndeExigeHospital_lanca403() {
        instituicaoE(HEMOCENTRO, TipoInstituicao.HEMOCENTRO);
        Requisicao emTransito = RequisicaoDeTeste.levarPara(requisicaoAberta(), StatusRequisicao.EM_TRANSITO, 7L);
        when(repository.findById(1L)).thenReturn(Optional.of(emTransito));

        Throwable erro = catchThrowable(() -> service.conferirAcesso(1L, HEMOCENTRO, TipoInstituicao.HOSPITAL));

        assertThat(erro).isInstanceOf(AccessDeniedException.class);
    }

    // outro hemocentro nem sabe que a requisicao alocada existe
    @Test
    void conferirAcesso_outroHemocentro_lanca404() {
        UsuarioAutenticado outroHemocentro = new UsuarioAutenticado(4L, 8L, Papel.OPERADOR);
        instituicaoE(outroHemocentro, TipoInstituicao.HEMOCENTRO);
        Requisicao alocada = RequisicaoDeTeste.levarPara(requisicaoAberta(), StatusRequisicao.ALOCADA, 7L);
        when(repository.findById(1L)).thenReturn(Optional.of(alocada));

        Throwable erro = catchThrowable(
            () -> service.conferirAcesso(1L, outroHemocentro, TipoInstituicao.HEMOCENTRO));

        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }
}
