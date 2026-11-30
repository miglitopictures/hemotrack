package com.hemotrack.backend.requisicao.negocio.dominio;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.test.util.ReflectionTestUtils;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;
import com.hemotrack.backend.compartilhado.Validade;

/**
 * Auxiliar de TESTE: cria requisicoes e as leva a qualquer status pelos metodos da raiz
 * (aceitar, recusar, alocar, despachar, confirmarRecebimento, cancelar), sem setters.
 * Assim os testes dos services preparam o cenario pelo mesmo caminho que a aplicacao usa,
 * e nenhum teste consegue montar uma requisicao num estado que o dominio nao permitiria.
 */
public final class RequisicaoDeTeste {

    public static final Long HEMOCENTRO_PADRAO = 7L;

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private static final Instant AGORA = Instant.parse("2026-12-01T10:00:00Z");

    private RequisicaoDeTeste() {
    }

    // requisicao ABERTA com id (no banco o id e gerado; aqui damos um)
    public static Requisicao aberta(Long id, Long hospitalId, TipoHemocomponente tipo, TipoABO abo, FatorRh rh,
                                    double volumeMl, Prioridade prioridade) {
        PedidoDeHemocomponente pedido = new PedidoDeHemocomponente(
            tipo, new TipoSanguineo(abo, rh), new Volume(volumeMl));
        Requisicao requisicao = new Requisicao(hospitalId, pedido, prioridade, null);
        ReflectionTestUtils.setField(requisicao, "id", id);
        return requisicao;
    }

    // atalho: 450 ml de O negativo, prioridade NORMAL
    public static Requisicao aberta(Long id, Long hospitalId, TipoHemocomponente tipo) {
        return aberta(id, hospitalId, tipo, TipoABO.O, FatorRh.NEGATIVO, 450.0, Prioridade.NORMAL);
    }

    public static Requisicao levarPara(Requisicao requisicao, StatusRequisicao status, Long hemocentroId) {
        return levarPara(requisicao, status, hemocentroId, AGORA);
    }

    // leva uma requisicao ABERTA ate o status pedido, passando pelas transicoes do dominio.
    // "quando" e o horario usado no despacho e no recebimento.
    public static Requisicao levarPara(Requisicao requisicao, StatusRequisicao status, Long hemocentroId,
                                       Instant quando) {
        if (status == StatusRequisicao.ABERTA) {
            return requisicao;
        }
        if (status == StatusRequisicao.RECUSADA) {
            requisicao.recusar(hemocentroId, "Estoque insuficiente");
            return requisicao;
        }
        if (status == StatusRequisicao.CANCELADA) {
            requisicao.cancelar();
            return requisicao;
        }

        requisicao.aceitar(hemocentroId, requisicao.pedido().volume());
        if (status == StatusRequisicao.ACEITA) {
            return requisicao;
        }

        requisicao.alocar(List.of(bolsaQueAtende(requisicao, hemocentroId)), HOJE);
        if (status == StatusRequisicao.ALOCADA) {
            return requisicao;
        }

        requisicao.despachar(quando);
        if (status == StatusRequisicao.EM_TRANSITO) {
            return requisicao;
        }

        requisicao.confirmarRecebimento(quando);
        return requisicao;
    }

    // uma bolsa do proprio tipo pedido, no hemocentro que aceitou e longe de vencer
    private static BolsaReservada bolsaQueAtende(Requisicao requisicao, Long hemocentroId) {
        PedidoDeHemocomponente pedido = requisicao.pedido();
        return new BolsaReservada(999L, hemocentroId, pedido.tipo(), pedido.tipoSanguineo(),
                                  pedido.volume(), new Validade(HOJE.plusDays(30)));
    }
}
