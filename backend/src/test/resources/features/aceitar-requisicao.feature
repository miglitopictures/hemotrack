# language: pt
Funcionalidade: Aceitar requisição só com estoque compatível (HU05, issue #65)
  Como funcionário do hemocentro
  Quero aceitar apenas requisições que consigo atender
  Para que nenhuma requisição fique presa sem poder ser alocada

  Contexto:
    Dado que hoje é "2026-12-01"
    E o hospital pediu 300 ml de "HEMACIAS" "O" "NEGATIVO"

  Cenário: Hemocentro sem bolsa compatível não aceita
    Dado que o estoque tem a bolsa "HC-0008" de "HEMACIAS" "A" "POSITIVO" com 300 ml e validade "2026-12-20"
    Quando o hemocentro tenta aceitar a requisição
    Então o aceite é recusado por estoque insuficiente
    E a requisição continua com status "ABERTA"