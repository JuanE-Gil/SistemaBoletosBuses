package service;

import model.Boleto;
import model.Maleta;

public class Reportes {

    // ficha impresa del boleto (formato de presentación; toString de Boleto queda intacto)
    public static String boleta(Boleto b) {
        String titulo = "BOLETO " + b.getCodigo() + (b.isActivo() ? "" : " [ANULADO]");
        StringBuilder sb = new StringBuilder();
        sb.append("=".repeat(11)).append(" ").append(titulo).append(" ").append("=".repeat(11)).append("\n");
        sb.append(campo("Pasajero", b.getCliente().getApellido() + ", " + b.getCliente().getNombre()
                + "   (DNI " + b.getCliente().getDni() + ")")).append("\n");
        sb.append(campo("Contacto", b.getCliente().getCorreo() + "  ·  " + b.getCliente().getTelefono())).append("\n");
        sb.append(campo("Viaje", b.getViaje().getCodigo() + "  ·  " + b.getViaje().getRuta())).append("\n");
        sb.append(campo("Salida", b.getViaje().getFecha() + "  " + b.getViaje().getHora())).append("\n");
        sb.append(campo("Asiento", "F" + b.getFila() + "C" + b.getColumna()
                + "  (fila " + b.getFila() + ", columna " + b.getColumna() + ")")).append("\n");
        sb.append(campo("Equipaje", describirEquipaje(b.getMaletas()))).append("\n");
        sb.append(campo("Total", "S/ " + b.getPago().getMonto() + "  ·  " + b.getPago().getMedioPago()
                + "  ·  " + b.getPago().getFecha())).append("\n");
        sb.append("=".repeat(titulo.length() + 24));
        return sb.toString();
    }

    private static String campo(String etiqueta, String valor) {
        return String.format("%-9s: %s", etiqueta, valor);
    }

    private static String describirEquipaje(Maleta[] maletas) {
        if (maletas.length == 0) return "sin equipaje";
        StringBuilder pesos = new StringBuilder();
        double sobrepeso = 0;
        for (int i = 0; i < maletas.length; i++) {
            if (i > 0) pesos.append(" + ");
            pesos.append(maletas[i].getPeso()).append(" kg");
            sobrepeso += maletas[i].getSobrepeso();
        }
        String texto = maletas.length + (maletas.length == 1 ? " maleta " : " maletas ") + pesos;
        if (sobrepeso > 0) texto += "  (sobrepeso: S/ " + sobrepeso + ")";
        return texto;
    }

    public static String total(Boleto[] boletos) {
        double total = 0;
        int vendidos = 0;
        for (int i = 0; i < boletos.length; i++) {
            if (boletos[i].isActivo()) {
                total += boletos[i].getPago().getMonto();
                vendidos++;
            }
        }
        return "=== REPORTE DE VENTAS (TOTAL) ===\n"
                + "Boletos vendidos: " + vendidos + "\n"
                + "Total recaudado: S/ " + total;
    }

    public static String porRuta(Boleto[] boletos) {
        String[] rutas = new String[boletos.length];
        int[] cantidades = new int[boletos.length];
        double[] totales = new double[boletos.length];
        int n = 0;

        for (int i = 0; i < boletos.length; i++) {
            Boleto boleto = boletos[i];
            if (!boleto.isActivo()) continue;
            String ruta = boleto.getViaje().getRuta().getOrigen() + " - " + boleto.getViaje().getRuta().getDestino();
            int pos = -1;
            for (int j = 0; j < n; j++)
                if (rutas[j].equals(ruta)) pos = j;
            if (pos == -1) { pos = n; rutas[n++] = ruta; }
            cantidades[pos]++;
            totales[pos] += boleto.getPago().getMonto();
        }

        StringBuilder sb = new StringBuilder("=== VENTAS POR RUTA ===\n");
        if (n == 0) sb.append("Sin ventas.\n");
        for (int j = 0; j < n; j++)
            sb.append(String.format("%-20s %s  S/ %s\n", rutas[j], plural(cantidades[j]), totales[j]));
        return sb.toString();
    }

    public static String porFecha(Boleto[] boletos) {
        String[] fechas = new String[boletos.length];
        int[] cantidades = new int[boletos.length];
        double[] totales = new double[boletos.length];
        int n = 0;

        for (int i = 0; i < boletos.length; i++) {
            Boleto boleto = boletos[i];
            if (!boleto.isActivo()) continue;
            String fecha = boleto.getViaje().getFecha();
            int pos = -1;
            for (int j = 0; j < n; j++)
                if (fechas[j].equals(fecha)) pos = j;
            if (pos == -1) { pos = n; fechas[n++] = fecha; }
            cantidades[pos]++;
            totales[pos] += boleto.getPago().getMonto();
        }

        StringBuilder sb = new StringBuilder("=== VENTAS POR FECHA ===\n");
        if (n == 0) sb.append("Sin ventas.\n");
        for (int j = 0; j < n; j++)
            sb.append(String.format("%-20s %s  S/ %s\n", fechas[j], plural(cantidades[j]), totales[j]));
        return sb.toString();
    }

    private static String plural(int cantidad) {
        return cantidad + (cantidad == 1 ? " boleto" : " boletos");
    }
}
