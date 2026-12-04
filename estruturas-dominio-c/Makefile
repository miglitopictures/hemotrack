CC = gcc
CFLAGS = -std=c11 -Wall -Wextra -g -I.
LDLIBS = -lm

MODULOS = modelo.c lista_estoque.c fila_requisicoes.c tabela_hash.c estoque.c compatibilidade.c grafo.c rota.c historico.c alocacao.c
TESTES = test_modelo test_lista_estoque test_fila_requisicoes test_tabela_hash test_estoque test_compatibilidade test_grafo test_roteirizacao test_historico test_alocacao

BINARIOS = $(addprefix build/,$(TESTES))

.PHONY: test valgrind clean

test: $(BINARIOS)
	@status=0; rm -f build/resumo.txt; \
	for t in $(BINARIOS); do \
		./$$t > $$t.log 2>&1 || status=1; \
		cat $$t.log; echo; \
		printf '%-24s %s\n' "$$(basename $$t)" "$$(tail -n 1 $$t.log)" >> build/resumo.txt; \
	done; \
	echo "== Resumo =="; cat build/resumo.txt; exit $$status

valgrind: $(BINARIOS)
	@status=0; rm -f build/resumo.txt; \
	for t in $(BINARIOS); do \
		valgrind --leak-check=full --error-exitcode=1 --log-file=$$t.valgrind ./$$t > $$t.log 2>&1 || status=1; \
		cat $$t.log; echo; \
		erros=$$(grep -o 'ERROR SUMMARY: [0-9]*' $$t.valgrind | grep -o '[0-9]*$$'); \
		printf '%-24s %-36s memoria: %s erro(s)\n' "$$(basename $$t)" "$$(tail -n 1 $$t.log)" "$$erros" >> build/resumo.txt; \
	done; \
	echo "== Resumo =="; cat build/resumo.txt; exit $$status

build/%: tests/%.c $(MODULOS) $(MODULOS:.c=.h) tests/teste_util.h
	@mkdir -p build
	$(CC) $(CFLAGS) -o $@ $< $(MODULOS) $(LDLIBS)

clean:
	rm -rf build