# ─────────────────────────────────────────────────────────────────────────────
# Makefile — Compilador Educacional em Java
# ─────────────────────────────────────────────────────────────────────────────

JAVAC  = javac
JAVA   = java
SRC    = src/main/java
TEST   = src/test/java
BUILD  = build/classes
JAROUT = compiler.jar

SOURCES := $(shell find $(SRC) -name "*.java")
TESTS   := $(shell find $(TEST) -name "*.java")

.PHONY: all compile test run clean jar help

## Compila todos os fontes
compile:
	@mkdir -p $(BUILD)
	$(JAVAC) -d $(BUILD) --enable-preview --release 17 $(SOURCES) $(TESTS)
	@echo "✓ Compilação concluída"

## Executa os testes
test: compile
	$(JAVA) --enable-preview -cp $(BUILD) compiler.CompilerTest

## Compila e executa um arquivo .src
## Uso: make run FILE=examples/fibonacci.src
run: compile
	$(JAVA) --enable-preview -cp $(BUILD) compiler.Compiler -tokens -ast -ir -optimize $(FILE)

## Executa com todas as flags de debug
debug: compile
	$(JAVA) --enable-preview -cp $(BUILD) compiler.Compiler \
		-tokens -ast -symbols -ir -optimize \
		-o output.s $(FILE)

## Gera um JAR executável
jar: compile
	jar --create --file $(JAROUT) \
		--main-class compiler.Compiler \
		-C $(BUILD) .
	@echo "✓ JAR gerado: $(JAROUT)"
	@echo "  Uso: java -jar $(JAROUT) programa.src"

## Remove arquivos de build
clean:
	rm -rf build/ $(JAROUT) output.s

## Ajuda
help:
	@echo "Targets disponíveis:"
	@echo "  make compile            Compila o projeto"
	@echo "  make test               Executa os testes"
	@echo "  make run FILE=prog.src  Compila um arquivo .src"
	@echo "  make debug FILE=p.src   Compila com todas as flags de debug"
	@echo "  make jar                Gera um JAR executável"
	@echo "  make clean              Remove arquivos de build"
