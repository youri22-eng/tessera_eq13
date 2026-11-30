package com.TESSERA.Eq13Tessera.motor;

import com.TESSERA.Eq13Tessera.motor.ast.ProgramNode;
import com.TESSERA.Eq13Tessera.motor.exception.LexicalException;
import com.TESSERA.Eq13Tessera.motor.exception.SemanticException;
import com.TESSERA.Eq13Tessera.motor.exception.SyntaxException;
import com.TESSERA.Eq13Tessera.motor.ir.IrGenerator;
import com.TESSERA.Eq13Tessera.motor.ir.IrInstruction;
import com.TESSERA.Eq13Tessera.motor.lexer.Lexer;
import com.TESSERA.Eq13Tessera.motor.lexer.Token;
import com.TESSERA.Eq13Tessera.motor.optimizer.IrOptimizer;
import com.TESSERA.Eq13Tessera.motor.optimizer.OptimizationReport;
import com.TESSERA.Eq13Tessera.motor.parser.Parser;
import com.TESSERA.Eq13Tessera.motor.semantic.EntityType;
import com.TESSERA.Eq13Tessera.motor.semantic.SemanticAnalyzer;
import com.TESSERA.Eq13Tessera.motor.semantic.SemanticResult;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolEntry;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolTable;
import com.TESSERA.Eq13Tessera.motor.vm.VirtualMachine;
import com.TESSERA.Eq13Tessera.motor.vm.VmExecutionContext;
import com.TESSERA.Eq13Tessera.motor.vm.VmResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas automatizadas del pipeline completo de TesseraScript:
 * Lexer -> Parser/AST -> Analizador Semántico -> Generador IR -> Optimizador -> VM.
 */
class MotorLenguajeTests {

    private Lexer lexer;
    private SemanticAnalyzer semanticAnalyzer;
    private IrGenerator irGenerator;
    private IrOptimizer optimizer;
    private VirtualMachine vm;
    private SymbolTable symbolTable;

    @BeforeEach
    void setUp() {
        lexer = new Lexer();
        semanticAnalyzer = new SemanticAnalyzer();
        irGenerator = new IrGenerator();
        optimizer = new IrOptimizer();
        vm = new VirtualMachine();

        symbolTable = new SymbolTable();
        symbolTable.registrar(SymbolEntry.evento(1L, "Festival de Verano", "AGOTADO"));
        symbolTable.registrar(SymbolEntry.evento(2L, "Concierto Sinfónico", "PROGRAMADO"));
        symbolTable.registrar(SymbolEntry.boleto(1L, 1L, "Festival de Verano - VIP", new BigDecimal("1200.00"), 8));
        symbolTable.registrar(SymbolEntry.boleto(2L, 2L, "Concierto Sinfónico - General", new BigDecimal("450.00"), 100));
    }

    // --- Contexto en memoria para probar la VM sin depender de MySQL ---
    static class InMemoryContext implements VmExecutionContext {
        final Map<Long, String> estadosEvento = new HashMap<>();
        final Map<Long, BigDecimal> preciosBoleto = new HashMap<>();
        final Map<Long, Integer> stocksBoleto = new HashMap<>();
        final List<String> notificaciones = new ArrayList<>();
        final List<String> correos = new ArrayList<>();

        InMemoryContext() {
            estadosEvento.put(1L, "AGOTADO");
            estadosEvento.put(2L, "PROGRAMADO");
            preciosBoleto.put(1L, new BigDecimal("1200.00"));
            preciosBoleto.put(2L, new BigDecimal("450.00"));
            stocksBoleto.put(1L, 8);
            stocksBoleto.put(2L, 100);
        }

        @Override public String obtenerEstadoEvento(Long id) { return estadosEvento.get(id); }
        @Override public void actualizarEstadoEvento(Long id, String st) { estadosEvento.put(id, st); }
        @Override public BigDecimal obtenerPrecioBoleto(Long id) { return preciosBoleto.get(id); }
        @Override public Integer obtenerStockBoleto(Long id) { return stocksBoleto.get(id); }
        @Override public void actualizarPrecioBoleto(Long id, BigDecimal p) { preciosBoleto.put(id, p); }
        @Override public void actualizarStockBoleto(Long id, Integer s) { stocksBoleto.put(id, s); }

        @Override
        public Map<String, Object> consultarEntidad(SymbolEntry entry, String atributoOpcional) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("operacion", "CONSULTAR");
            res.put("identificador", entry.identificador());
            if (entry.tipo() == EntityType.EVENTO) {
                res.put("estado", estadosEvento.get(entry.entidadId()));
            } else {
                res.put("precio", preciosBoleto.get(entry.entidadId()));
                res.put("stock", stocksBoleto.get(entry.entidadId()));
            }
            return res;
        }

        @Override
        public List<Map<String, Object>> listarEntidades(String categoria) {
            return List.of(Map.of("categoria", categoria, "total", 2));
        }

        @Override
        public void registrarNotificacion(String mensaje) {
            notificaciones.add(mensaje);
        }

        @Override
        public String enviarCorreo(String destinatario, String mensaje) {
            correos.add(destinatario + ":" + mensaje);
            return "Correo enviado a " + destinatario;
        }
    }

    private VmResult ejecutarPipelineCompleto(String script, InMemoryContext ctx) {
        List<Token> tokens = lexer.tokenize(script);
        ProgramNode ast = new Parser(tokens).parse();
        semanticAnalyzer.analyze(ast, symbolTable);
        List<IrInstruction> ir = irGenerator.generate(ast, symbolTable);
        OptimizationReport opt = optimizer.optimize(ir);
        return vm.execute(opt.irOptimizado(), symbolTable, ctx);
    }

    @Test
    @DisplayName("1. Error léxico: carácter '@' no reconocido")
    void debeDetectarErrorLexico() {
        LexicalException ex = assertThrows(LexicalException.class, () -> lexer.tokenize("PUBLICAR evento2@"));
        assertEquals("LEXICO", ex.getFase());
        assertTrue(ex.getMessage().contains("@"));
    }

    @Test
    @DisplayName("2. Error sintáctico: falta identificador después de PUBLICAR")
    void debeDetectarErrorSintactico() {
        List<Token> tokens = lexer.tokenize("PUBLICAR");
        SyntaxException ex = assertThrows(SyntaxException.class, () -> new Parser(tokens).parse());
        assertEquals("SINTACTICO", ex.getFase());
    }

    @Test
    @DisplayName("3. Error semántico: identificador inexistente en tabla de símbolos")
    void debeDetectarEntidadInexistente() {
        ProgramNode ast = new Parser(lexer.tokenize("PUBLICAR evento99")).parse();
        SemanticException ex = assertThrows(SemanticException.class, () -> semanticAnalyzer.analyze(ast, symbolTable));
        assertEquals("SEMANTICO", ex.getFase());
        assertTrue(ex.getMessage().contains("evento99"));
    }

    @Test
    @DisplayName("4. Error semántico: operación incompatible entre EVENTO y BOLETO")
    void debeDetectarOperacionIncompatible() {
        ProgramNode ast1 = new Parser(lexer.tokenize("PUBLICAR boleto1")).parse();
        SemanticException ex1 = assertThrows(SemanticException.class, () -> semanticAnalyzer.analyze(ast1, symbolTable));
        assertTrue(ex1.getMessage().contains("BOLETO"));

        ProgramNode ast2 = new Parser(lexer.tokenize("FIJAR_PRECIO evento2 A 500")).parse();
        SemanticException ex2 = assertThrows(SemanticException.class, () -> semanticAnalyzer.analyze(ast2, symbolTable));
        assertTrue(ex2.getMessage().contains("EVENTO"));
    }

    @Test
    @DisplayName("5. Error semántico: estructura de correo inválida y tipos incompatibles en SI")
    void debeValidarCorreoYTiposEnCondicion() {
        ProgramNode astEmail = new Parser(lexer.tokenize("ENVIAR CORREO A \"correo-malo\" MENSAJE \"Hola\"")).parse();
        assertThrows(SemanticException.class, () -> semanticAnalyzer.analyze(astEmail, symbolTable));

        ProgramNode astTipo = new Parser(lexer.tokenize("SI boleto1.stock == AGOTADO ENTONCES NOTIFICAR \"Error\"")).parse();
        assertThrows(SemanticException.class, () -> semanticAnalyzer.analyze(astTipo, symbolTable));
    }

    @Test
    @DisplayName("6. Comandos de control de eventos, boletos, consulta, listado, notificación y correo")
    void debeEjecutarComandosPrincipalesCorrectamente() {
        InMemoryContext ctx = new InMemoryContext();
        String script = """
                PAUSAR evento2
                FIJAR_PRECIO boleto1 A 950.50
                FIJAR_STOCK boleto1 A 25
                CONSULTAR evento2
                LISTAR EVENTOS
                NOTIFICAR "Ajuste aplicado"
                ENVIAR CORREO A "cliente1@tessera.com" MENSAJE "Evento actualizado"
                """;

        VmResult result = ejecutarPipelineCompleto(script, ctx);

        assertEquals("PAUSADO", ctx.obtenerEstadoEvento(2L));
        assertEquals(new BigDecimal("950.50"), ctx.obtenerPrecioBoleto(1L));
        assertEquals(25, ctx.obtenerStockBoleto(1L));
        assertEquals(List.of("Ajuste aplicado"), ctx.notificaciones);
        assertEquals(List.of("cliente1@tessera.com:Evento actualizado"), ctx.correos);
        assertFalse(result.trazas().isEmpty());
    }

    @Test
    @DisplayName("7. Ejecución condicional SI ... ENTONCES (rama verdadera y rama falsa)")
    void debeEvaluarCondicionalesCorrectamente() {
        InMemoryContext ctx = new InMemoryContext();
        String script = """
                SI evento1 == AGOTADO ENTONCES NOTIFICAR "Evento 1 agotado"
                SI boleto1.stock < 10 ENTONCES FIJAR_PRECIO boleto1 A 1500
                SI evento2 == CANCELADO ENTONCES NOTIFICAR "No debe ejecutarse"
                """;

        ejecutarPipelineCompleto(script, ctx);

        assertEquals(List.of("Evento 1 agotado"), ctx.notificaciones);
        assertEquals(new BigDecimal("1500"), ctx.obtenerPrecioBoleto(1L));
    }

    @Test
    @DisplayName("8. Optimizaciones 1 y 2 reducen instrucciones y conservan el resultado exacto")
    void debeOptimizarYConservarSemantica() {
        String script = """
                PAUSAR evento2
                PAUSAR evento2
                PUBLICAR evento2
                FIJAR_PRECIO boleto2 A 400
                FIJAR_PRECIO boleto2 A 600
                SI evento2 == PROGRAMADO ENTONCES NOTIFICAR "Publicado tras optimización"
                """;

        List<Token> tokens = lexer.tokenize(script);
        ProgramNode ast = new Parser(tokens).parse();
        SemanticResult sem = semanticAnalyzer.analyze(ast, symbolTable);
        assertFalse(sem.acciones().isEmpty());

        List<IrInstruction> irOriginal = irGenerator.generate(ast, symbolTable);
        OptimizationReport report = optimizer.optimize(irOriginal);

        // Debe eliminar el duplicado PAUSAR, el PAUSAR sobrescrito por PUBLICAR y el precio 400 sobrescrito por 600
        assertEquals(3, report.instruccionesEliminadas());
        assertTrue(report.irOptimizado().size() < report.irOriginal().size());
        assertFalse(report.optimizacionesAplicadas().isEmpty());

        // Equivalencia semántica: ejecutar IR original vs IR optimizado produce exactamente el mismo estado final
        InMemoryContext ctxOriginal = new InMemoryContext();
        InMemoryContext ctxOptimizado = new InMemoryContext();

        vm.execute(report.irOriginal(), symbolTable, ctxOriginal);
        vm.execute(report.irOptimizado(), symbolTable, ctxOptimizado);

        assertEquals(ctxOriginal.estadosEvento, ctxOptimizado.estadosEvento);
        assertEquals(ctxOriginal.preciosBoleto, ctxOptimizado.preciosBoleto);
        assertEquals(ctxOriginal.stocksBoleto, ctxOptimizado.stocksBoleto);
        assertEquals(ctxOriginal.notificaciones, ctxOptimizado.notificaciones);
    }

    @Test
    @DisplayName("9. Barrera de seguridad: nunca elimina ni fusiona NOTIFY ni SEND_EMAIL")
    void noDebeEliminarEfectosExternos() {
        String script = """
                NOTIFICAR "Alerta 1"
                NOTIFICAR "Alerta 1"
                ENVIAR CORREO A "admin@tessera.com" MENSAJE "Prueba"
                ENVIAR CORREO A "admin@tessera.com" MENSAJE "Prueba"
                """;

        ProgramNode ast = new Parser(lexer.tokenize(script)).parse();
        semanticAnalyzer.analyze(ast, symbolTable);
        List<IrInstruction> irOriginal = irGenerator.generate(ast, symbolTable);
        OptimizationReport report = optimizer.optimize(irOriginal);

        assertEquals(0, report.instruccionesEliminadas());
        assertEquals(irOriginal.size(), report.irOptimizado().size());
    }
}
