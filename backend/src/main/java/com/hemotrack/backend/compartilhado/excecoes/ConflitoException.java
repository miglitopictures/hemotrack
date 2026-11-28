package com.hemotrack.backend.compartilhado.excecoes;

public class ConflitoException extends RuntimeException{
    private final String codigo;
    private final String titulo;

    public ConflitoException(String codigo, String titulo, String detalhe) {
        super(detalhe);
        this.codigo = codigo;
        this.titulo = titulo;
    }

    public String getCodigo() { return codigo; }
    public String getTitulo() { return titulo; }

    public static ConflitoException cnpjDuplicado(String cnpj) {
        ConflitoException cnpjEexception = new ConflitoException("cnpj-duplicado",
                                                            "CNPJ já está cadastrado",
                                                            "Já existe instituição com o CNPJ " + cnpj + ".");
        return cnpjEexception;
    }

    public static ConflitoException emailEmUso(String email) {
        ConflitoException emailEexception = new ConflitoException("email-em-uso",
                                                            "E-mail já em uso",
                                                            "Já existe usuário com o e-mail " + email + ".");
        return emailEexception;
    }

    public static ConflitoException instituicaoJaAprovada(Long id) {
        ConflitoException instituicaJaAprovadaException = new ConflitoException("instituicao-ja-aprovada",
                                                            "Instituição já aprovada",
                                                            "A instituição " + id + " já está aprovada.");
        return instituicaJaAprovadaException;
    }

    public static ConflitoException codigoBolsaEmUso(String codigo) {
        return new ConflitoException("codigo-bolsa-em-uso",
                                     "Código de bolsa já cadastrado",
                                     "Já existe bolsa com o código " + codigo + ".");
    }

    public static ConflitoException tentouDesativarAdmin (Long id) {
        ConflitoException tentouDesativarAdminException = new ConflitoException("tentou-desativar-admin",
                                                                                "Admin não pode ser desativado.",
                                                                                "Usuario " + id + " é administrador da instituição e não pode ser desativado.");
        return  tentouDesativarAdminException;
    }

    // I2: transicao de status fora do fluxo permitido
    public static ConflitoException transicaoInvalida(String detalhe) {
        return new ConflitoException("transicao-invalida", "Operação não permitida no status atual", detalhe);
    }

    // I5/I6: bolsa de outro hemocentro, incompativel, reservada ou vencida
    public static ConflitoException bolsaNaoServe(String detalhe) {
        return new ConflitoException("bolsa-nao-serve", "Bolsa não serve para a requisição", detalhe);
    }
}