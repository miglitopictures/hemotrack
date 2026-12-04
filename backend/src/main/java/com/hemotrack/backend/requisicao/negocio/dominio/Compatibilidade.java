package com.hemotrack.backend.requisicao.negocio.dominio;

import com.hemotrack.backend.compartilhado.FatorRh;
import com.hemotrack.backend.compartilhado.TipoABO;
import com.hemotrack.backend.compartilhado.TipoHemocomponente;

/**
 * Regras didaticas de compatibilidade ABO/Rh (HU06)
 */
public final class Compatibilidade {

    private static final boolean T = true;
    private static final boolean F = false;

    // Matriz [componente][doador][receptor]. O componente segue a ordem do enum TipoHemocomponente
    // (HEMACIAS, PLASMA, PLAQUETAS, CRIOPRECIPITADO); linhas e colunas seguem indice():
    // A+, A-, B+, B-, AB+, AB-, O+, O-. E a mesma tabela da versao em C (compatibilidade.c).
    // hemacias: tipos iguais sao compativeis, O doa para todos e AB recebe de todos.
    // plasma e crioprecipitado: o inverso das hemacias. AB doa para todos e O recebe de todos; o Rh nao conta.
    // plaquetas: ABO do plasma e Rh das hemacias (Rh negativo doa para todos; Rh positivo so para Rh positivo).
    private static final boolean[][][] MATRIZ = {
        {
            {T, F, F, F, T, F, F, F},
            {T, T, F, F, T, T, F, F},
            {F, F, T, F, T, F, F, F},
            {F, F, T, T, T, T, F, F},
            {F, F, F, F, T, F, F, F},
            {F, F, F, F, T, T, F, F},
            {T, F, T, F, T, F, T, F},
            {T, T, T, T, T, T, T, T},
        },
        {
            {T, T, F, F, F, F, T, T},
            {T, T, F, F, F, F, T, T},
            {F, F, T, T, F, F, T, T},
            {F, F, T, T, F, F, T, T},
            {T, T, T, T, T, T, T, T},
            {T, T, T, T, T, T, T, T},
            {F, F, F, F, F, F, T, T},
            {F, F, F, F, F, F, T, T},
        },
        {
            {T, F, F, F, F, F, T, F},
            {T, T, F, F, F, F, T, T},
            {F, F, T, F, F, F, T, F},
            {F, F, T, T, F, F, T, T},
            {T, F, T, F, T, F, T, F},
            {T, T, T, T, T, T, T, T},
            {F, F, F, F, F, F, T, F},
            {F, F, F, F, F, F, T, T},
        },
        {
            {T, T, F, F, F, F, T, T},
            {T, T, F, F, F, F, T, T},
            {F, F, T, T, F, F, T, T},
            {F, F, T, T, F, F, T, T},
            {T, T, T, T, T, T, T, T},
            {T, T, T, T, T, T, T, T},
            {F, F, F, F, F, F, T, T},
            {F, F, F, F, F, F, T, T},
        },
    };

    private Compatibilidade() {
    }

    // Complexidade: O(1). Calcula os dois indices e le uma posicao da matriz, sem laco; o custo e o
    // mesmo para qualquer tipo e qualquer tamanho de estoque.
    public static boolean podeReceber(TipoHemocomponente tipo,
                                      TipoABO aboDoador, FatorRh rhDoador,
                                      TipoABO aboReceptor, FatorRh rhReceptor) {
        return MATRIZ[tipo.ordinal()][indice(aboDoador, rhDoador)][indice(aboReceptor, rhReceptor)];
    }

    // Mesma conta da versao em C (indiceTipoSanguineo): abo * 2 + rh, de A+ = 0 ate O- = 7.
    private static int indice(TipoABO abo, FatorRh rh) {
        return abo.ordinal() * 2 + rh.ordinal();
    }
}