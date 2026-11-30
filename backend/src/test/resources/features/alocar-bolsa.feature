# language: pt
Funcionalidade: Alocar bolsas compatíveis a uma requisição aceita (HU06)
  Como técnica de hemoterapia do hemocentro
  Quero alocar apenas bolsas compatíveis e dentro da validade
  Para que o hospital receba sangue seguro

  # desde o #65 o hemocentro so aceita com estoque compativel:
  # o estoque de cada cenario entra antes do aceite
  Contexto:
    Dado que hoje é "2026-12-01"
    E o hospital pediu 300 ml de "HEMACIAS" "O" "NEGATIVO"

  # CA2 da história âncora: o cenário da Parte 2 (seção B.3)
  Cenário: Bolsa que vence hoje não é alocada
    Dado que o estoque tem a bolsa "HC-0001" de "HEMACIAS" "O" "NEGATIVO" com 300 ml e validade "2026-12-01"
    E que o estoque tem a bolsa "HC-0005" de "HEMACIAS" "O" "NEGATIVO" com 300 ml e validade "2026-12-20"
    E o hemocentro aceitou a requisição
    Quando a técnica tenta alocar a bolsa "HC-0001" à requisição
    Então a alocação é recusada por conflito
    E a requisição continua com status "ACEITA"
    E a bolsa "HC-0001" continua "DISPONIVEL"

  # CA1: bolsa compatível e dentro da validade
  Cenário: Bolsa compatível e dentro da validade é alocada
    Dado que o estoque tem a bolsa "HC-0002" de "HEMACIAS" "O" "NEGATIVO" com 300 ml e validade "2026-12-20"
    E o hemocentro aceitou a requisição
    Quando a técnica tenta alocar a bolsa "HC-0002" à requisição
    Então a alocação é aceita
    E a requisição fica com status "ALOCADA"
    E a bolsa "HC-0002" fica "RESERVADO"

  # CA3: incompatível em ABO/Rh
  Cenário: Bolsa A positivo não é alocada para pedido O negativo
    Dado que o estoque tem a bolsa "HC-0003" de "HEMACIAS" "A" "POSITIVO" com 300 ml e validade "2026-12-20"
    E que o estoque tem a bolsa "HC-0006" de "HEMACIAS" "O" "NEGATIVO" com 300 ml e validade "2026-12-20"
    E o hemocentro aceitou a requisição
    Quando a técnica tenta alocar a bolsa "HC-0003" à requisição
    Então a alocação é recusada por conflito
    E a requisição continua com status "ACEITA"
    E a bolsa "HC-0003" continua "DISPONIVEL"

  # CA4: a soma dos volumes escolhidos não cobre o pedido
  # (o estoque cobre, 200 + 200; a técnica escolheu só uma bolsa)
  Cenário: Volume menor que o pedido não é alocado
    Dado que o estoque tem a bolsa "HC-0004" de "HEMACIAS" "O" "NEGATIVO" com 200 ml e validade "2026-12-20"
    E que o estoque tem a bolsa "HC-0007" de "HEMACIAS" "O" "NEGATIVO" com 200 ml e validade "2026-12-20"
    E o hemocentro aceitou a requisição
    Quando a técnica tenta alocar a bolsa "HC-0004" à requisição
    Então a alocação é recusada por volume insuficiente
    E a requisição continua com status "ACEITA"
    E a bolsa "HC-0004" continua "DISPONIVEL"