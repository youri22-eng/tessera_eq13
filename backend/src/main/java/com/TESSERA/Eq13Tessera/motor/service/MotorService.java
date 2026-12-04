package com.TESSERA.Eq13Tessera.motor.service;

import com.TESSERA.Eq13Tessera.auth.entity.Usuario;
import com.TESSERA.Eq13Tessera.eventos.entity.BoletoEvento;
import com.TESSERA.Eq13Tessera.eventos.entity.Evento;
import com.TESSERA.Eq13Tessera.eventos.entity.Zona;
import com.TESSERA.Eq13Tessera.eventos.repository.BoletoEventoRepository;
import com.TESSERA.Eq13Tessera.eventos.repository.EventoRepository;
import com.TESSERA.Eq13Tessera.eventos.repository.ZonaRepository;
import com.TESSERA.Eq13Tessera.motor.ast.ProgramNode;
import com.TESSERA.Eq13Tessera.motor.dto.EjecutarComandoResponse;
import com.TESSERA.Eq13Tessera.motor.entity.HistorialComando;
import com.TESSERA.Eq13Tessera.motor.entity.NotificacionSistema;
import com.TESSERA.Eq13Tessera.motor.exception.CompilerException;
import com.TESSERA.Eq13Tessera.motor.exception.ExecutionException;
import com.TESSERA.Eq13Tessera.motor.ir.IrGenerator;
import com.TESSERA.Eq13Tessera.motor.ir.IrInstruction;
import com.TESSERA.Eq13Tessera.motor.lexer.Lexer;
import com.TESSERA.Eq13Tessera.motor.lexer.Token;
import com.TESSERA.Eq13Tessera.motor.optimizer.IrOptimizer;
import com.TESSERA.Eq13Tessera.motor.optimizer.OptimizationReport;
import com.TESSERA.Eq13Tessera.motor.parser.Parser;
import com.TESSERA.Eq13Tessera.motor.repository.HistorialComandoRepository;
import com.TESSERA.Eq13Tessera.motor.repository.NotificacionSistemaRepository;
import com.TESSERA.Eq13Tessera.motor.semantic.EntityType;
import com.TESSERA.Eq13Tessera.motor.semantic.SemanticAnalyzer;
import com.TESSERA.Eq13Tessera.motor.semantic.SemanticResult;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolEntry;
import com.TESSERA.Eq13Tessera.motor.semantic.SymbolTable;
import com.TESSERA.Eq13Tessera.motor.vm.VirtualMachine;
import com.TESSERA.Eq13Tessera.motor.vm.VmExecutionContext;
import com.TESSERA.Eq13Tessera.motor.vm.VmResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MotorService {

    private final EventoRepository eventoRepository;
    private final BoletoEventoRepository boletoEventoRepository;
    private final ZonaRepository zonaRepository;
    private final HistorialComandoRepository historialRepository;
    private final NotificacionSistemaRepository notificacionRepository;
    private final MotorMailService motorMailService;
    private final TransactionTemplate transactionTemplate;

    public MotorService(
            EventoRepository eventoRepository,
            BoletoEventoRepository boletoEventoRepository,
            ZonaRepository zonaRepository,
            HistorialComandoRepository historialRepository,
            NotificacionSistemaRepository notificacionRepository,
            MotorMailService motorMailService,
            TransactionTemplate transactionTemplate
    ) {
        this.eventoRepository = eventoRepository;
        this.boletoEventoRepository = boletoEventoRepository;
        this.zonaRepository = zonaRepository;
        this.historialRepository = historialRepository;
        this.notificacionRepository = notificacionRepository;
        this.motorMailService = motorMailService;
        this.transactionTemplate = transactionTemplate;
    }

    public List<SymbolEntry> obtenerTablaSimbolos(Usuario usuario) {
        return construirTablaSimbolos(usuario).obtenerTodos();
    }

    public List<HistorialComando> obtenerHistorial(Usuario usuario) {
        if (esAdmin(usuario)) {
            return historialRepository.findTop20ByOrderByIdDesc();
        }
        return historialRepository.findTop20ByUsuarioIdOrderByIdDesc(usuario.getUsuarioId());
    }

    public List<NotificacionSistema> obtenerNotificaciones(Usuario usuario) {
        if (esAdmin(usuario)) {
            return notificacionRepository.findTop20ByOrderByIdDesc();
        }
        return notificacionRepository.findTop20ByUsuarioIdOrderByIdDesc(usuario.getUsuarioId());
    }
        // EJECUTAR SCRIPT 
    public EjecutarComandoResponse ejecutarScript(String script, Usuario usuario) {
        EjecutarComandoResponse response = new EjecutarComandoResponse();
        SymbolTable symbolTable = construirTablaSimbolos(usuario);
        OptimizationReport optimizationReport = null;

        try {
            // Fase 1a: Análisis Léxico
            Lexer lexer = new Lexer();
            List<Token> tokens = lexer.tokenize(script);
            response.setTokens(tokens);

            // Fase 1b: Análisis Sintáctico y AST
            Parser parser = new Parser(tokens);
            ProgramNode ast = parser.parse();
            response.setAst(ast.toTreeMap());

            // Fase 2: Análisis Semántico y Tabla de Símbolos
            SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
            SemanticResult semanticResult = semanticAnalyzer.analyze(ast, symbolTable);
            response.setAccionesSemanticas(semanticResult.acciones());
            response.setValidacionesSemanticas(semanticResult.validaciones());

            // Fase 3: Generación de Código Intermedio (TAC)
            IrGenerator irGenerator = new IrGenerator();
            List<IrInstruction> irOriginal = irGenerator.generate(ast, symbolTable);
            response.setIrOriginal(irOriginal.stream().map(IrInstruction::toTacString).toList());

            // Fase 4: Optimización (2 técnicas formales)
            IrOptimizer optimizer = new IrOptimizer();
            optimizationReport = optimizer.optimize(irOriginal);
            response.setIrOptimizado(optimizationReport.irOptimizado().stream().map(IrInstruction::toTacString).toList());
            response.setOptimizacionesAplicadas(optimizationReport.optimizacionesAplicadas());
            response.setInstruccionesEliminadas(optimizationReport.instruccionesEliminadas());

            // Fase 5: Ejecución en Máquina Virtual
            final List<IrInstruction> codigoEjecutable = optimizationReport.irOptimizado();
            VmResult vmResult = transactionTemplate.execute(status -> {
                VirtualMachine vm = new VirtualMachine();
                return vm.execute(codigoEjecutable, symbolTable, crearContextoJpa(usuario));
            });

            if (vmResult != null) {
                response.setTrazasEjecucion(vmResult.trazas());
                response.setResultados(vmResult.resultados());
                response.setNotificaciones(vmResult.notificaciones());
            }

            response.setExito(true);
            response.setTablaSimbolos(construirTablaSimbolos(usuario).obtenerTodos());

            guardarHistorial(
                    usuario.getUsuarioId(),
                    script,
                    true,
                    null,
                    "Ejecución exitosa (" + (vmResult != null ? vmResult.resultados().size() : 0) + " resultados).",
                    optimizationReport.irOriginal().size(),
                    optimizationReport.irOptimizado().size()
            );

        } catch (CompilerException ex) {
            response.setExito(false);
            response.setFaseError(ex.getFase());
            response.setMensajeError(ex.getMessage());
            response.setLineaError(ex.getLinea());
            response.setColumnaError(ex.getColumna());
            response.setTablaSimbolos(symbolTable.obtenerTodos());

            guardarHistorial(
                    usuario.getUsuarioId(),
                    script,
                    false,
                    ex.getFase(),
                    ex.getMessage(),
                    optimizationReport != null ? optimizationReport.irOriginal().size() : 0,
                    optimizationReport != null ? optimizationReport.irOptimizado().size() : 0
            );
        }

        return response;
    }

    private SymbolTable construirTablaSimbolos(Usuario usuario) {
        SymbolTable tabla = new SymbolTable();
        List<Evento> eventos = esAdmin(usuario)
                ? eventoRepository.findAll()
                : eventoRepository.findByEmpresaId(usuario.getUsuarioId());

        Map<Long, Evento> eventosPorId = eventos.stream()
                .collect(Collectors.toMap(Evento::getId, Function.identity()));

        for (Evento evento : eventos) {
            tabla.registrar(SymbolEntry.evento(evento.getId(), evento.getNombre(), evento.getEstado()));
        }

        List<BoletoEvento> boletos = eventos.isEmpty()
                ? List.of()
                : boletoEventoRepository.findByEventoIdIn(eventos.stream().map(Evento::getId).toList());

        Map<Long, String> nombresZonas = zonaRepository.findAll().stream()
                .collect(Collectors.toMap(Zona::getId, Zona::getNombre, (a, b) -> a));

        for (BoletoEvento boleto : boletos) {
            Evento ev = eventosPorId.get(boleto.getEventoId());
            String nombreEvento = ev != null ? ev.getNombre() : "Evento #" + boleto.getEventoId();
            String nombreZona = nombresZonas.getOrDefault(boleto.getZonaId(), "Zona #" + boleto.getZonaId());
            String descripcion = nombreEvento + " - " + nombreZona;

            tabla.registrar(SymbolEntry.boleto(
                    boleto.getId(),
                    boleto.getEventoId(),
                    descripcion,
                    boleto.getPrecio(),
                    boleto.getCantidadDisponible()
            ));
        }

        return tabla;
    }

    private VmExecutionContext crearContextoJpa(Usuario usuario) {
        return new VmExecutionContext() {
            @Override
            public String obtenerEstadoEvento(Long eventoId) {
                return eventoRepository.findById(eventoId)
                        .map(Evento::getEstado)
                        .orElseThrow(() -> new ExecutionException("Evento #" + eventoId + " no encontrado."));
            }

            @Override
            public void actualizarEstadoEvento(Long eventoId, String nuevoEstado) {
                Evento ev = eventoRepository.findById(eventoId)
                        .orElseThrow(() -> new ExecutionException("Evento #" + eventoId + " no encontrado."));
                ev.setEstado(nuevoEstado);
                eventoRepository.save(ev);
            }

            @Override
            public BigDecimal obtenerPrecioBoleto(Long boletoId) {
                return boletoEventoRepository.findById(boletoId)
                        .map(BoletoEvento::getPrecio)
                        .orElseThrow(() -> new ExecutionException("Boleto #" + boletoId + " no encontrado."));
            }

            @Override
            public Integer obtenerStockBoleto(Long boletoId) {
                return boletoEventoRepository.findById(boletoId)
                        .map(BoletoEvento::getCantidadDisponible)
                        .orElseThrow(() -> new ExecutionException("Boleto #" + boletoId + " no encontrado."));
            }

            @Override
            public void actualizarPrecioBoleto(Long boletoId, BigDecimal nuevoPrecio) {
                BoletoEvento b = boletoEventoRepository.findById(boletoId)
                        .orElseThrow(() -> new ExecutionException("Boleto #" + boletoId + " no encontrado."));
                b.setPrecio(nuevoPrecio);
                boletoEventoRepository.save(b);
            }

            @Override
            public void actualizarStockBoleto(Long boletoId, Integer nuevoStock) {
                BoletoEvento b = boletoEventoRepository.findById(boletoId)
                        .orElseThrow(() -> new ExecutionException("Boleto #" + boletoId + " no encontrado."));
                b.setCantidadDisponible(nuevoStock);
                boletoEventoRepository.save(b);
            }

            @Override
            public Map<String, Object> consultarEntidad(SymbolEntry entry, String atributoOpcional) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("operacion", "CONSULTAR");
                map.put("identificador", entry.identificador());
                map.put("tipo", entry.tipo().name());
                map.put("descripcion", entry.descripcion());

                if (entry.tipo() == EntityType.EVENTO) {
                    String estadoActual = obtenerEstadoEvento(entry.entidadId());
                    map.put("estado", estadoActual);
                    map.put("mensaje", entry.identificador() + " (" + entry.descripcion() + ") se encuentra en estado " + estadoActual + ".");
                } else {
                    BigDecimal precioActual = obtenerPrecioBoleto(entry.entidadId());
                    Integer stockActual = obtenerStockBoleto(entry.entidadId());
                    map.put("precio", precioActual);
                    map.put("stock", stockActual);
                    if ("precio".equals(atributoOpcional)) {
                        map.put("mensaje", entry.identificador() + ".precio = $" + precioActual);
                    } else if ("stock".equals(atributoOpcional)) {
                        map.put("mensaje", entry.identificador() + ".stock = " + stockActual + " disponibles");
                    } else {
                        map.put("mensaje", entry.identificador() + " (" + entry.descripcion() + "): precio $" + precioActual + ", stock " + stockActual + ".");
                    }
                }
                return map;
            }

            @Override
            public List<Map<String, Object>> listarEntidades(String categoria) {
                SymbolTable tablaActualizada = construirTablaSimbolos(usuario);
                EntityType tipoBuscado = "EVENTOS".equals(categoria) ? EntityType.EVENTO : EntityType.BOLETO;
                return tablaActualizada.obtenerPorTipo(tipoBuscado).stream()
                        .map(e -> {
                            Map<String, Object> item = new LinkedHashMap<>();
                            item.put("identificador", e.identificador());
                            item.put("descripcion", e.descripcion());
                            if (e.tipo() == EntityType.EVENTO) {
                                item.put("estado", e.estado());
                            } else {
                                item.put("precio", e.precio());
                                item.put("stock", e.stock());
                            }
                            return item;
                        })
                        .toList();
            }

            @Override
            public void registrarNotificacion(String mensaje) {
                NotificacionSistema notif = new NotificacionSistema();
                notif.setUsuarioId(usuario.getUsuarioId());
                notif.setMensaje(mensaje);
                notificacionRepository.save(notif);
            }

            @Override
            public String enviarCorreo(String destinatario, String mensaje) {
                return motorMailService.enviarCorreoComando(destinatario, mensaje);
            }
        };
    }

    private void guardarHistorial(
            Long usuarioId,
            String script,
            boolean exito,
            String faseError,
            String resumen,
            int irOrig,
            int irOpt
    ) {
        HistorialComando h = new HistorialComando();
        h.setUsuarioId(usuarioId);
        h.setScript(script);
        h.setExito(exito);
        h.setFaseError(faseError);
        h.setResumen(resumen);
        h.setInstruccionesOriginales(irOrig);
        h.setInstruccionesOptimizadas(irOpt);
        historialRepository.save(h);
    }

    private boolean esAdmin(Usuario usuario) {
        return usuario.getRol() != null && "ADMIN".equalsIgnoreCase(usuario.getRol().getNombre());
    }
}
