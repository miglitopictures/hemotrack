CC = gcc
CFLAGS = -std=c11 -Wall -Wextra -g -I.
LDLIBS = -lm

MODULOS = modelo.c lista_estoque.c fila_requisicoes.c
TESTES = test_modelo test_lista_estoque test_fila_requisicoes

BINARIOS = $(addprefix build/,$(TESTES))

.PHONY: test valgrind clean

test: $(BINARIOS)
	@for t in $(BINARIOS); do ./$$t || exit 1; done

valgrind: $(BINARIOS)
	@for t in $(BINARIOS); do valgrind --leak-check=full --error-exitcode=1 ./$$t || exit 1; done

build/%: tests/%.c $(MODULOS) $(MODULOS:.c=.h) tests/teste_util.h
	@mkdir -p build
	$(CC) $(CFLAGS) -o $@ $< $(MODULOS) $(LDLIBS)

clean:
	rm -rf build