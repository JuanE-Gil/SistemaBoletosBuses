package app;

import exceptions.AsientoOcupadoException;
import model.*;
import service.GestorVentas;
import service.Reportes;
import util.Validador;

import java.util.Scanner;

// flujos del submenǧ Boletos
public class Boletos {
    private static final String[] MEDIOS_DE_PAGO = {"EFECTIVO", "TARJETA", "YAPE"};

    public static void vender(Scanner sc, GestorVentas g) {
        System.out.print("C��digo de viaje: ");
        String cod = sc.nextLine().trim();
        Viaje viaje = g.buscarViaje(cod);
        if (viaje == null) {
            System.out.println("Viaje no encontrado.");
            return;
        }
        System.out.print("DNI: ");
        String dni = sc.nextLine().trim();
        if (!Validador.validarDni(dni)) {
            System.out.println("DNI invǭlido (8 d��gitos).");
            return;
        }
        System.out.print("Nombre: ");
        String nombre = sc.nextLine().trim();
        System.out.print("Apellido: ");
        String apellido = sc.nextLine().trim();
        System.out.print("Correo: ");
        String correo = sc.nextLine().trim();
        if (!Validador.validarCorreo(correo)) {
            System.out.println("Correo invǭlido.");
            return;
        }
        System.out.print("TelǸfono: ");
        String telefono = sc.nextLine().trim();

        // el mapa se muestra antes de elegir y el asiento se valida al momento (reintenta hasta acertar)
        System.out.println(viaje.mapaAsientos());
        int[] asiento = pedirAsiento(sc, viaje.getBus());
        Maleta[] maletas = pedirMaletas(sc, g, cod);
        int medio = elegirMedioPago(sc);

        try {
            Cliente cliente = new Cliente(dni, nombre, apellido, correo, telefono);
            Boleto b = g.venderBoleto(cod, cliente, asiento[0], asiento[1], MEDIOS_DE_PAGO[medio - 1], maletas);
            System.out.println("\n" + Reportes.boleta(b));
        } catch (AsientoOcupadoException | IllegalArgumentException | IllegalStateException e) {
            System.out.println("No se pudo vender: " + e.getMessage());
        }
    }

    // lee el asiento como c��digo del mapa (ej. F2C3) y valida formato, rango y libertad en el momento
    private static int[] pedirAsiento(Scanner sc, Bus bus) {
        while (true) {
            System.out.print("Asiento (ej. F2C3): ");
            String s = sc.nextLine().trim().toUpperCase();
            if (!s.matches("F\\d{1,3}C\\d{1,3}")) {
                System.out.println("Formato invǭlido. Use el c��digo del mapa (ej. F2C3).");
                continue;
            }
            int fila = Integer.parseInt(s.substring(1, s.indexOf('C')));
            int col = Integer.parseInt(s.substring(s.indexOf('C') + 1));
            if (!bus.existe(fila, col)) {
                System.out.println("Asiento fuera del bus (filas 1-" + bus.getFilas()
                        + ", columnas 1-" + bus.getColumnas() + ").");
                continue;
            }
            if (!bus.asientoLibre(fila, col)) {
                System.out.println("El asiento " + s + " estǭ ocupado. Intente de nuevo.");
                continue;
            }
            System.out.println("Asiento " + s + " confirmado (libre).");
            return new int[]{fila, col};
        }
    }

    private static Maleta[] pedirMaletas(Scanner sc, GestorVentas g, String codViaje) {
        System.out.print("¿Tiene maletas? (sí/no): ");
        String tiene = sc.nextLine().trim();
        if (!tiene.equalsIgnoreCase("sí") && !tiene.equalsIgnoreCase("si")) return new Maleta[0];

        double peso1 = leerPeso(sc, "Peso de la maleta 1 (kg): ");
        Maleta m1 = new Maleta(peso1);
        System.out.println("Maleta 1: " + m1);

        // solo califica para maleta adicional si estǭ dentro del l��mite y hay cupo para 2 en el bus
        if (peso1 > Maleta.LIMITE_KG) return new Maleta[]{m1};

        Viaje viaje = g.buscarViaje(codViaje);
        if (viaje == null || viaje.getBus().maletasDisponibles() < 2) {
            System.out.println("Sin disponibilidad para maleta adicional.");
            return new Maleta[]{m1};
        }
        System.out.print("��Desea agregar una maleta adicional? (s��/no): ");
        String resp = sc.nextLine().trim();
        if (!resp.equalsIgnoreCase("s��") && !resp.equalsIgnoreCase("si")) return new Maleta[]{m1};

        double peso2 = leerPeso(sc, "Peso de la maleta 2 (kg): ");
        Maleta m2 = new Maleta(peso2);
        System.out.println("Maleta 2: " + m2);
        return new Maleta[]{m1, m2};
    }

    private static double leerPeso(Scanner sc, String mensaje) {
        while (true) {
            double peso = Validador.leerDecimal(sc, mensaje);
            if (Validador.validarPeso(peso)) return peso;
            System.out.println("Peso invǭlido (debe ser mayor a 0).");
        }
    }

    public static void anular(Scanner sc, GestorVentas g) {
        System.out.print("C��digo de boleto: ");
        Boleto b = g.anularBoleto(sc.nextLine().trim());
        if (b == null) System.out.println("Boleto no encontrado o ya anulado.");
        else System.out.println("Boleto " + b.getCodigo() + " anulado �� asiento F"
                + b.getFila() + "C" + b.getColumna() + " liberado.");
    }

    public static void reprogramar(Scanner sc, GestorVentas g) {
        System.out.print("C��digo de boleto: ");
        String codBol = sc.nextLine().trim();
        if (g.buscarBoletoActivo(codBol) == null) {
            System.out.println("Boleto no encontrado o ya anulado.");
            return;
        }
        System.out.print("C��digo del nuevo viaje: ");
        String codViaje = sc.nextLine().trim();

        Viaje nuevoViaje = g.buscarViaje(codViaje);
        if (nuevoViaje == null) {
            System.out.println("Viaje no encontrado.");
            return;
        }
        // mapa del viaje destino antes de elegir; el asiento se valida al momento
        System.out.println(nuevoViaje.mapaAsientos());
        int[] asiento = pedirAsiento(sc, nuevoViaje.getBus());

        try {
            Boleto b = g.reprogramarBoleto(codBol, codViaje, asiento[0], asiento[1]);
            System.out.println("\nBoleto reprogramado al asiento F" + asiento[0] + "C" + asiento[1] + ":\n"
                    + Reportes.boleta(b));
        } catch (AsientoOcupadoException | IllegalArgumentException | IllegalStateException e) {
            System.out.println("No se pudo reprogramar: " + e.getMessage());
        }
    }

    private static int elegirMedioPago(Scanner sc) {
        for (int i = 0; i < MEDIOS_DE_PAGO.length; i++)
            System.out.println((i + 1) + ". " + MEDIOS_DE_PAGO[i]);
        int op;
        do {
            op = Validador.leerEntero(sc, "Medio de pago: ");
        } while (op < 1 || op > MEDIOS_DE_PAGO.length);
        return op;
    }
}

