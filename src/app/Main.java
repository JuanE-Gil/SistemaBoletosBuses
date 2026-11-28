package app;

import model.Cliente;
import model.Maleta;
import model.Cliente;
import model.Maleta;
import model.Ruta;
import service.GestorVentas;
import service.Reportes;
import util.Validador;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        GestorVentas gestor = new GestorVentas();
        cargarDatosDemo(gestor);

        int op;
        do {
            mostrarMenu();
            op = Validador.leerEntero(sc, "Opción: ");
            limpiar(); // la acción elegida parte de pantalla limpia
            switch (op) {
                case 1:
                    submenuConsultas(sc, gestor);
                    break;
                case 2:
                    submenuBoletos(sc, gestor);
                    break;
                case 3:
                    submenuRegistro(sc, gestor);
                    break;
                case 4:
                    submenuReportes(sc, gestor);
                    break;
                case 0:
                    System.out.println("Hasta pronto.");
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        } while (op != 0);
    }

    private static final int ANCHO_MENU = 40;

    private static void mostrarMenu() {
        System.out.println();
        System.out.println(linea('='));
        System.out.println(centrar("SISTEMA DE VENTA DE BOLETOS"));
        System.out.println(linea('='));
        String[] opciones = {"Consultas", "Boletos", "Registro", "Reportes"};
        for (int i = 0; i < opciones.length; i++)
            System.out.println(opcion(i + 1, opciones[i]));
        System.out.println(linea('-'));
        System.out.println(opcion(0, "Salir"));
        System.out.println(linea('='));
    }

    // imprime un submenú con sus opciones numeradas (0 = volver) y devuelve la elegida
    private static int submenu(Scanner sc, String titulo, String... opciones) {
        System.out.println();
        System.out.println(linea('='));
        System.out.println(centrar(titulo));
        System.out.println(linea('='));
        for (int i = 0; i < opciones.length; i++)
            System.out.println(opcion(i + 1, opciones[i]));
        System.out.println(linea('-'));
        System.out.println(opcion(0, "Volver"));
        System.out.println(linea('='));
        int op = Validador.leerEntero(sc, "Opción: ");
        limpiar(); // la opción elegida parte de pantalla limpia
        return op;
    }

    private static String linea(char c) {
        return String.valueOf(c).repeat(ANCHO_MENU);
    }

    // número a la izquierda, etiqueta en la misma columna para todas las opciones
    private static String opcion(int numero, String texto) {
        return String.format("%-9s%s", numero + ".", texto);
    }

    private static String centrar(String texto) {
        int pad = Math.max(0, (ANCHO_MENU - texto.length()) / 2);
        return " ".repeat(pad) + texto;
    }

    // cls de Windows: espera a que termine para que el menú no se dibuje antes de borrar
    private static void limpiar() {
        try {
            new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
        } catch (Exception ignored) {
            // sin consola (pipes) no hay nada que limpiar
        }
    }

    private static void submenuConsultas(Scanner sc, GestorVentas g) {
        int op;
        do {
            op = submenu(sc, "CONSULTAS", "Ver viajes", "Buscar viajes (origen/destino)", "Ver mapa de asientos");
            switch (op) {
                case 1:
                    System.out.println(g.listarViajes());
                    break;
                case 2:
                    Consultas.buscar(sc, g);
                    break;
                case 3:
                    Consultas.verMapa(sc, g);
                    break;
                case 0:
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        } while (op != 0);
    }

    private static void submenuBoletos(Scanner sc, GestorVentas g) {
        int op;
        do {
            op = submenu(sc, "BOLETOS", "Vender boleto", "Anular boleto", "Reprogramar boleto");
            switch (op) {
                case 1:
                    Boletos.vender(sc, g);
                    break;
                case 2:
                    Boletos.anular(sc, g);
                    break;
                case 3:
                    Boletos.reprogramar(sc, g);
                    break;
                case 0:
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        } while (op != 0);
    }

    private static void submenuRegistro(Scanner sc, GestorVentas g) {
        int op;
        do {
            op = submenu(sc, "REGISTRO", "Registrar bus", "Registrar viaje");
            switch (op) {
                case 1:
                    Registro.registrarBus(sc, g);
                    break;
                case 2:
                    Registro.registrarViaje(sc, g);
                    break;
                case 0:
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        } while (op != 0);
    }

    private static void submenuReportes(Scanner sc, GestorVentas g) {
        int op;
        do {
            op = submenu(sc, "REPORTES", "Reporte de ventas", "Reporte por ruta", "Reporte por fecha");
            switch (op) {
                case 1:
                    System.out.println(Reportes.total(g.getBoletos()));
                    break;
                case 2:
                    System.out.println(Reportes.porRuta(g.getBoletos()));
                    break;
                case 3:
                    System.out.println(Reportes.porFecha(g.getBoletos()));
                    break;
                case 0:
                    break;
                default:
                    System.out.println("Opción inválida.");
            }
        } while (op != 0);
    }

    private static void cargarDatosDemo(GestorVentas g) {
        // --- FLOTA Y RUTAS ---
        // Flota base existente (placa, filas, columnas)
        g.agregarBus("ABC-123", 5, 4);
        g.agregarBus("XYZ-789", 5, 4);
        g.agregarBus("LP-101", 6, 4);

        // Flota adicional para pruebas de capacidad y nuevas rutas
        g.agregarBus("MNO-456", 5, 4); // Capacidad: 20 asientos
        g.agregarBus("PQR-888", 4, 4); // Capacidad: 16 asientos

        // --- VIAJES ---
        // Viajes base existentes
        g.agregarViaje("V001", new Ruta("Lima", "Arequipa", 80), "ABC-123", "15/11/2026", "20:00");
        g.agregarViaje("V002", new Ruta("Lima", "Trujillo", 60), "XYZ-789", "16/11/2026", "22:30");
        g.agregarViaje("V003", new Ruta("Lima", "Cusco", 120), "LP-101", "20/11/2026", "08:15");

        // Nuevos viajes programados (IDs únicos y fechas futuras posteriores a la actual)
        g.agregarViaje("V004", new Ruta("Lima", "Piura", 95), "MNO-456", "05/12/2026", "19:30");
        g.agregarViaje("V005", new Ruta("Lima", "Huancayo", 50), "PQR-888", "08/12/2026", "07:00");
        g.agregarViaje("V006", new Ruta("Arequipa", "Cusco", 70), "ABC-123", "12/12/2026", "21:15");

        // --- BOLETOS VENDIDOS ---
        // Nota de negocio: Límite estándar por maleta = 25 kg.
        // Recargo por sobrepeso = (peso - 25) * S/ 5.0 por cada kg adicional.

        // B1: caso básico — 1 maleta sin sobrepeso, EFECTIVO
        //     monto = 80 + 0 = S/ 80.0
        Cliente ana = new Cliente("71234567", "Ana", "Torres", "ana@mail.com", "987654321");
        g.venderBoleto("V001", ana, 1, 1, "EFECTIVO",
                new Maleta[]{ new Maleta(20) }, "10/11/2026");

        // B2: sobrepeso — 30 kg → (30-25)*5 = S/ 25 extra, TARJETA
        //     monto = 60 + 25 = S/ 85.0
        Cliente luis = new Cliente("76543210", "Luis", "Rios", "luis@mail.com", "12345678");
        g.venderBoleto("V002", luis, 2, 3, "TARJETA",
                new Maleta[]{ new Maleta(30) }, "11/11/2026");

        // B3: 2 maletas (una con sobrepeso) — YAPE
        //     monto = 120 + 0 + 50 = S/ 170.0 [35 kg → (35-25)*5 = 50]
        g.venderBoleto("V003", ana, 3, 2, "YAPE",
                new Maleta[]{ new Maleta(20), new Maleta(35) }, "12/11/2026");

        // B4: sin equipaje... no existe: siempre va ≥1 maleta (regla del sistema)
        //     así que ejemplo con maleta mínima 1 kg
        //     monto = 120 + 0 = S/ 120.0
        Cliente maria = new Cliente("45678912", "Maria", "Quispe", "maria@mail.com", "911222333");
        g.venderBoleto("V003", maria, 4, 4, "EFECTIVO",
                new Maleta[]{ new Maleta(1) }, "12/11/2026");

        // B5: otro boleto en el mismo viaje (distinto asiento), 2 maletas ambas normales
        //     monto = 60 + 0 + 0 = S/ 60.0
        Cliente jose = new Cliente("11223344", "Jose", "Garcia", "jose@mail.com", "933444555");
        g.venderBoleto("V002", jose, 1, 4, "TARJETA",
                new Maleta[]{ new Maleta(10), new Maleta(25) }, "13/11/2026");

        // --- NUEVOS ESCENARIOS DE PRUEBA ---

        // B6: Venta estándar — 1 maleta ligera (12.5 kg <= 25 kg), pago en EFECTIVO
        //     monto = 95 (tarifa base) + 0 = S/ 95.0
        Cliente carlos = new Cliente("88990011", "Carlos", "Mendoza", "carlos@mail.com", "944555666");
        g.venderBoleto("V004", carlos, 1, 1, "EFECTIVO",
                new Maleta[]{ new Maleta(12.5) }, "28/11/2026");

        // B7: Venta con sobrepeso — 1 maleta excedida (26.0 kg → (26-25)*5 = S/ 5 extra), pago con TARJETA
        //     monto = 50 (tarifa base) + 5 = S/ 55.0
        Cliente sofia = new Cliente("22334455", "Sofia", "Vargas", "sofia@mail.com", "955666777");
        g.venderBoleto("V005", sofia, 2, 2, "TARJETA",
                new Maleta[]{ new Maleta(26.0) }, "29/11/2026");

        // B8: Venta múltiple — 2 maletas dentro del límite (10.0 kg y 18.0 kg), pago con YAPE
        //     monto = 70 (tarifa base) + 0 + 0 = S/ 70.0
        Cliente diego = new Cliente("33445566", "Diego", "Castro", "diego@mail.com", "966777888");
        g.venderBoleto("V006", diego, 3, 1, "YAPE",
                new Maleta[]{ new Maleta(10.0), new Maleta(18.0) }, "30/11/2026");

        // B9: Venta combinada — Cliente frecuente (Ana), equipaje mixto (15.0 kg normal + 28.0 kg sobrepeso), pago con PLIN
        //     monto = 95 (tarifa base) + 0 + 15 [(28-25)*5] = S/ 110.0
        g.venderBoleto("V004", ana, 2, 4, "PLIN",
                new Maleta[]{ new Maleta(15.0), new Maleta(28.0) }, "01/12/2026");
    }
}
