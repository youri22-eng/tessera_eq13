# Motor de Interpretación y Ejecución de Instrucciones — TesseraScript
**Materia:** Lenguajes y Autómatas II (Proyecto Integrador acoplado a TESSERA)

## 1. Descripción del sistema y justificación tecnológica
TesseraScript es un lenguaje formal de comandos integrado a la plataforma **TESSERA**, diseñado para que administradores (`ROLE_ADMIN`) y organizadores (`ROLE_EMPRESA`) operen eventos, boletos, notificaciones internas y correos SMTP mediante instrucciones escritas validadas por un pipeline completo de compilación.

### Justificación del stack equivalente
En lugar de duplicar el sistema en Python/FastAPI/PostgreSQL, el motor se implementó sobre el stack productivo ya existente en Tessera:
- **Backend y compilador:** Java 25 + Spring Boot 4.1.0 (tipado estático, `record` para nodos del AST/tokens/IR y separación limpia de paquetes).
- **Frontend:** React 19 + Vite (reutilizando la hoja de estilos y tokens visuales de Tessera).
- **Persistencia:** MySQL 8 + Flyway (`V1`–`V10`).
- **Pruebas automatizadas:** JUnit 5 (`MotorLenguajeTests.java`).
- **Correo de pruebas:** Mailpit en Docker vía `JavaMailSender` (SMTP puerto `1025`, bandeja web `http://localhost:8025`).

## 2. Arquitectura del módulo (`com.TESSERA.Eq13Tessera.motor`)
El procesamiento del lenguaje está desacoplado de la persistencia y de los servicios externos:
```
Entrada (Consola React)
   -> POST /api/motor/ejecutar (MotorController)
   -> 1. Lexer (Tokenización)
   -> 2. Parser (Validación sintáctica y construcción del AST)
   -> 3. SemanticAnalyzer + SymbolTable (Validación de tipos y operaciones)
   -> 4. IrGenerator (Generación de Código Intermedio TAC)
   -> 5. IrOptimizer (2 optimizaciones con reindexación de saltos)
   -> 6. VirtualMachine -> VmExecutionContext -> JPA (MySQL) / Mailpit SMTP
```

## 3. Gramática formal (EBNF)
```ebnf
programa           = instruccion , { NUEVA_LINEA , instruccion } ;
instruccion        = condicional | instruccion_simple ;
instruccion_simple = accion_evento
                   | accion_boleto
                   | consultar
                   | listar
                   | notificar
                   | enviar_correo ;

accion_evento      = ( "PUBLICAR" | "PAUSAR" | "CANCELAR" ) , IDENTIFICADOR ;
accion_boleto      = ( "FIJAR_PRECIO" | "FIJAR_STOCK" ) , IDENTIFICADOR , "A" , NUMERO ;
consultar          = "CONSULTAR" , IDENTIFICADOR , [ "." , IDENTIFICADOR ] ;
listar             = "LISTAR" , ( "EVENTOS" | "BOLETOS" ) ;
notificar          = "NOTIFICAR" , CADENA ;
enviar_correo      = "ENVIAR" , "CORREO" , "A" , CADENA , "MENSAJE" , CADENA ;

condicional        = "SI" , condicion , "ENTONCES" , instruccion_simple ;
condicion          = IDENTIFICADOR , [ "." , IDENTIFICADOR ] , OPERADOR_REL , valor ;
valor              = ESTADO_LITERAL | NUMERO | CADENA ;
ESTADO_LITERAL     = "PROGRAMADO" | "PAUSADO" | "AGOTADO" | "CANCELADO" ;
OPERADOR_REL       = "==" | "!=" | "<" | ">" | "<=" | ">=" ;
```

## 4. Tokens reconocidos
| Categoría | Tokens |
| :--- | :--- |
| Control de eventos | `COMANDO_PUBLICAR`, `COMANDO_PAUSAR`, `COMANDO_CANCELAR` |
| Control de boletos | `COMANDO_FIJAR_PRECIO`, `COMANDO_FIJAR_STOCK`, `PALABRA_A` |
| Consultas y catálogos | `COMANDO_CONSULTAR`, `COMANDO_LISTAR`, `ENTIDAD_EVENTOS`, `ENTIDAD_BOLETOS` |
| Notificaciones y correo | `COMANDO_NOTIFICAR`, `COMANDO_ENVIAR`, `PALABRA_CORREO`, `PALABRA_MENSAJE` |
| Condicional y operadores | `PALABRA_SI`, `PALABRA_ENTONCES`, `OP_IGUAL`, `OP_DIFERENTE`, `OP_MENOR`, `OP_MAYOR`, `OP_MENOR_IGUAL`, `OP_MAYOR_IGUAL`, `PUNTO` |
| Literales e identificadores | `ESTADO_LITERAL`, `IDENTIFICADOR`, `NUMERO`, `CADENA`, `NUEVA_LINEA`, `EOF` |

## 5. Tabla de símbolos y validaciones semánticas
La tabla de símbolos se construye dinámicamente desde MySQL (`evento`, `boleto_evento`, `zona`):

| Identificador | Tipo | Atributos válidos | Operaciones permitidas |
| :--- | :--- | :--- | :--- |
| `evento<id>` | `EVENTO` | `estado` | `PUBLICAR`, `PAUSAR`, `CANCELAR`, `CONSULTAR` |
| `boleto<id>` | `BOLETO` | `precio`, `stock` | `FIJAR_PRECIO`, `FIJAR_STOCK`, `CONSULTAR` |

Validaciones implementadas:
1. Existencia del identificador dentro del catálogo autorizado del usuario.
2. Compatibilidad estricta entre tipo de entidad y comando (`PUBLICAR boleto1` → error semántico).
3. Validación de dominio numérico (`precio >= 0`, `stock >= 0` y entero).
4. Validación de estructura de correo electrónico en `ENVIAR CORREO`.
5. Comprobación de tipos en condiciones (`estado` solo admite `==`/`!=` contra `ESTADO_LITERAL`; `stock`/`precio` solo admiten comparación contra `NUMERO`).

## 6. Código intermedio (TAC)
Instrucciones definidas en `OpCode`:
- `GET_EVENT_STATE`, `SET_EVENT_STATE`
- `GET_TICKET_ATTR`, `SET_TICKET_PRICE`, `SET_TICKET_STOCK`
- `COMPARE`, `JUMP_IF_FALSE`
- `QUERY_ENTITY`, `LIST_ENTITIES`
- `NOTIFY`, `SEND_EMAIL`, `HALT`

## 7. Optimizaciones implementadas y conservación de comportamiento
1. **Eliminación de instrucciones redundantes (Idempotencia):** elimina asignaciones duplicadas consecutivas (`SET_EVENT_STATE evento2, PAUSADO` repetido). Es segura porque asignar el mismo estado/precio/stock sin operaciones intermedias es idempotente.
2. **Eliminación de asignaciones sobrescritas (*Dead Store Elimination*):** elimina una asignación previa sobre `(entidad, atributo)` cuando otra asignación posterior dentro del mismo bloque básico la sobrescribe sin lecturas (`GET_*`, `QUERY_ENTITY`, `LIST_ENTITIES`) ni saltos en medio.
3. **Barreras de preservación:** nunca se eliminan ni reordenan instrucciones con efectos externos (`NOTIFY`, `SEND_EMAIL`), nunca se cruzan destinos de `JUMP_IF_FALSE`, y las direcciones de salto se reindexan automáticamente tras compactar.

## 8. Ejecución con Docker Compose y pruebas
### Levantar todo el sistema (MySQL + Mailpit + Backend + Frontend)
```bash
docker compose up --build
```
- Frontend: `http://localhost:5173` (ruta de la consola: `/motor`, accesible desde el dashboard de `admin@tessera.com` o `empresa1@tessera.com`, contraseña `Tessera123!`).
- Backend API: `http://localhost:8080`
- Mailpit (bandeja SMTP de pruebas): `http://localhost:8025`

### Ejecutar pruebas automatizadas (JUnit 5)
```bash
cd backend
./mvnw test -Dtest=MotorLenguajeTests
```
